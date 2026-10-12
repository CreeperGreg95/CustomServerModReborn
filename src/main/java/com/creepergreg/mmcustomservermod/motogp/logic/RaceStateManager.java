package com.creepergreg.mmcustomservermod.motogp.logic;

import com.creepergreg.mmcustomservermod.motogp.data.GPData;
import com.creepergreg.mmcustomservermod.motogp.network.PacketSyncRaceState;
import com.creepergreg.mmcustomservermod.motogp.tileentity.FlagPanelTileEntity;
import com.creepergreg.mmcustomservermod.network.ModNetwork;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.fml.server.ServerLifecycleHooks;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public class RaceStateManager {
    public static final RaceStateManager INSTANCE = new RaceStateManager();

    private RacePhase currentPhase = RacePhase.IDLE;
    private int totalLaps = 20, lapsRemaining = 20, phaseTimeRemaining = 0, tickCounter = 0;
    private boolean isPaused = false;

    private int waitingSightingSec = 60;
    private int sessionDurationSec = 3600;
    private int finishAutoTimerSec = 0;

    // Protocole de restart post-Red Flag
    private int restartCountdownSec = 0;
    private int greenFlagTimerSec = 0;

    private final Map<UUID, Integer> lapsCompleted = new HashMap<>();
    private int adminLapOffset = 0;

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {}

    @SubscribeEvent
    public void onWorldSave(WorldEvent.Save event) {
        if (!event.getWorld().isClientSide() && event.getWorld() instanceof ServerWorld) {
            ServerWorld world = (ServerWorld) event.getWorld();
            if (world.dimension() == net.minecraft.world.World.OVERWORLD) {
                GPData.markDirty(world);
            }
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getPlayer() instanceof ServerPlayerEntity) {
            ServerPlayerEntity player = (ServerPlayerEntity) event.getPlayer();
            GPData.get(player.getLevel());
            syncToPlayer(player);
        }
    }

    public void startPlanning(String category, String gpName, int totalLaps, int waitSighting, int waitGrid) {
        GPManager.setCategory(category);
        GPManager.setHashtag(gpName);
        this.totalLaps = totalLaps;
        this.lapsRemaining = totalLaps;
        this.adminLapOffset = 0;
        this.waitingSightingSec = waitSighting;
        this.isPaused = false;
        this.lapsCompleted.clear();
        SectorManager.resetAllTimings();
        setPhase(RacePhase.BROADCAST_START);
    }

    public void startTimedSession(int startsInSec, int durationSec) {
        this.waitingSightingSec = startsInSec;
        this.sessionDurationSec = durationSec > 0 ? durationSec : 3600;
        this.phaseTimeRemaining = startsInSec;
        this.isPaused = false;
        SectorManager.resetAllTimings();
        setPhase(RacePhase.WAITING_SIGHTING);
    }

    public void startDirectRace(int laps) {
        this.totalLaps = laps > 0 ? laps : 20;
        this.lapsRemaining = this.totalLaps;
        this.adminLapOffset = 0;
        this.isPaused = false;
        this.lapsCompleted.clear();
        SectorManager.resetAllTimings();
        setPhase(RacePhase.RACE);
    }

    // ── COMMANDE RESTART POST-RED FLAG ─────────────────────────────────────
    public boolean triggerRestartProcedure(int seconds) {
        this.restartCountdownSec = Math.min(300, Math.max(10, seconds));
        this.greenFlagTimerSec = 0;

        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            CircuitFlagManager.setCircuitFlag(server.overworld(), GPManager.getCurrentHashtag(), FlagPanelTileEntity.FlagState.RED_FLASHING);
            broadcastChatMessage(server, "§6[MotoGP] Procédure de redémarrage : Ouverture de la pitlane dans " + restartCountdownSec + "s.");
            GPData.markDirty(server.overworld());
        }

        syncToAll();
        return true;
    }

    public void nextPhase() {
        switch (currentPhase) {
            case IDLE: setPhase(RacePhase.BROADCAST_START); break;
            case BROADCAST_START: setPhase(RacePhase.WAITING_SIGHTING); break;
            case WAITING_SIGHTING:
                if (isTimedSession(GPManager.getCurrentSession())) {
                    setPhase(RacePhase.RACE);
                } else {
                    setPhase(RacePhase.SIGHTING_LAP);
                }
                break;
            case SIGHTING_LAP: setPhase(RacePhase.WAITING_GRID); break;
            case WAITING_GRID: setPhase(RacePhase.WARMUP_LAP); break;
            case WARMUP_LAP: setPhase(RacePhase.START_SEQUENCE); break;
            case START_SEQUENCE: setPhase(RacePhase.RACE); break;
            case RACE: setPhase(RacePhase.FINISH); break;
            case FINISH: setPhase(RacePhase.IDLE); break;
        }
    }

    public void previousPhase() {
        RacePhase[] phases = RacePhase.values();
        int currentIndex = currentPhase.ordinal();
        if (currentIndex > 0) {
            setPhase(phases[currentIndex - 1]);
        }
    }

    public void togglePause() {
        this.isPaused = !this.isPaused;
        syncToAll();
    }

    public void setPhase(RacePhase newPhase) {
        this.currentPhase = newPhase;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();

        if (newPhase == RacePhase.START_SEQUENCE) {
            this.phaseTimeRemaining = 3 + new Random().nextInt(3);
            RaceStartLightingManager.initStartSequence();
        } else if (newPhase == RacePhase.WAITING_SIGHTING) {
            this.phaseTimeRemaining = this.waitingSightingSec;
        } else if (newPhase == RacePhase.RACE) {
            this.lapsCompleted.clear();
            this.adminLapOffset = 0;
            this.lapsRemaining = this.totalLaps;

            if (isTimedSession(GPManager.getCurrentSession())) {
                this.phaseTimeRemaining = this.sessionDurationSec;
            } else {
                this.phaseTimeRemaining = 0;
            }

            TrackLimitManager.resetAll();
            PenaltyManager.resetAll();

            if (server != null) RaceStartLightingManager.turnOffAllLights(server.overworld());
        }

        if (server != null) GPData.markDirty(server.overworld());
        syncToAll();
    }

    public void onLapCrossed(ServerPlayerEntity player) {
        if (currentPhase == RacePhase.FINISH) return;

        boolean isTimed = isTimedSession(GPManager.getCurrentSession());
        if (isTimed) {
            // Sauvegarde immédiate des temps sur le disque lors des séances FP/Q
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null) GPData.markDirty(server.overworld());
            syncToAll();
            return;
        }

        if (currentPhase != RacePhase.RACE && currentPhase != RacePhase.IDLE) {
            player.sendMessage(new StringTextComponent("§e[MotoGP] Tour validé hors course (Phase: " + currentPhase + ")."), player.getUUID());
            return;
        }

        PenaltyManager.onPlayerCompleteLap(player);

        int done = lapsCompleted.merge(player.getUUID(), 1, Integer::sum);
        int leader = lapsCompleted.values().stream().mapToInt(i -> i).max().orElse(0);
        this.lapsRemaining = Math.max(0, totalLaps - leader - adminLapOffset);

        if (done >= totalLaps) {
            this.lapsRemaining = 0;

            // Application de la pénalité de temps si un LLP est encore en attente à l'arrivée
            int remainingLLP = PenaltyManager.getPendingLLP(player.getUUID());
            if (remainingLLP > 0) {
                PenaltyManager.clearPenalties(player.getUUID());
                player.sendMessage(new StringTextComponent("§c§l[MotoGP] Course terminée avec LLP actif : +3.000s de pénalité appliquée."), player.getUUID());
            }

            setPhase(RacePhase.FINISH);
        } else {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null) GPData.markDirty(server.overworld());
            syncToAll();
        }
    }

    public void onLapCrossed() {
        if (currentPhase == RacePhase.FINISH) return;
        adminLapOffset++;
        int leader = lapsCompleted.values().stream().mapToInt(i -> i).max().orElse(0);
        this.lapsRemaining = Math.max(0, totalLaps - leader - adminLapOffset);

        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) GPData.markDirty(server.overworld());

        if (lapsRemaining <= 0 && !isTimedSession(GPManager.getCurrentSession())) {
            this.lapsRemaining = 0;
            setPhase(RacePhase.FINISH);
        } else {
            syncToAll();
        }
    }

    public void reset() {
        this.currentPhase = RacePhase.IDLE;
        this.lapsRemaining = this.totalLaps;
        this.phaseTimeRemaining = 0;
        this.restartCountdownSec = 0;
        this.greenFlagTimerSec = 0;
        this.isPaused = false;
        this.lapsCompleted.clear();
        this.adminLapOffset = 0;
        SectorManager.resetAllTimings();
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) GPData.markDirty(server.overworld());
        syncToAll();
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || isPaused) return;

        if (++tickCounter >= 20) {
            tickCounter = 0;
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();

            // ── GESTION DU RESTART ──────────────────────────────────────────
            if (restartCountdownSec > 0) {
                restartCountdownSec--;
                if (restartCountdownSec <= 0) {
                    restartCountdownSec = -1; // -1 = Phase Drapeau Vert 20s
                    greenFlagTimerSec = 20;
                    if (server != null) {
                        CircuitFlagManager.setCircuitFlag(server.overworld(), GPManager.getCurrentHashtag(), FlagPanelTileEntity.FlagState.GREEN_FLASHING);
                        broadcastChatMessage(server, "§a[MotoGP] PITLANE OUVERTE ! Drapeau vert pour 20 secondes.");
                    }
                }
                syncToAll();
            } else if (greenFlagTimerSec > 0) {
                greenFlagTimerSec--;
                if (greenFlagTimerSec <= 0) {
                    restartCountdownSec = 0;
                    if (server != null) {
                        CircuitFlagManager.setCircuitFlag(server.overworld(), GPManager.getCurrentHashtag(), FlagPanelTileEntity.FlagState.OFF);
                        broadcastChatMessage(server, "§e[MotoGP] Piste libre, drapeau éteint.");
                    }
                }
                syncToAll();
            }

            // ── GEL DU CHRONOMÈTRE DE SÉANCE SOUS RED FLAG ─────────────────
            boolean isRedFlag = CircuitFlagManager.isRedFlagActive();
            boolean isTimed = isTimedSession(GPManager.getCurrentSession());
            boolean hasActiveCountdown = (currentPhase != RacePhase.IDLE && currentPhase != RacePhase.RACE && currentPhase != RacePhase.FINISH && phaseTimeRemaining > 0);
            boolean isTimedRunning = (currentPhase == RacePhase.RACE && isTimed && phaseTimeRemaining > 0);

            if (!isRedFlag && (hasActiveCountdown || isTimedRunning)) {
                phaseTimeRemaining--;

                if (server != null) {
                    GPData.markDirty(server.overworld());
                }

                if (currentPhase == RacePhase.START_SEQUENCE && server != null) {
                    RaceStartLightingManager.updateStartSequence(server.overworld(), phaseTimeRemaining);
                }

                syncToAll();

                if (phaseTimeRemaining <= 0) {
                    finishAutoTimerSec = 0;
                    nextPhase();
                }
            } else if (isRedFlag) {
                syncToAll();
            } else if (currentPhase == RacePhase.FINISH && isTimed) {
                finishAutoTimerSec++;
                if (finishAutoTimerSec >= 180) {
                    finishAutoTimerSec = 0;
                    this.currentPhase = RacePhase.IDLE;
                    this.phaseTimeRemaining = 0;
                    syncToAll();
                    if (server != null) GPData.markDirty(server.overworld());
                }
            }
        }
    }

    private void broadcastChatMessage(MinecraftServer server, String text) {
        if (server != null && server.getPlayerList() != null) {
            ITextComponent comp = new StringTextComponent(text);
            for (ServerPlayerEntity p : server.getPlayerList().getPlayers()) {
                p.sendMessage(comp, p.getUUID());
            }
        }
    }

    public void syncToAll() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || server.getPlayerList() == null || server.getPlayerList().getPlayers().isEmpty()) {
            return;
        }

        ModNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(),
                new PacketSyncRaceState(
                        GPManager.getCurrentCategory(),
                        GPManager.getCurrentSession(),
                        GPManager.getCurrentHashtag(),
                        currentPhase,
                        getTotalLaps(),
                        lapsRemaining,
                        phaseTimeRemaining,
                        sessionDurationSec,
                        isPaused,
                        GPManager.isHudVisible(),
                        GPManager.getHudAnimationId(),
                        GPManager.isTowerRequested(),
                        GPManager.getRegisteredPilotNames(),
                        GPManager.getAllCustomPilotNumbers(),
                        CircuitFlagManager.getCircuitFlag(GPManager.getCurrentHashtag()).name(),
                        this.restartCountdownSec
                ));
    }

    public void syncToPlayer(ServerPlayerEntity player) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new PacketSyncRaceState(
                        GPManager.getCurrentCategory(),
                        GPManager.getCurrentSession(),
                        GPManager.getCurrentHashtag(),
                        currentPhase,
                        getTotalLaps(),
                        lapsRemaining,
                        phaseTimeRemaining,
                        sessionDurationSec,
                        isPaused,
                        GPManager.isHudVisible(),
                        GPManager.getHudAnimationId(),
                        GPManager.isTowerRequested(),
                        GPManager.getRegisteredPilotNames(),
                        GPManager.getAllCustomPilotNumbers(),
                        CircuitFlagManager.getCircuitFlag(GPManager.getCurrentHashtag()).name(),
                        this.restartCountdownSec
                ));
    }

    public void restoreFullState(RacePhase phase, int totalLaps, int lapsRemaining, int timeRemaining, int sessionDuration, boolean isPaused, Map<UUID, Integer> lapsMap) {
        this.currentPhase = phase;
        this.totalLaps = totalLaps;
        this.lapsRemaining = lapsRemaining;
        this.phaseTimeRemaining = timeRemaining;
        this.sessionDurationSec = sessionDuration > 0 ? sessionDuration : 3600;
        this.isPaused = isPaused;
        this.lapsCompleted.clear();
        if (lapsMap != null) {
            this.lapsCompleted.putAll(lapsMap);
        }
    }

    public static boolean isTimedSession(String session) {
        if (session == null || session.trim().isEmpty()) return false;
        String s = session.replace("_", " ").trim().toUpperCase();
        if (s.equals("SPRINT") || s.equals("SPR") || s.equals("RACE") || s.equals("GRAND PRIX") || s.equals("RAC") || s.equals("GPRAC") || s.equals("NONE")) {
            return false;
        }
        return s.equals("PR") || s.equals("PRACTICE")
                || s.startsWith("FP")
                || s.equals("Q1") || s.equals("Q2") || s.startsWith("QUAL")
                || s.contains("WARM") || s.equals("WUP");
    }

    public RacePhase getCurrentPhase() { return currentPhase; }
    public int getLapsRemaining() { return lapsRemaining; }
    public int getTotalLaps() { return this.totalLaps; }
    public int getLapsCompleted(UUID uuid) { return lapsCompleted.getOrDefault(uuid, 0); }
    public Map<UUID, Integer> getLapsCompletedMap() { return this.lapsCompleted; }
    public int getPhaseTimeRemaining() { return phaseTimeRemaining; }
    public int getSessionDurationSec() { return sessionDurationSec; }
    public int getRestartCountdownSec() { return restartCountdownSec; }
    public boolean isPaused() { return isPaused; }
}