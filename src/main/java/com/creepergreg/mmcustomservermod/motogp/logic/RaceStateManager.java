package com.creepergreg.mmcustomservermod.motogp.logic;

import com.creepergreg.mmcustomservermod.motogp.data.GPData;
import com.creepergreg.mmcustomservermod.motogp.network.ModNetworkMotoGP;
import com.creepergreg.mmcustomservermod.motogp.network.PacketSyncRaceState;
import com.creepergreg.mmcustomservermod.motogp.network.PacketTriggerResults;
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

import java.util.*;

public class RaceStateManager {
    public static final RaceStateManager INSTANCE = new RaceStateManager();

    private RacePhase currentPhase = RacePhase.IDLE;
    private int totalLaps = 20;
    // Configuration des PROCHAINES courses, distincte des tours de la course en cours.
    // RACE et GRAND_PRIX partagent le meme reglage, SPRINT est independant.
    private int configuredRaceLaps = 20;
    private int configuredSprintLaps = 20;
    private int lapsRemaining = 20;
    private int phaseTimeRemaining = 0;
    private boolean isPaused = false;

    // Pit lane ouverte pendant toute la phase SIGHTING_LAP : au moins une minute.
    // Ne pas confondre avec WAITING_SIGHTING (compte a rebours avant ouverture).
    private static final int SIGHTING_PITLANE_OPEN_SEC = 60;
    private int waitingSightingSec = 60;
    private int waitingGridSec = 60;
    private int sessionDurationSec = 3600;
    private int finishCooldownSec = 0;

    private int restartCountdownSec = 0;
    private int greenFlagTimerSec = 0;

    private final RealTimeTimer phaseTimer = new RealTimeTimer();
    private final RealTimeTimer restartTimer = new RealTimeTimer();
    private final RealTimeTimer greenFlagTimer = new RealTimeTimer();
    private final RealTimeTimer finishTimer = new RealTimeTimer();
    private final RealTimeTimer confirmStartTimer = new RealTimeTimer();
    private boolean finishResultsSent = false;
    private boolean startConfirmed = false;
    private boolean warmupTimeoutNotified = false;

    private long raceStartTimestamp = 0L;
    // Identite persistante de la manche; inchangee durant les restarts RED FLAG.
    private UUID activeRaceId;
    private boolean restartRun = false;

    private static final class RealTimeTimer {
        private long remainingMs = 0L;
        private long lastAnchorNano = 0L;
        private boolean running = false;

        void startSeconds(int seconds) {
            this.remainingMs = Math.max(0L, seconds * 1000L);
            this.lastAnchorNano = System.nanoTime();
            this.running = this.remainingMs > 0L;
        }

        void setPausedSeconds(int seconds) {
            this.remainingMs = Math.max(0L, seconds * 1000L);
            this.running = false;
        }

        void stop() {
            this.remainingMs = 0L;
            this.running = false;
        }

        void pause() {
            if (!running) return;
            this.remainingMs = getRemainingMs();
            this.running = false;
        }

        void resume() {
            if (running || remainingMs <= 0L) return;
            this.lastAnchorNano = System.nanoTime();
            this.running = true;
        }

        long getRemainingMs() {
            if (!running) return remainingMs;
            long elapsedMs = Math.max(0L, (System.nanoTime() - lastAnchorNano) / 1_000_000L);
            long left = remainingMs - elapsedMs;
            if (left <= 0L) {
                remainingMs = 0L;
                running = false;
                return 0L;
            }
            return left;
        }

        int getRemainingSecondsCeil() {
            long ms = getRemainingMs();
            return ms <= 0L ? 0 : (int) ((ms + 999L) / 1000L);
        }

        boolean isRunning() {
            return running && getRemainingMs() > 0L;
        }
    }

    public static class PilotRaceProgress {
        public final UUID uuid;
        public String name;
        public int lapsCompleted = 0;
        public int lastSector = 0;
        public long lastSectorTimestamp = 0L;
        public long finishTimestamp = 0L;
        public String finishTimeFormatted = null;
        public boolean hasFinished = false;
        public final Map<String, Long> waypointTimestamps = new HashMap<>();

        public PilotRaceProgress(UUID uuid, String name) {
            this.uuid = uuid;
            this.name = name;
        }
    }

