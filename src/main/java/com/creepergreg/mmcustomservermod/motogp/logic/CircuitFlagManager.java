package com.creepergreg.mmcustomservermod.motogp.logic;

import com.creepergreg.mmcustomservermod.motogp.data.GPData;
import com.creepergreg.mmcustomservermod.motogp.tileentity.FlagPanelTileEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.server.ServerLifecycleHooks;

import java.util.*;

@Mod.EventBusSubscriber(bus = Mod.EventBusSubscriber.Bus.FORGE)
public class CircuitFlagManager {

    private static final Map<String, FlagPanelTileEntity.FlagState> circuitFlags = new HashMap<>();
    private static final Map<String, Set<BlockPos>> circuitPanels = new HashMap<>();
    private static final Map<String, Long> greenFlagEndNanos = new HashMap<>();
    private static String lastWeatherCircuit = "";
    private static String lastWeatherCondition = "";
    private static FlagPanelTileEntity.FlagState weatherAppliedFlag;

    /** Display priority, from weakest to strongest: white, green, yellow, red. */
    private static int displayPriority(FlagPanelTileEntity.FlagState state) {
        if (state == FlagPanelTileEntity.FlagState.WHITE_FLASHING) return 1;
        if (state == FlagPanelTileEntity.FlagState.GREEN_FLASHING) return 2;
        if (state == FlagPanelTileEntity.FlagState.YELLOW_FLASHING) return 3;
        if (state == FlagPanelTileEntity.FlagState.RED_FLASHING) return 4;
        return 0;
    }

    public static String normalizeCircuitId(String hashtag) {
        if (hashtag == null) return "";
        return hashtag.replace("#", "").trim().toLowerCase();
    }

    public static void setCircuitFlag(World world, String hashtag, FlagPanelTileEntity.FlagState state) {
        applyCircuitFlag(world, hashtag, state, false);
    }

    /** Explicit Race Direction command: the operator-selected flag overrides the current flag. */
    public static void forceCircuitFlag(World world, String hashtag, FlagPanelTileEntity.FlagState state) {
        applyCircuitFlag(world, hashtag, state, true);
    }

    /** Replace a flag only when the expected, lower-level condition has cleared. */
    public static boolean replaceCircuitFlag(World world, String hashtag,
                                              FlagPanelTileEntity.FlagState expected,
                                              FlagPanelTileEntity.FlagState state) {
        if (hashtag == null || hashtag.isEmpty()) return false;
        if (world instanceof ServerWorld) GPData.get((ServerWorld) world);
        if (getCircuitFlag(hashtag) != expected) return false;
        applyCircuitFlag(world, hashtag, state, true);
        return true;
    }

    private static void applyCircuitFlag(World world, String hashtag,
                                        FlagPanelTileEntity.FlagState state,
                                        boolean replaceExpectedState) {
        if (hashtag == null || hashtag.isEmpty()) return;
        String key = normalizeCircuitId(hashtag);
        // Charger d'abord l'etat du monde : markDirty ne doit pas charger
        // la sauvegarde apres avoir deja modifie la map en memoire.
        if (world instanceof ServerWorld) GPData.get((ServerWorld) world);

        // Un drapeau sur un AUTRE circuit ne doit jamais suspendre la course active.
        final boolean activeCircuit = key.equals(normalizeCircuitId(GPManager.getCurrentHashtag()));
        if (state == FlagPanelTileEntity.FlagState.RED_FLASHING && activeCircuit) {
            RaceStateManager.INSTANCE.cancelPendingRestartOnRedFlag();
            SectorManager.cancelAllActiveLapsOnRedFlag(ServerLifecycleHooks.getCurrentServer());
        }

        FlagPanelTileEntity.FlagState previous = circuitFlags.getOrDefault(key, FlagPanelTileEntity.FlagState.OFF);
        if (!replaceExpectedState && state != FlagPanelTileEntity.FlagState.OFF
                && displayPriority(state) < displayPriority(previous)) {
            return;
        }
        circuitFlags.put(key, state);
        if (state == FlagPanelTileEntity.FlagState.RED_FLASHING && previous != state
                && activeCircuit
                && RaceStateManager.INSTANCE.getCurrentPhase() == RacePhase.RACE) {
            RaceDirectionAnnouncements.redFlag();
        }

        if (state == FlagPanelTileEntity.FlagState.GREEN_FLASHING) {
            greenFlagEndNanos.put(key, System.nanoTime() + 5_000_000_000L);
        } else {
            greenFlagEndNanos.remove(key);
        }

        updatePanels(world, key, state);

        if (world instanceof ServerWorld) {
            GPData.markDirty((ServerWorld) world);
        }

        RaceStateManager.INSTANCE.syncToAll();
    }

