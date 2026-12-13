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

    public static String normalizeCircuitId(String hashtag) {
        if (hashtag == null) return "";
        return hashtag.replace("#", "").trim().toLowerCase();
    }

    public static void setCircuitFlag(World world, String hashtag, FlagPanelTileEntity.FlagState state) {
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
        circuitFlags.put(key, state);
        if (state == FlagPanelTileEntity.FlagState.RED_FLASHING && previous != state
                && activeCircuit
                && RaceStateManager.INSTANCE.getCurrentPhase() == RacePhase.RACE) {
            RaceDirectionAnnouncements.redFlag();
        }

        if (state == FlagPanelTileEntity.FlagState.GREEN_FLASHING) {
            greenFlagEndNanos.put(key, System.nanoTime() + 20_000_000_000L);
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

    public static boolean isRedFlagActive() {
        String current = GPManager.getCurrentHashtag();
        FlagPanelTileEntity.FlagState s = getCircuitFlag(current);
        return s == FlagPanelTileEntity.FlagState.RED_FLASHING;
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
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (greenFlagEndNanos.isEmpty()) return;

        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        ServerWorld world = server.overworld();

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
                ITextComponent comp = new StringTextComponent("§e[MotoGP] Piste libre : drapeau vert éteint.");
                for (ServerPlayerEntity p : server.getPlayerList().getPlayers()) {
                    p.sendMessage(comp, p.getUUID());
                }
            }
        }
    }
}