    private final Map<UUID, PilotRaceProgress> raceProgressMap = new HashMap<>();
    private final Map<UUID, Integer> lapsCompleted = new HashMap<>();
    private final Map<UUID, String> simulatedRivalNames = new HashMap<>();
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
            BroadcastPresentation.syncTo(player);
            RaceSafetyManager.sync(player);
        }
    }

    public void startPlanning(String category, String gpName, int totalLaps, int waitSighting, int waitGrid) {
        String selectedSession = GPManager.getCurrentSession();
        if (selectedSession == null || selectedSession.trim().isEmpty() || !isRaceSession(selectedSession)) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        // Load the current world's NBT BEFORE changing singleton state.
        if (server != null) GPData.get(server.overworld());
        GPManager.setCategory(category);
        GPManager.setHashtag(gpName);
        this.totalLaps = Math.max(1, totalLaps);
        this.lapsRemaining = this.totalLaps;
        this.adminLapOffset = 0;
        this.waitingSightingSec = Math.max(0, Math.min(300, waitSighting));
        this.waitingGridSec = Math.max(0, Math.min(600, waitGrid));
        this.isPaused = false;
        this.finishCooldownSec = 0;
        this.finishResultsSent = false;
        this.startConfirmed = false;
        this.warmupTimeoutNotified = false;
        this.restartCountdownSec = 0;
        this.greenFlagTimerSec = 0;
        this.restartTimer.stop();
        this.greenFlagTimer.stop();
        this.finishTimer.stop();
        this.confirmStartTimer.stop();
        this.lapsCompleted.clear();
        this.raceProgressMap.clear();
        this.simulatedRivalNames.clear();
        this.raceStartTimestamp = 0L;
        // Broadcast session HUD automatically; no /gp show required.
        GPManager.enableHudForRace(server == null ? null : server.overworld());
        clearPreviousResults(server);
        // Nouvelle course : une identite commune aux tours et aux decisions sportives.
        RaceSafetyManager.resetForRace();
        this.activeRaceId = UUID.randomUUID();
        if (server != null) GPManager.inviteAll(server);
        RaceDirectionManager.get().newRace(this.totalLaps, server == null ? null : server.overworld(), activeRaceId);
        SectorManager.resetAllTimings();
        // Les LLP attribuées pendant les séances chronométrées restent en attente
        // et ne deviennent visibles/servables qu'en Sprint ou Grand Prix.
        PenaltyManager.resetWarningsOnly();
        setPhase(RacePhase.BROADCAST_START);
    }

    public void startTimedSession(int startsInSec, int durationSec) {
        if (!isTimedSession(GPManager.getCurrentSession())) return;
        this.waitingSightingSec = startsInSec;
        this.sessionDurationSec = durationSec > 0 ? durationSec : 900;
        this.phaseTimeRemaining = startsInSec;
        this.isPaused = false;
        this.finishCooldownSec = 0;
        this.finishResultsSent = false;
        this.startConfirmed = false;
        this.warmupTimeoutNotified = false;
        this.restartCountdownSec = 0;
        this.greenFlagTimerSec = 0;
        this.restartTimer.stop();
        this.greenFlagTimer.stop();
        this.finishTimer.stop();
        this.confirmStartTimer.stop();
        this.raceProgressMap.clear();
        this.simulatedRivalNames.clear();
        RaceSafetyManager.resetForRace();
        SectorManager.resetAllTimings();
        PenaltyManager.resetWarningsOnly();
        setPhase(RacePhase.WAITING_SIGHTING);
    }

    public void startDirectRace(int laps, String sessionType) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) GPData.get(server.overworld());
        this.totalLaps = laps > 0 ? laps : 20;
        this.lapsRemaining = this.totalLaps;
        this.adminLapOffset = 0;
        this.isPaused = false;
        this.finishCooldownSec = 0;
        this.finishResultsSent = false;
        this.startConfirmed = false;
        this.warmupTimeoutNotified = false;
        this.restartCountdownSec = 0;
        this.greenFlagTimerSec = 0;
        this.restartTimer.stop();
        this.greenFlagTimer.stop();
        this.finishTimer.stop();
        this.confirmStartTimer.stop();
        this.lapsCompleted.clear();
        this.raceProgressMap.clear();
        this.simulatedRivalNames.clear();
        this.raceStartTimestamp = 0L;

        if (sessionType != null && !sessionType.isEmpty()) {
            GPManager.setSession(sessionType.toUpperCase());
        } else {
            String current = GPManager.getCurrentSession();
            if (!isRaceSession(current)) {
                GPManager.setSession("RACE");
            }
        }

        // Enable broadcast graphics even if nobody previously ran /gp show.
        RaceSafetyManager.resetForRace();
        this.activeRaceId = UUID.randomUUID();
        if (server != null) GPManager.inviteAll(server);
        RaceDirectionManager.get().newRace(this.totalLaps, server == null ? null : server.overworld(), activeRaceId);
        GPManager.enableHudForRace(server == null ? null : server.overworld());
        clearPreviousResults(server);
        SectorManager.resetAllTimings();
        PenaltyManager.resetWarningsOnly();
        restartRun = false;
        setPhase(RacePhase.START_SEQUENCE);
    }

    public void startDirectRace(int laps) {
        startDirectRace(laps, null);
    }

    /** Annule un ancien redemarrage lorsqu'un drapeau rouge est impose. */
    public void cancelPendingRestartOnRedFlag() {
        restartTimer.stop();
        restartCountdownSec = 0;
        greenFlagTimer.stop();
        greenFlagTimerSec = 0;
        confirmStartTimer.stop();
        startConfirmed = false;
        warmupTimeoutNotified = false;
        // Deuxieme/enieme rouge pendant les cinq feux : aucun Lights Out.
        if (currentPhase == RacePhase.START_SEQUENCE) {
            JumpStartDetector.stop();
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null) RaceStartLightingManager.turnOffAllLights(server.overworld());
        }
    }

    /**
     * /gp restart <seconds> : reprise de la distance RESTANTE de la course originale.
     * Ne cree jamais de RED FLAG artificiel et ne contourne pas Race Direction.
     * Le delai regle WAITING_SIGHTING avant la procedure complete.
     */
    public boolean triggerRestartProcedure(int seconds) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || !canRestartAfterRedFlag()
                || !CircuitFlagManager.isRedFlagActive()
                || !isRaceSession(GPManager.getCurrentSession())) return false;
        GPData.get(server.overworld());
        RaceDirectionManager direction = RaceDirectionManager.get();
        direction.capture(this, server.overworld());
        if (!direction.canRestart()) return false;
        int lapsToRun = direction.getSegmentDistance() - direction.getSegmentCompleted();
        if (lapsToRun < 1) return false;
        return beginConfirmedRedFlagRestart(lapsToRun, seconds, RaceDirectionManager.Grid.ORIGINAL);
    }

    /**
     * /gp restart <seconds> en seance chronometree (FP1, PR, FP2, Q1, Q2, WUP) :
     * fige le chrono de seance, affiche "Pit Lane opens in {compteur}",
     * puis passe au drapeau vert et reprend le chrono sans reset.
     */
    public boolean triggerTimedRestart(int seconds) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return false;
        if (!isTimedSession(GPManager.getCurrentSession())) return false;
        if (currentPhase != RacePhase.RACE) return false;
        if (!CircuitFlagManager.isRedFlagActive()) return false;
        if (seconds < 1 || seconds > 300) return false;

        this.phaseTimer.pause();
        this.phaseTimeRemaining = this.phaseTimer.getRemainingSecondsCeil();
        this.restartCountdownSec = seconds;
        this.restartTimer.startSeconds(seconds);
        this.greenFlagTimer.stop();
        this.greenFlagTimerSec = 0;

        GPData.markDirty(server.overworld());
        syncToAll();
        return true;
    }

    public boolean isStartConfirmed() {
        return startConfirmed;
    }

    public boolean confirmWarmupStart() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || currentPhase != RacePhase.WARMUP_LAP || startConfirmed) return false;
        this.startConfirmed = true;
        this.phaseTimer.stop();
        this.confirmStartTimer.startSeconds(2);
        this.phaseTimeRemaining = this.confirmStartTimer.getRemainingSecondsCeil();
        broadcastChatMessage(server, "§a§l[MotoGP] DÉPART CONFIRMÉ ! Lancement des feux dans 2 secondes...");
        GPData.markDirty(server.overworld());
        syncToAll();
        return true;
    }

    /** True aussi si le restart precedent a ete stoppe AVANT son Lights Out. */
    public boolean isRestartPreparationPhase() {
        return currentPhase == RacePhase.WAITING_SIGHTING
                || currentPhase == RacePhase.SIGHTING_LAP
                || currentPhase == RacePhase.WAITING_GRID
                || currentPhase == RacePhase.WARMUP_LAP
                || currentPhase == RacePhase.START_SEQUENCE;
    }

    public boolean canRestartAfterRedFlag() {
        RaceDirectionManager direction = RaceDirectionManager.get();
        if (activeRaceId == null || !direction.matchesRace(this)
                || !CircuitFlagManager.isRedFlagActive()) return false;
        boolean interruptedLiveSegment = currentPhase == RacePhase.RACE;
        boolean interruptedRestartPrep = isRestartPreparationPhase()
                && (direction.getDecision() == RaceDirectionManager.Decision.RESTART_PREPARED
                || direction.getDecision() == RaceDirectionManager.Decision.RED_FLAG);
        if (!interruptedLiveSegment && !interruptedRestartPrep) return false;
        // Fonctionne aussi si la commande suit /gp flag sur le meme tick serveur.
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        direction.capture(this, server == null ? null : server.overworld());
        return direction.canRestart();
    }

    /** Point d'entree commun : restart simple ou decision /gp direction restart. */
    public boolean beginConfirmedRedFlagRestart(int laps, int waitingSeconds, RaceDirectionManager.Grid grid) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || !canRestartAfterRedFlag() || grid == null || laps < 1
                || !CircuitFlagManager.isRedFlagActive()
                || !isRaceSession(GPManager.getCurrentSession())
                || waitingSeconds < 1 || waitingSeconds > 300) return false;
        GPData.get(server.overworld());
        RaceDirectionManager direction = RaceDirectionManager.get();
        direction.capture(this, server.overworld());
        if (!direction.matchesRace(this) || !direction.canRestart()
                || laps > direction.getSegmentDistance() - direction.getSegmentCompleted()) return false;
        if (!beginRedFlagRestart(laps, waitingSeconds)) return false;
        // Validated before any state changes; no future changes should bypass canRestart.
        if (!direction.approveRestart(this, laps, grid, server.overworld()))
            throw new IllegalStateException("Race Direction restart non confirme apres lancement");
        RaceDirectionAnnouncements.restart(laps, grid == RaceDirectionManager.Grid.ORIGINAL, "NOW");
        broadcastChatMessage(server, "§a[MotoGP] Restart autorise : " + laps
                + " tours, attente " + waitingSeconds + "s puis sighting lap, grille, warm-up et feux.");
        return true;
    }

    /** Signature V18 maintenue : attente de 60 secondes. */
    public boolean beginRedFlagRestart(int laps) {
        return beginRedFlagRestart(laps, 60);
    }

    /** Reinitialise uniquement la manche, sans effacer les penalites ni la distance originale. */
    public boolean beginRedFlagRestart(int laps, int waitingSeconds) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || !canRestartAfterRedFlag()
                || !CircuitFlagManager.isRedFlagActive()
                || !isRaceSession(GPManager.getCurrentSession()) || laps < 1
                || waitingSeconds < 1 || waitingSeconds > 300) return false;
        // A restart must re-arm the global HUD without losing earlier penalties.
        GPManager.enableHudForRace(server.overworld());
        clearPreviousResults(server);
        this.restartRun = true;
        this.totalLaps = laps;
        this.lapsRemaining = laps;
        this.adminLapOffset = 0;
        this.lapsCompleted.clear();
        this.raceProgressMap.clear();
        this.simulatedRivalNames.clear();
        this.restartCountdownSec = 0;
        this.greenFlagTimerSec = 0;
        this.startConfirmed = false;
        this.warmupTimeoutNotified = false;
        this.restartTimer.stop();
        this.greenFlagTimer.stop();
        this.confirmStartTimer.stop();
        this.isPaused = false;
        SectorManager.resetAllTimings();
        // Clear RED explicitly before the start lights (otherwise the tick stays frozen).
        CircuitFlagManager.setCircuitFlag(server.overworld(), GPManager.getCurrentHashtag(), FlagPanelTileEntity.FlagState.OFF);
        // Full restart procedure. The starting grid is formed AFTER the sighting lap:
        // WAITING_SIGHTING -> SIGHTING_LAP -> WAITING_GRID -> WARMUP_LAP
        // -> START_SEQUENCE -> RACE (only after the actual Lights Out).
        // Both the race lap counter and the start animation must remain hidden
        // until the server really transitions to RACE.
        this.waitingSightingSec = waitingSeconds;
        setPhase(RacePhase.WAITING_SIGHTING);
        GPData.markDirty(server.overworld());
        return true;
    }

    public boolean skipProtocol() {
        if(CircuitFlagManager.isRedFlagActive()) return false;
        switch(currentPhase) {
            case BROADCAST_START: case WAITING_SIGHTING: case SIGHTING_LAP: case WAITING_GRID:
                nextPhase(); return true;
            case WARMUP_LAP:
                startConfirmed=true; confirmStartTimer.stop(); setPhase(RacePhase.START_SEQUENCE); return true;
            default: return false;
        }
    }

    public void nextPhase() {
        switch (currentPhase) {
            case IDLE:            setPhase(RacePhase.BROADCAST_START); break;
            case BROADCAST_START: setPhase(RacePhase.WAITING_SIGHTING); break;
            case WAITING_SIGHTING:
                if (isTimedSession(GPManager.getCurrentSession())) {
                    setPhase(RacePhase.RACE);
                } else {
                    setPhase(RacePhase.SIGHTING_LAP);
                }
                break;
            case SIGHTING_LAP:  setPhase(RacePhase.WAITING_GRID); break;
            case WAITING_GRID:   setPhase(RacePhase.WARMUP_LAP); break;
            case WARMUP_LAP:    setPhase(RacePhase.START_SEQUENCE); break;
            case START_SEQUENCE:setPhase(RacePhase.RACE); break;
            case RACE:          setPhase(RacePhase.FINISH); break;
            case FINISH:        setPhase(RacePhase.IDLE); break;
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
        if (this.isPaused) {
            phaseTimer.pause();
            restartTimer.pause();
            greenFlagTimer.pause();
            finishTimer.pause();
            confirmStartTimer.pause();
        }
        syncToAll();
    }

    public void setPhase(RacePhase newPhase) {
        RacePhase previousPhase = this.currentPhase;
        // Reject manually forced starting lights when there is no official active race.
        // Otherwise the lights finish and retry the rejected RACE transition every tick.
        if (newPhase == RacePhase.START_SEQUENCE && isRaceSession(GPManager.getCurrentSession())) {
            RaceDirectionManager direction = RaceDirectionManager.get();
            if (activeRaceId == null || !direction.matchesRace(this)
                    || direction.hasOfficialPointsDecision()
                    || (direction.getDecision() == RaceDirectionManager.Decision.RED_FLAG
                    && CircuitFlagManager.isRedFlagActive())) {
                broadcastChatMessage(ServerLifecycleHooks.getCurrentServer(),
                        "§c[MotoGP] START_SEQUENCE refusee : aucune course valide ou RED FLAG actif. Utilisez /gp start ou /gp race.");
                return;
            }
        }
        // Bloque les /gp phase RACE manuels sur une course terminee ou non initialise.
        // Un vrai debut / restart passe par /gp race, /gp start et les cinq feux.
        if (newPhase == RacePhase.RACE && isRaceSession(GPManager.getCurrentSession())) {
            RaceDirectionManager direction = RaceDirectionManager.get();
            if (activeRaceId == null || !direction.matchesRace(this)
                    || direction.hasOfficialPointsDecision()
                    || (direction.getDecision() == RaceDirectionManager.Decision.RED_FLAG
                    && CircuitFlagManager.isRedFlagActive())) {
                // When triggered by finished start lights, exit the invalid start
                // state so the server does not broadcast the same failure each tick.
                if (previousPhase == RacePhase.START_SEQUENCE) {
                    this.currentPhase = RacePhase.IDLE;
                    this.phaseTimeRemaining = 0;
                    this.phaseTimer.stop();
                    this.startConfirmed = false;
                    this.warmupTimeoutNotified = false;
                    this.confirmStartTimer.stop();
                    JumpStartDetector.stop();
                    MinecraftServer failedServer = ServerLifecycleHooks.getCurrentServer();
                    if (failedServer != null) RaceStartLightingManager.turnOffAllLights(failedServer.overworld());
                    syncToAll();
                }
                broadcastChatMessage(ServerLifecycleHooks.getCurrentServer(),
                        "§c[MotoGP] Phase RACE refusee : course non initialisee, RED FLAG ou decision definitive. "
                                + "Lancez une nouvelle course avec /gp start ou /gp race.");
                return;
            }
        }
        this.currentPhase = newPhase;
        if (newPhase != RacePhase.IDLE && newPhase != RacePhase.FINISH) {
            BroadcastPresentation.resumeBroadcast();
        }
        this.startConfirmed = false;
        this.warmupTimeoutNotified = false;
        this.confirmStartTimer.stop();
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();

        if (newPhase == RacePhase.IDLE) {
            this.phaseTimeRemaining = 0;
            this.phaseTimer.stop();
            this.finishTimer.stop();
            this.finishCooldownSec = 0;
            this.finishResultsSent = false;
        } else if (newPhase == RacePhase.BROADCAST_START) {
            // Without this countdown, /gp start stays in BROADCAST_START forever.
            // The configurable /gp start <delay> applies to WAITING_SIGHTING afterwards.
            this.phaseTimeRemaining = 5;
            this.phaseTimer.startSeconds(5);
            broadcastChatMessage(server, "§6[MotoGP] Session lancée : introduction broadcast (5s).");
        } else if (newPhase == RacePhase.START_SEQUENCE) {
            if (server != null) RaceStartLightingManager.turnOffAllLights(server.overworld());
            RaceStartLightingManager.initStartSequence();
            JumpStartDetector.arm();
            this.phaseTimeRemaining = 10;
            this.phaseTimer.startSeconds(10);
            broadcastChatMessage(server, "§c[MotoGP] PROCÉDURE DE DÉPART : Feux en cours d'allumage...");
        } else if (newPhase == RacePhase.WAITING_SIGHTING) {
            this.phaseTimeRemaining = this.waitingSightingSec;
            this.phaseTimer.startSeconds(this.phaseTimeRemaining);
            if (server != null) {
                CircuitFlagManager.setCircuitFlag(server.overworld(), GPManager.getCurrentHashtag(), FlagPanelTileEntity.FlagState.OFF);
            }
        } else if (newPhase == RacePhase.SIGHTING_LAP) {
            // OPEN pendant au moins 60 secondes reelles.
            // Le HUD client affiche PIT LANE CLOSES IN avec ce timer synchronise.
            this.phaseTimeRemaining = Math.max(60, SIGHTING_PITLANE_OPEN_SEC);
            this.phaseTimer.startSeconds(this.phaseTimeRemaining);
            if (server != null) {
                CircuitFlagManager.setCircuitFlag(server.overworld(), GPManager.getCurrentHashtag(), FlagPanelTileEntity.FlagState.GREEN_FLASHING);
                broadcastChatMessage(server, "§a[MotoGP] PIT LANE IS OPEN ! Pit lane closes in "
                        + this.phaseTimeRemaining + " seconds (SIGHTING LAP).");
            }
        } else if (newPhase == RacePhase.WAITING_GRID) {
            // Le changement de phase, et NON une animation cliente, ferme la pit lane.
            this.phaseTimeRemaining = waitingGridSec;
            this.phaseTimer.startSeconds(waitingGridSec);
            if (server != null) {
                CircuitFlagManager.setCircuitFlag(server.overworld(), GPManager.getCurrentHashtag(), FlagPanelTileEntity.FlagState.OFF);
                broadcastChatMessage(server, "§c[MotoGP] PIT LANE IS CLOSED ! §6Tour de chauffe dans " + waitingGridSec + " secondes.");
            }
        } else if (newPhase == RacePhase.WARMUP_LAP) {
            this.phaseTimeRemaining = 90;
            this.phaseTimer.startSeconds(90);
            if (server != null) {
                CircuitFlagManager.setCircuitFlag(server.overworld(), GPManager.getCurrentHashtag(), FlagPanelTileEntity.FlagState.GREEN_FLASHING);
                broadcastChatMessage(server, "§a[MotoGP] WARM-UP LAP : Tour de chauffe en cours (puis §f/gp start confirm§a pour les feux).");
            }
        } else if (newPhase == RacePhase.RACE) {
            // Only count real Lights Out after the five start lights. A
            // repeated /gp phase RACE must not create a phantom start.
            if (previousPhase == RacePhase.START_SEQUENCE
                    && isRaceSession(GPManager.getCurrentSession())
                    && RaceDirectionManager.get().matchesRace(this)) {
                RaceDirectionManager.get().recordLightsOut(server == null ? null : server.overworld());
            }
            // Clients join only the real RACE HUD after Lights Out.
            // Also repairs a hidden HUD if it was turned off during pre-grid.
            if (isRaceSession(GPManager.getCurrentSession()) || isTimedSession(GPManager.getCurrentSession())) {
                GPManager.enableHudForRace(server == null ? null : server.overworld());
            }
            JumpStartDetector.stop();
            this.raceStartTimestamp = System.currentTimeMillis();
            BroadcastPresentation.raceStarted(previousPhase == RacePhase.START_SEQUENCE ? 14000L : 0L);
            this.adminLapOffset = 0;
            this.finishCooldownSec = 0;
            this.finishResultsSent = false;
            this.finishTimer.stop();

            String cleanCircuit = GPManager.getCurrentHashtag().replace("#", "").trim();
            boolean isTimed = isTimedSession(GPManager.getCurrentSession());

            if (isTimed) {
                this.phaseTimeRemaining = this.sessionDurationSec;
                this.phaseTimer.startSeconds(this.sessionDurationSec);
                this.greenFlagTimerSec = 5;
                this.greenFlagTimer.startSeconds(5);
                broadcastChatMessage(server, "§a§l[MotoGP] DRAPEAU VERT ! Début de la séance (" + (sessionDurationSec / 60) + " min).");
                if (server != null) {
                    CircuitFlagManager.setCircuitFlag(server.overworld(), cleanCircuit, FlagPanelTileEntity.FlagState.GREEN_FLASHING);
                }
            } else {
                this.phaseTimeRemaining = 0;
                this.phaseTimer.stop();
                this.lapsRemaining = this.totalLaps;
                this.lapsCompleted.clear();
                this.raceProgressMap.clear();
                this.greenFlagTimerSec = 5;
                this.greenFlagTimer.startSeconds(5);
                broadcastChatMessage(server, "§a§l[MotoGP] LIGHTS OUT ! DÉPART DE LA COURSE !");
                if (server != null) {
                    CircuitFlagManager.setCircuitFlag(server.overworld(), cleanCircuit, FlagPanelTileEntity.FlagState.GREEN_FLASHING);
                }
            }

            TrackLimitManager.resetAll();
            // Do NOT reset PenaltyManager here: Jump Start LLPs were issued before lights out.
            restartRun = false;

            if (server != null) {
                RaceStartLightingManager.turnOffAllLights(server.overworld());
            }
        } else if (newPhase == RacePhase.FINISH) {
            JumpStartDetector.stop();
            this.phaseTimeRemaining = 0;
            this.phaseTimer.stop();
            this.finishCooldownSec = 0;
            this.finishResultsSent = false;
            this.finishTimer.startSeconds(30 + (isTimedSession(GPManager.getCurrentSession()) ? 65 : 125));
            if (server != null) {
                CircuitFlagManager.setCircuitFlag(server.overworld(), GPManager.getCurrentHashtag(), FlagPanelTileEntity.FlagState.OFF);
            }
        }

        if (server != null) GPData.markDirty(server.overworld());
        syncToAll();
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        // Important : restaurer GPData avant le premier tick, meme sans joueur connecte.
        GPData.get(server.overworld());
        // Capture the interrupted race BEFORE the RED FLAG freezes the tick.
        // This also works with no player connected and after a server reload.
        boolean redFlag = CircuitFlagManager.isRedFlagActive();
        RaceDirectionManager.get().observe(this, redFlag, server.overworld());

        if (isPaused) {
            phaseTimer.pause();
            restartTimer.pause();
            greenFlagTimer.pause();
            finishTimer.pause();
            confirmStartTimer.pause();
            RaceStartLightingManager.pauseSequence();
            return;
        }

        // Decompte "Pit Lane opens in" pendant un RED FLAG en seance chronometree
        if (restartTimer.isRunning() || restartCountdownSec > 0) {
            if (!redFlag) {
                // Si le RED FLAG a ete retire manuellement avant la fin du compteur
                restartTimer.stop();
                restartCountdownSec = 0;
                syncToAll();
            } else {
                phaseTimer.pause();
                restartTimer.resume();
                int newRestartSec = restartTimer.getRemainingSecondsCeil();
                if (newRestartSec != restartCountdownSec) {
                    restartCountdownSec = newRestartSec;
                    if (newRestartSec <= 0) {
                        restartTimer.stop();
                        restartCountdownSec = 0;
                        // L'ouverture est la fin explicite du RED FLAG. Le setter
                        // normal respecte la priorite des drapeaux et refuserait
                        // donc GREEN (priorite inferieure) tant que RED est actif.
                        // Remplacer uniquement le rouge attendu conserve la priorite
                        // generale tout en debloquant le chrono et la pit lane.
                        if (!CircuitFlagManager.replaceCircuitFlag(server.overworld(),
                                GPManager.getCurrentHashtag(), FlagPanelTileEntity.FlagState.RED_FLASHING,
                                FlagPanelTileEntity.FlagState.GREEN_FLASHING)) {
                            CircuitFlagManager.setCircuitFlag(server.overworld(),
                                    GPManager.getCurrentHashtag(), FlagPanelTileEntity.FlagState.GREEN_FLASHING);
                        }
                        broadcastChatMessage(server, "§a[MotoGP] PITLANE OUVERTE ! Drapeau vert — reprise de la séance.");
                        phaseTimer.resume();
                    }
                    GPData.markDirty(server.overworld());
                    syncToAll();
                }
                return;
            }
        }

        // RED FLAG est un verrou serveur : il suspend feux, chrono de seance et cooldown FINISH.
        if (redFlag) {
            phaseTimer.pause();
            greenFlagTimer.pause();
            finishTimer.pause();
            confirmStartTimer.pause();
            RaceStartLightingManager.pauseSequence();
            return;
        }

        if (greenFlagTimer.isRunning() || greenFlagTimerSec > 0) {
            greenFlagTimer.resume();
            int newGreenSec = greenFlagTimer.getRemainingSecondsCeil();
            if (newGreenSec != greenFlagTimerSec) {
                greenFlagTimerSec = newGreenSec;
                if (newGreenSec <= 0) {
                    greenFlagTimer.stop();
                    CircuitFlagManager.setCircuitFlag(server.overworld(), GPManager.getCurrentHashtag(), FlagPanelTileEntity.FlagState.OFF);
                }
                syncToAll();
            }
        }

        if (currentPhase == RacePhase.START_SEQUENCE) {
            JumpStartDetector.tick(server);
            boolean lightsStillActive = RaceStartLightingManager.tickStartSequence(server.overworld());
            if (!lightsStillActive) {
                setPhase(RacePhase.RACE);
            }
            return;
        }

        boolean isTimed = isTimedSession(GPManager.getCurrentSession());
        boolean activeTimedPhase = (currentPhase != RacePhase.IDLE && currentPhase != RacePhase.RACE && currentPhase != RacePhase.FINISH)
                || (currentPhase == RacePhase.RACE && isTimed);

        if (currentPhase == RacePhase.WARMUP_LAP) {
            if (startConfirmed) {
                confirmStartTimer.resume();
                int newSec = confirmStartTimer.getRemainingSecondsCeil();
                if (newSec != phaseTimeRemaining) {
                    phaseTimeRemaining = newSec;
                    GPData.markDirty(server.overworld());
                    syncToAll();
                }
                if (newSec <= 0) {
                    confirmStartTimer.stop();
                    startConfirmed = false;
                    setPhase(RacePhase.START_SEQUENCE);
                }
            } else {
                phaseTimer.resume();
                int newSec = phaseTimer.getRemainingSecondsCeil();
                if (newSec != phaseTimeRemaining) {
                    phaseTimeRemaining = newSec;
                    GPData.markDirty(server.overworld());
                    syncToAll();
                }
                if (newSec <= 0 && !warmupTimeoutNotified) {
                    warmupTimeoutNotified = true;
                    phaseTimeRemaining = 0;
                    phaseTimer.stop();
                    broadcastChatMessage(server, "§e[MotoGP] Tour de chauffe terminé : utilisez §f/gp start confirm §epour lancer les feux de départ.");
                    syncToAll();
                }
            }
        } else if (activeTimedPhase) {
            phaseTimer.resume();
            int newSec = phaseTimer.getRemainingSecondsCeil();
            if (newSec != phaseTimeRemaining) {
                phaseTimeRemaining = newSec;
                GPData.markDirty(server.overworld());
                syncToAll();
            }
            if (newSec <= 0) {
                if (currentPhase == RacePhase.RACE && isTimed) {
                    broadcastChatMessage(server, "§e§l[MotoGP] DRAPEAU À DAMIER ! Fin de séance, terminez votre tour lancé !");
                    setPhase(RacePhase.FINISH);
                } else {
                    nextPhase();
                }
            }
        } else if (currentPhase == RacePhase.FINISH) {
            finishTimer.resume();
            int totalCooldownSec = 30 + (isTimed ? 65 : 125);
            int remSec = finishTimer.getRemainingSecondsCeil();
            int elapsedSec = Math.max(0, totalCooldownSec - remSec);
            if (elapsedSec != finishCooldownSec) {
                finishCooldownSec = elapsedSec;
                GPData.markDirty(server.overworld());
            }
            if (remSec <= 0) {
                finishTimer.stop();
                setPhase(RacePhase.IDLE);
            }
        }
    }

    public void onPlayerSectorCompleted(ServerPlayerEntity player, int sectorId, long now) {
        // Do not advance partial-sector classification after the race is interrupted.
        if (CircuitFlagManager.isRedFlagActive()) return;
        if (currentPhase != RacePhase.RACE && currentPhase != RacePhase.FINISH) return;

        PilotRaceProgress progress = raceProgressMap.computeIfAbsent(player.getUUID(),
                u -> new PilotRaceProgress(u, player.getName().getString()));

        progress.name = player.getName().getString();
        progress.lastSector = sectorId;
        progress.lastSectorTimestamp = now;

        String waypointKey = "L" + progress.lapsCompleted + "_S" + sectorId;
        progress.waypointTimestamps.put(waypointKey, now);

        syncToAll();
    }

    public void onLapCrossed(ServerPlayerEntity player) {
        if (!RaceSafetyManager.eligible(player.getUUID())) return;
        // Complete laps must be frozen the moment RED FLAG becomes active.
        if (CircuitFlagManager.isRedFlagActive()) return;
        boolean isTimed = isTimedSession(GPManager.getCurrentSession());

        if (isTimed) {
            if (currentPhase == RacePhase.FINISH) {
                broadcastChatMessage(ServerLifecycleHooks.getCurrentServer(), "§e[MotoGP] " + player.getName().getString() + " a franchi le drapeau à damier (Tour de rentrée).");
            }

            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null) GPData.markDirty(server.overworld());
            syncToAll();
            return;
        }

        if (currentPhase == RacePhase.FINISH) {
            PilotRaceProgress progress = raceProgressMap.get(player.getUUID());
            if (progress != null && !progress.hasFinished) {
                progress.hasFinished = true;
                progress.finishTimestamp = System.currentTimeMillis();
                long totalTime = raceStartTimestamp > 0 ? (progress.finishTimestamp - raceStartTimestamp) : 0;
                progress.finishTimeFormatted = SectorManager.formatTime(totalTime);
                syncToAll();
            }
            return;
        }

        if (currentPhase != RacePhase.RACE) {
            player.sendMessage(new StringTextComponent("§e[MotoGP] Ligne franchie hors course (Phase: " + currentPhase + ")."), player.getUUID());
            return;
        }

        PenaltyManager.onPlayerCompleteLap(player);

        long now = System.currentTimeMillis();
        PilotRaceProgress progress = raceProgressMap.computeIfAbsent(player.getUUID(),
                u -> new PilotRaceProgress(u, player.getName().getString()));

        progress.name = player.getName().getString();
        int done = lapsCompleted.merge(player.getUUID(), 1, Integer::sum);
        progress.lapsCompleted = done;
        progress.lastSector = 0;
        progress.lastSectorTimestamp = now;

        String waypointKey = "L" + done + "_S0";
        progress.waypointTimestamps.put(waypointKey, now);

        int leader = lapsCompleted.values().stream().mapToInt(i -> i).max().orElse(0);
        this.lapsRemaining = Math.max(0, totalLaps - leader - adminLapOffset);

        if (done >= totalLaps) {
            progress.hasFinished = true;
            progress.finishTimestamp = now;

            long totalRaceDuration = (raceStartTimestamp > 0L && now >= raceStartTimestamp) ? (now - raceStartTimestamp) : 1000L;
            progress.finishTimeFormatted = SectorManager.formatTime(totalRaceDuration);

            this.lapsRemaining = 0;
            broadcastChatMessage(ServerLifecycleHooks.getCurrentServer(), "§6§l[MotoGP] " + player.getName().getString() + " REMPORTE LA COURSE ! DRAPEAU À DAMIER !");
            setPhase(RacePhase.FINISH);
            return;
        }

        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) GPData.markDirty(server.overworld());
        syncToAll();
    }

    public void restoreOneLap() {
        if (currentPhase == RacePhase.FINISH || CircuitFlagManager.isRedFlagActive()) return;
        if (adminLapOffset > 0) {
            adminLapOffset--;
            int leader = lapsCompleted.values().stream().mapToInt(i -> i).max().orElse(0);
            lapsRemaining = Math.max(0, totalLaps - leader - adminLapOffset);
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null) GPData.markDirty(server.overworld());
            syncToAll();
        }
    }

    public void onLapCrossed() {
        if (CircuitFlagManager.isRedFlagActive() || currentPhase == RacePhase.FINISH) return;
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

    public boolean pitLaneOpen() {
        return !CircuitFlagManager.isRedFlagActive() && !isPaused && restartCountdownSec <= 0
                && (currentPhase == RacePhase.SIGHTING_LAP && phaseTimeRemaining > 0
                || (currentPhase == RacePhase.RACE && (!isTimedSession(GPManager.getCurrentSession())
                || phaseTimeRemaining > 0)));
    }

    private String liveBadge(UUID id, String time) {
        if (RaceSafetyManager.isDisqualified(id)) return "DSQ";
        return RaceSafetyManager.inPits(id) ? "PIT:" + time : time;
    }

    public List<String> getLiveLeaderboardStrings() {
        boolean isTimed = isTimedSession(GPManager.getCurrentSession());

        if (isTimed) {
            List<Map.Entry<UUID, Long>> sorted = new ArrayList<>(SectorManager.getTotalBestTimeMap().entrySet());
            sorted.removeIf(e -> !GPManager.isParticipant(e.getKey()) && !simulatedRivalNames.containsKey(e.getKey()));
            sorted.sort(Map.Entry.comparingByValue());

            List<String> result = new ArrayList<>();
            long bestLap = sorted.isEmpty() ? 0 : sorted.get(0).getValue();

            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            for (int i = 0; i < sorted.size(); i++) {
                UUID u = sorted.get(i).getKey();
                long lap = sorted.get(i).getValue();
                String name = getPlayerName(server, u);

                String badge;
                if (i == 0) {
                    badge = SectorManager.formatTime(lap);
                } else {
                    long diff = lap - bestLap;
                    badge = "+" + String.format(Locale.US, "%.3f", diff / 1000.0);
                }
                result.add(name + "|" + liveBadge(u, badge));
            }

            for (String raw : GPManager.getRegisteredPilotNames()) {
                String clean = raw.replaceAll("^[0-9]+\\s+", "").split("\\|")[0].trim();
                boolean alreadyIn = result.stream().anyMatch(s -> s.split("\\|")[0].trim().equalsIgnoreCase(clean));
                if (!alreadyIn) {
                    result.add(clean + "|" + liveBadge(findUUIDByName(server, clean), "NC"));
                }
            }
            return result.isEmpty() ? GPManager.getRegisteredPilotNames() : result;
        }

        List<PilotRaceProgress> pilots = new ArrayList<>();
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();

        for (String raw : GPManager.getRegisteredPilotNames()) {
            String clean = raw.replaceAll("^[0-9]+\\s+", "").split("\\|")[0].trim();
            UUID u = findUUIDByName(server, clean);
            PilotRaceProgress prog = (u != null) ? raceProgressMap.get(u) : null;
            if (prog == null) {
                prog = new PilotRaceProgress(u != null ? u : UUID.randomUUID(), clean);
            } else {
                prog.name = clean;
            }

            final String checkName = clean;
            boolean alreadyListed = pilots.stream().anyMatch(p -> p.name.equalsIgnoreCase(checkName));
            if (!alreadyListed) {
                pilots.add(prog);
            }
        }

        pilots.sort((a, b) -> {
            if(RaceSafetyManager.isDisqualified(a.uuid)!=RaceSafetyManager.isDisqualified(b.uuid)) return RaceSafetyManager.isDisqualified(a.uuid)?1:-1;
            if (a.hasFinished && b.hasFinished) return Long.compare(a.finishTimestamp, b.finishTimestamp);
            if (a.hasFinished) return -1;
            if (b.hasFinished) return 1;

            if (a.lapsCompleted != b.lapsCompleted) return Integer.compare(b.lapsCompleted, a.lapsCompleted);
            if (a.lastSector != b.lastSector) return Integer.compare(b.lastSector, a.lastSector);
            return Long.compare(a.lastSectorTimestamp, b.lastSectorTimestamp);
        });

        List<String> result = new ArrayList<>();
        if (pilots.isEmpty()) return GPManager.getRegisteredPilotNames();

        PilotRaceProgress leader = pilots.get(0);

        for (int i = 0; i < pilots.size(); i++) {
            PilotRaceProgress p = pilots.get(i);
            String badge;

            if (i == 0) {
                if (currentPhase == RacePhase.FINISH && p.finishTimeFormatted != null) {
                    badge = p.finishTimeFormatted;
                } else {
                    badge = "LEADER";
                }
            } else {
                int lapDelta = leader.lapsCompleted - p.lapsCompleted;
                if (lapDelta > 0) {
                    badge = "+" + lapDelta + (lapDelta == 1 ? " LAP" : " LAPS");
                } else {
                    String commonWaypoint = "L" + p.lapsCompleted + "_S" + p.lastSector;
                    Long leaderTimeAtWaypoint = leader.waypointTimestamps.get(commonWaypoint);
                    Long pilotTimeAtWaypoint = p.waypointTimestamps.get(commonWaypoint);

                    if (leaderTimeAtWaypoint != null && pilotTimeAtWaypoint != null) {
                        long diffMs = pilotTimeAtWaypoint - leaderTimeAtWaypoint;
                        badge = "+" + String.format(Locale.US, "%.3f", Math.max(0, diffMs) / 1000.0);
                    } else if (p.lastSectorTimestamp > 0 && leader.lastSectorTimestamp > 0) {
                        long diffMs = p.lastSectorTimestamp - leader.lastSectorTimestamp;
                        badge = "+" + String.format(Locale.US, "%.3f", Math.abs(diffMs) / 1000.0);
                    } else {
                        badge = "DNF";
                    }
                }
            }
            result.add(p.name + "|" + liveBadge(p.uuid, badge));
        }
        return result;
    }

    // ─── COMMANDES DE SIMULATION SOLO ───────────────────────────────────────

    public void simulateRivalProgress(String name, int laps, int sector) {
        UUID fakeUuid = UUID.nameUUIDFromBytes(("RIVAL_" + name.toUpperCase()).getBytes());
        simulatedRivalNames.put(fakeUuid, name);

        PilotRaceProgress prog = raceProgressMap.computeIfAbsent(fakeUuid, u -> new PilotRaceProgress(u, name));
        prog.name = name;
        prog.lapsCompleted = laps;
        prog.lastSector = sector;
        prog.lastSectorTimestamp = System.currentTimeMillis();

        String waypointKey = "L" + laps + "_S" + sector;
        prog.waypointTimestamps.put(waypointKey, System.currentTimeMillis());

        this.lapsCompleted.put(fakeUuid, laps);

        if (laps >= this.totalLaps) {
            prog.hasFinished = true;
            prog.finishTimestamp = System.currentTimeMillis();
            prog.finishTimeFormatted = "19:30.125";
        }

        int leader = lapsCompleted.values().stream().mapToInt(i -> i).max().orElse(0);
        this.lapsRemaining = Math.max(0, totalLaps - leader - adminLapOffset);

        GPManager.registerPilotNameSilent(name);
        syncToAll();
    }

    public void simulatePlayerProgress(ServerPlayerEntity player, int laps, int sector) {
        UUID uuid = player.getUUID();
        PilotRaceProgress prog = raceProgressMap.computeIfAbsent(uuid, u -> new PilotRaceProgress(u, player.getName().getString()));
        prog.name = player.getName().getString();
        prog.lapsCompleted = laps;
        prog.lastSector = sector;
        prog.lastSectorTimestamp = System.currentTimeMillis();

        String waypointKey = "L" + laps + "_S" + sector;
        prog.waypointTimestamps.put(waypointKey, System.currentTimeMillis());

        this.lapsCompleted.put(uuid, laps);

        int leader = lapsCompleted.values().stream().mapToInt(i -> i).max().orElse(0);
        this.lapsRemaining = Math.max(0, totalLaps - leader - adminLapOffset);

        syncToAll();
    }

    public void simulateRivalLap(String name, long timeMs) {
        UUID fakeUuid = UUID.nameUUIDFromBytes(("RIVAL_" + name.toUpperCase()).getBytes());
        simulatedRivalNames.put(fakeUuid, name);

        SectorManager.registerSimulatedLap(fakeUuid, timeMs);
        GPManager.registerPilotNameSilent(name);
        syncToAll();
    }

    public void clearSimulatedRivals() {
        for (UUID u : simulatedRivalNames.keySet()) {
            raceProgressMap.remove(u);
            SectorManager.removePilotTiming(u);
            lapsCompleted.remove(u);
        }
        simulatedRivalNames.clear();
        GPManager.clearSimulatedPilotNames();
        syncToAll();
    }

    private String getPlayerName(MinecraftServer server, UUID uuid) {
        if (simulatedRivalNames.containsKey(uuid)) return simulatedRivalNames.get(uuid);
        if (server != null && server.getPlayerList() != null) {
            ServerPlayerEntity p = server.getPlayerList().getPlayer(uuid);
            if (p != null) return p.getName().getString();
        }
        return "PILOT";
    }

    private UUID findUUIDByName(MinecraftServer server, String name) {
        for (Map.Entry<UUID, String> e : simulatedRivalNames.entrySet()) {
            if (e.getValue().equalsIgnoreCase(name)) return e.getKey();
        }
        if (server != null && server.getPlayerList() != null) {
            for (ServerPlayerEntity p : server.getPlayerList().getPlayers()) {
                if (p.getName().getString().equalsIgnoreCase(name)) return p.getUUID();
            }
        }
        return null;
    }

    /** Called only after final world save; no writes to the stopped server. */
    public void clearAfterServerStop() {
        RaceSafetyManager.clearAll();
        currentPhase=RacePhase.IDLE; totalLaps=20; lapsRemaining=20;
        configuredRaceLaps=20; configuredSprintLaps=20; phaseTimeRemaining=0;
        waitingSightingSec=60; waitingGridSec=60; sessionDurationSec=3600;
        finishCooldownSec=0; restartCountdownSec=0; greenFlagTimerSec=0;
        phaseTimer.stop(); restartTimer.stop(); greenFlagTimer.stop(); finishTimer.stop(); confirmStartTimer.stop();
        finishResultsSent=false; startConfirmed=false; warmupTimeoutNotified=false; isPaused=false;
        raceStartTimestamp=0L; activeRaceId=null; restartRun=false; adminLapOffset=0;
        raceProgressMap.clear(); lapsCompleted.clear(); simulatedRivalNames.clear();
        SectorManager.resetAllTimings(); PenaltyManager.resetAll(); TrackLimitManager.resetAll(); JumpStartDetector.stop();
        CircuitFlagManager.restoreAllFlags(java.util.Collections.emptyMap());
        RaceDirectionManager.get().clearForSetup(null);
    }

    public void reset() {
        RaceSafetyManager.resetForRace();
        // reset() sert aussi a /gp set et /gp session : il faut vider Race Direction.
        // Cela ne s'execute JAMAIS pendant le restart, qui a son entree dediee.
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        this.activeRaceId = null;
        this.currentPhase = RacePhase.IDLE;
        this.lapsRemaining = this.totalLaps;
        this.phaseTimeRemaining = 0;
        this.restartCountdownSec = 0;
        this.greenFlagTimerSec = 0;
        this.finishCooldownSec = 0;
        this.finishResultsSent = false;
        this.startConfirmed = false;
        this.warmupTimeoutNotified = false;
        this.phaseTimer.stop();
        this.restartTimer.stop();
        this.greenFlagTimer.stop();
        this.finishTimer.stop();
        this.confirmStartTimer.stop();
        this.isPaused = false;
        this.lapsCompleted.clear();
        this.raceProgressMap.clear();
        this.simulatedRivalNames.clear();
        this.adminLapOffset = 0;
        this.raceStartTimestamp = 0L;
        SectorManager.resetAllTimings();
        RaceDirectionManager.get().clearForSetup(server == null ? null : server.overworld());
        if (server != null) {
            clearPreviousResults(server);
            RaceStartLightingManager.turnOffAllLights(server.overworld());
            CircuitFlagManager.setCircuitFlag(server.overworld(), GPManager.getCurrentHashtag(), FlagPanelTileEntity.FlagState.OFF);
            GPData.markDirty(server.overworld());
        }
        syncToAll();
    }

    /** Dismiss an older FINISH results overlay before a new race or restart. */
    private void clearPreviousResults(MinecraftServer server) {
        if (server == null || server.getPlayerList() == null) return;
        BroadcastPresentation.resetSession();
    }

    private void broadcastChatMessage(MinecraftServer server, String text) {
        if (server != null && server.getPlayerList() != null) {
            ITextComponent comp = new StringTextComponent(text);
            for (ServerPlayerEntity p : server.getPlayerList().getPlayers()) {
                p.sendMessage(comp, p.getUUID());
            }
        }
    }

    /**
     * V25 : les champs de tours du paquet TV decrivent TOUJOURS la manche en cours.
     * Une manche de restart choisie pour quatre tours reste 0..4/4, meme sous
     * RED FLAG. Le total original (ex. 20) et la progression cumulee (ex. 16/20)
     * restent suivis SEPAREMENT par RaceDirectionManager pour le reglement.
     * Ne jamais remplacer les tours du segment par le cumul dans le paquet HUD.
     */
    public int getBroadcastTotalLaps() {
        return Math.max(1, totalLaps);
    }

    public int getBroadcastLapsRemaining() {
        return Math.max(0, lapsRemaining);
    }

    public void syncToAll() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || server.getPlayerList() == null || server.getPlayerList().getPlayers().isEmpty()) {
            return;
        }

        for (ServerPlayerEntity player : server.getPlayerList().getPlayers()) syncToPlayer(player);
    }

    public void syncToPlayer(ServerPlayerEntity player) {
        List<String> rankedPilots = getLiveLeaderboardStrings();

        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new PacketSyncRaceState(
                        GPManager.getCurrentCategory(),
                        GPManager.getCurrentSession(),
                        GPManager.getCurrentHashtag(),
                        currentPhase,
                        getBroadcastTotalLaps(),
                        getBroadcastLapsRemaining(),
                        phaseTimeRemaining,
                        sessionDurationSec,
                        isPaused || CircuitFlagManager.isRedFlagActive(),
                        RaceSafetyRules.hudEnabled(GPManager.isHudVisible(), GPManager.isParticipant(player.getUUID())),
                        GPManager.getHudAnimationId(),
                        GPManager.isTowerRequested(),
                        rankedPilots,
                        GPManager.getAllCustomPilotNumbers(),
                        CircuitFlagManager.getDisplayedCircuitFlag(GPManager.getCurrentHashtag()).name(),
                        this.restartCountdownSec,
                        this.startConfirmed,
                        PenaltyManager.getAllPilotWarnings(),
                        PenaltyManager.getAllPilotLlps()
                ));
    }

    public void restoreFullState(RacePhase phase, int totalLaps, int lapsRemaining, int timeRemaining, int sessionDuration, boolean isPaused, Map<UUID, Integer> lapsMap) {
        this.currentPhase = phase;
        this.totalLaps = totalLaps;
        this.lapsRemaining = lapsRemaining;
        // Repair saves made while BROADCAST_START had no countdown (old versions).
        this.phaseTimeRemaining = phase == RacePhase.BROADCAST_START && timeRemaining <= 0 ? 5 : timeRemaining;
        this.sessionDurationSec = sessionDuration > 0 ? sessionDuration : 3600;
        this.isPaused = isPaused;
        this.restartCountdownSec = 0;
        this.greenFlagTimerSec = 0;
        this.finishCooldownSec = 0;
        this.finishResultsSent = false;
        this.startConfirmed = false;
        this.warmupTimeoutNotified = (phase == RacePhase.WARMUP_LAP && this.phaseTimeRemaining <= 0);
        this.phaseTimer.setPausedSeconds(this.phaseTimeRemaining);
        this.restartTimer.stop();
        this.greenFlagTimer.stop();
        this.confirmStartTimer.stop();
        if (phase == RacePhase.FINISH) {
            this.finishTimer.startSeconds(30 + (isTimedSession(GPManager.getCurrentSession()) ? 65 : 125));
            this.finishTimer.pause();
        } else {
            this.finishTimer.stop();
        }
        this.lapsCompleted.clear();
        this.raceProgressMap.clear();
        this.simulatedRivalNames.clear();
        this.adminLapOffset = 0; // overwritten when supplemental NBT is present
        if (lapsMap != null) {
            this.lapsCompleted.putAll(lapsMap);
            for (Map.Entry<UUID, Integer> e : lapsMap.entrySet()) {
                PilotRaceProgress progress = new PilotRaceProgress(e.getKey(), "");
                progress.lapsCompleted = Math.max(0, e.getValue());
                raceProgressMap.put(e.getKey(), progress);
            }
        }
    }

    /** Preset only: changing it NEVER changes a running or interrupted GP. */
    public boolean configureLapsForSession(String session, int laps, ServerWorld world) {
        if (!isConfigurableRaceSession(session) || laps < 1 || laps > 100 || !RaceSafetyRules.lapsEditable(currentPhase,CircuitFlagManager.isRedFlagActive())) return false;
        // Charge la sauvegarde avant la premiere ecriture NBT de ce monde.
        if (world != null) GPData.get(world);
        if (isSprintSession(session)) configuredSprintLaps = laps;
        else configuredRaceLaps = laps;
        totalLaps=laps; lapsRemaining=laps;
        if(currentPhase==RacePhase.IDLE) { activeRaceId=null; RaceDirectionManager.get().clearForSetup(world); }
        else RaceDirectionManager.get().configureSegment(laps,world);
        syncToAll();
        if (world != null) GPData.markDirty(world);
        return true;
    }

    public int getConfiguredRaceLaps() { return configuredRaceLaps; }
    public int getConfiguredSprintLaps() { return configuredSprintLaps; }

    public int getConfiguredLapsForSession(String session) {
        return isSprintSession(session) ? configuredSprintLaps : configuredRaceLaps;
    }

    public void restoreLapsConfiguration(int raceLaps, int sprintLaps) {
        configuredRaceLaps = raceLaps >= 1 && raceLaps <= 100 ? raceLaps : 20;
        configuredSprintLaps = sprintLaps >= 1 && sprintLaps <= 100 ? sprintLaps : 20;
    }

    private static boolean isSprintSession(String session) {
        return session != null && (session.trim().equalsIgnoreCase("SPRINT")
                || session.trim().equalsIgnoreCase("SPR"));
    }

    public static boolean isConfigurableRaceSession(String session) {
        if (session == null) return false;
        String s = session.trim().replace('_', ' ').toUpperCase(Locale.ROOT);
        return s.equals("RACE") || s.equals("GRAND PRIX") || s.equals("SPRINT") || s.equals("SPR");
    }

    /** Restore supplemental counters stored since V18; older worlds default to zero/60. */
    public void restoreSupplementalState(int sightingSeconds, int manualLapOffset) {
        this.waitingSightingSec = Math.max(0, sightingSeconds);
        this.adminLapOffset = Math.max(0, manualLapOffset);
    }

    public int getWaitingSightingSec() { return waitingSightingSec; }
    public int getAdminLapOffset() { return adminLapOffset; }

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

    public static boolean isRaceSession(String session) {
        if (session == null || session.trim().isEmpty()) return true;
        String s = session.replace("_", " ").trim().toUpperCase();
        if (isTimedSession(s)) return false;
        return s.contains("RAC") || s.contains("GRAND PRIX") || s.contains("GP") || s.contains("SPR");
    }

    public UUID getActiveRaceId() { return activeRaceId; }
    /** Appelle UNIQUEMENT depuis GPData.load pour reconstruire les anciennes sauvegardes. */
    public void restoreActiveRaceId(UUID id) { this.activeRaceId = id; }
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