    public static FlagPanelTileEntity.FlagState getCircuitFlag(String hashtag) {
        return circuitFlags.getOrDefault(normalizeCircuitId(hashtag), FlagPanelTileEntity.FlagState.OFF);
    }

    /**
     * Default panels mirror the active circuit. This lookup is also used when
     * a chunk is loaded later, so unloaded panels catch up without forcing
     * Minecraft to load their chunks when a flag changes.
     */
    public static FlagPanelTileEntity.FlagState getPanelFlag(String circuitId) {
        String panelCircuit = normalizeCircuitId(circuitId);
        if (panelCircuit.isEmpty() || "default".equals(panelCircuit)) {
            return getCircuitFlag(GPManager.getCurrentHashtag());
        }
        return getCircuitFlag(circuitId);
    }

    public static boolean isRedFlagActive() {
        String current = GPManager.getCurrentHashtag();
        FlagPanelTileEntity.FlagState s = getCircuitFlag(current);
        return s == FlagPanelTileEntity.FlagState.RED_FLASHING;
    }

    public static boolean isSessionFlagDisplayActive() {
        String session = RaceSessionRules.normalize(GPManager.getCurrentSession());
        RacePhase phase = RaceStateManager.INSTANCE.getCurrentPhase();
        return !session.isEmpty() && phase != RacePhase.IDLE && phase != RacePhase.FINISH
                && (RaceStateManager.isRaceSession(session) || RaceStateManager.isTimedSession(session));
    }

    public static FlagPanelTileEntity.FlagState getDisplayedCircuitFlag(String hashtag) {
        return isSessionFlagDisplayActive() ? getCircuitFlag(hashtag) : FlagPanelTileEntity.FlagState.OFF;
    }

    public static void stopAllFlags(World world) {
        Set<String> circuits = new HashSet<>(circuitFlags.keySet());
        String current = normalizeCircuitId(GPManager.getCurrentHashtag());
        if (!current.isEmpty()) circuits.add(current);
        for (String circuit : circuits) setCircuitFlag(world, circuit, FlagPanelTileEntity.FlagState.OFF);
        lastWeatherCircuit = "";
        lastWeatherCondition = "";
        weatherAppliedFlag = null;
    }

    private static void updateWeatherFlag(ServerWorld world) {
        if (!isSessionFlagDisplayActive()) return;
        String circuit = normalizeCircuitId(GPManager.getCurrentHashtag());
        if (circuit.isEmpty()) return;
        if (!circuit.equals(lastWeatherCircuit)) {
            lastWeatherCircuit = circuit;
            lastWeatherCondition = "";
            weatherAppliedFlag = null;
        }

        String condition = world.isThundering() ? "THUNDER"
                : world.isRaining() ? "RAIN" : "CLEAR";
        FlagPanelTileEntity.FlagState current = getCircuitFlag(GPManager.getCurrentHashtag());
        if ("THUNDER".equals(condition)) {
            if (current != FlagPanelTileEntity.FlagState.RED_FLASHING) {
                setCircuitFlag(world, GPManager.getCurrentHashtag(), FlagPanelTileEntity.FlagState.RED_FLASHING);
                weatherAppliedFlag = FlagPanelTileEntity.FlagState.RED_FLASHING;
            } else if (weatherAppliedFlag != FlagPanelTileEntity.FlagState.RED_FLASHING) {
                // Le rouge existait déjà : il peut s'agir d'un drapeau d'incident.
                weatherAppliedFlag = null;
            }
        } else if ("RAIN".equals(condition)) {
            if (current != FlagPanelTileEntity.FlagState.RED_FLASHING
                    || weatherAppliedFlag == FlagPanelTileEntity.FlagState.RED_FLASHING) {
                if (current != FlagPanelTileEntity.FlagState.WHITE_FLASHING) {
                    if (current == FlagPanelTileEntity.FlagState.RED_FLASHING
                            && weatherAppliedFlag == FlagPanelTileEntity.FlagState.RED_FLASHING) {
                        replaceCircuitFlag(world, GPManager.getCurrentHashtag(), current,
                                FlagPanelTileEntity.FlagState.WHITE_FLASHING);
                    } else {
                        setCircuitFlag(world, GPManager.getCurrentHashtag(), FlagPanelTileEntity.FlagState.WHITE_FLASHING);
                    }
                }
                weatherAppliedFlag = FlagPanelTileEntity.FlagState.WHITE_FLASHING;
            } else {
                // Un RED FLAG d'incident reste prioritaire sur la pluie.
                weatherAppliedFlag = null;
            }
        } else if ((!lastWeatherCondition.isEmpty() && !"CLEAR".equals(lastWeatherCondition)
                && weatherAppliedFlag != null && current == weatherAppliedFlag)
                || current == FlagPanelTileEntity.FlagState.WHITE_FLASHING) {
            if (current == FlagPanelTileEntity.FlagState.RED_FLASHING
                    && weatherAppliedFlag == FlagPanelTileEntity.FlagState.RED_FLASHING) {
                replaceCircuitFlag(world, GPManager.getCurrentHashtag(), current,
                        FlagPanelTileEntity.FlagState.GREEN_FLASHING);
            } else {
                setCircuitFlag(world, GPManager.getCurrentHashtag(), FlagPanelTileEntity.FlagState.GREEN_FLASHING);
            }
            weatherAppliedFlag = FlagPanelTileEntity.FlagState.GREEN_FLASHING;
        }
        lastWeatherCondition = condition;
    }

    public static void registerPanel(String hashtag, BlockPos pos) {
        circuitPanels.computeIfAbsent(normalizeCircuitId(hashtag), k -> new HashSet<>()).add(pos);
    }

    public static void unregisterPanel(String hashtag, BlockPos pos) {
        String key = normalizeCircuitId(hashtag);
        if (circuitPanels.containsKey(key)) {
            circuitPanels.get(key).remove(pos);
        }
    }

    private static void updatePanels(World world, String hashtag, FlagPanelTileEntity.FlagState state) {
        if (world == null) return;
        String key = normalizeCircuitId(hashtag);

        Set<BlockPos> targetPositions = new HashSet<>();
        if (circuitPanels.containsKey(key)) {
            targetPositions.addAll(circuitPanels.get(key));
        }

        String activeGp = normalizeCircuitId(GPManager.getCurrentHashtag());
        if (key.equals(activeGp) && circuitPanels.containsKey("default")) {
            targetPositions.addAll(circuitPanels.get("default"));
        }

        for (BlockPos p : targetPositions) {
            if (world.isLoaded(p)) {
                if (world.getBlockEntity(p) instanceof FlagPanelTileEntity) {
                    ((FlagPanelTileEntity) world.getBlockEntity(p)).setFlagState(state);
                }
            }
        }
    }

    public static Map<String, FlagPanelTileEntity.FlagState> getAllFlags() { return circuitFlags; }
    public static void restoreAllFlags(Map<String, FlagPanelTileEntity.FlagState> map) {
        circuitFlags.clear();
        if (map != null) circuitFlags.putAll(map);
        // Les timers en RAM ne doivent jamais survivre a un rechargement.
        greenFlagEndNanos.clear();
        lastWeatherCircuit = "";
        lastWeatherCondition = "";
        weatherAppliedFlag = null;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        ServerWorld world = server.overworld();

        if (world.getGameTime() % 20L == 0L) updateWeatherFlag(world);
        if (greenFlagEndNanos.isEmpty()) return;

        long now = System.nanoTime();
        List<String> expired = new ArrayList<>();

        for (Map.Entry<String, Long> entry : greenFlagEndNanos.entrySet()) {
            if (now >= entry.getValue()) {
                expired.add(entry.getKey());
            }
        }

        for (String key : expired) {
            greenFlagEndNanos.remove(key);
            circuitFlags.put(key, FlagPanelTileEntity.FlagState.OFF);
            updatePanels(world, key, FlagPanelTileEntity.FlagState.OFF);
            GPData.markDirty(world);
            RaceStateManager.INSTANCE.syncToAll();

            if (server.getPlayerList() != null) {
                if (isSessionFlagDisplayActive()
                        && key.equals(normalizeCircuitId(GPManager.getCurrentHashtag()))) {
                    ITextComponent comp = new StringTextComponent("§e[MotoGP] Piste libre : drapeau vert éteint.");
                    for (ServerPlayerEntity p : server.getPlayerList().getPlayers()) {
                        p.sendMessage(comp, p.getUUID());
                    }
                }
            }
        }
    }
}
