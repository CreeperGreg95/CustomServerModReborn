package com.creepergreg.mmcustomservermod.motogp.logic;

import com.creepergreg.mmcustomservermod.motogp.data.GPData;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.world.server.ServerWorld;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server-side sporting decisions. This never changes the flag automatically. */
public final class RaceDirectionManager {
    public enum Decision { NONE, RED_FLAG, RESTART_PREPARED, CANCELLED, FINISHED }
    public enum Grid { ORIGINAL, PREVIOUS }
    private static final RaceDirectionManager INSTANCE = new RaceDirectionManager();
    public static RaceDirectionManager get() { return INSTANCE; }
    private UUID activeRaceId;
    private int originalDistance;
    private int segmentDistance;
    private int completedBeforeSegment;
    private int interruptedCompleted;
    private int segmentLeaderLaps;
    // Nombre d interruptions successives, sans remise a zero aux restarts.
    private int redFlagCount;
    // Nombre de vrais departs (Lights Out), distinct des procedures avortees.
    private int lightsOutCount;
    // True when a legacy save did not keep the complete event history. We
    // recover only a demonstrable LOWER BOUND, never fabricate an exact count.
    private boolean historicalCountsEstimated;
    private boolean interruptionCaptured;
    private boolean lastRedFlag;
    private Decision decision = Decision.NONE;
    private Grid restartGrid = Grid.ORIGINAL;
    // 0 = aucune decision finale, 0.5 = demi-points, 1 = points entiers.
    private double pointsMultiplier = 0.0D;
    private final Map<UUID, Integer> frozenLaps = new HashMap<>();
    private final List<UUID> frozenGrid = new ArrayList<>();
    private RaceDirectionManager() {}

    /** Nouvelle course explicite, identifiee par le meme UUID que RaceStateManager. */
    public void newRace(int laps, ServerWorld world, UUID raceId) {
        activeRaceId = raceId;
        originalDistance = Math.max(1, laps);
        segmentDistance = Math.max(1, laps);
        completedBeforeSegment = 0;
        interruptedCompleted = 0;
        segmentLeaderLaps = 0;
        redFlagCount = 0;
        lightsOutCount = 0;
        historicalCountsEstimated = false;
        interruptionCaptured = false;
        lastRedFlag = false;
        restartGrid = Grid.ORIGINAL;
        decision = Decision.NONE;
        pointsMultiplier = 0.0D;
        frozenLaps.clear();
        frozenGrid.clear();
        dirty(world);
    }

    /** Compatibilite des appels externes V20 ; les deux singletons restent lies. */
    public void newRace(int laps, ServerWorld world) {
        newRace(laps, world, RaceStateManager.INSTANCE.getActiveRaceId());
    }

    /** /gp set, /gp session et changement de GP : plus aucun resultat fantome. */
    public void clearForSetup(ServerWorld world) {
        activeRaceId = null;
        originalDistance = 0;
        segmentDistance = 0;
        completedBeforeSegment = 0;
        interruptedCompleted = 0;
        segmentLeaderLaps = 0;
        redFlagCount = 0;
        lightsOutCount = 0;
        historicalCountsEstimated = false;
        interruptionCaptured = false;
        lastRedFlag = false;
        restartGrid = Grid.ORIGINAL;
        decision = Decision.NONE;
        pointsMultiplier = 0.0D;
        frozenLaps.clear();
        frozenGrid.clear();
        dirty(world);
    }

    public UUID getActiveRaceId() { return activeRaceId; }
    public boolean matchesRace(RaceStateManager race) {
        return activeRaceId != null && activeRaceId.equals(race.getActiveRaceId());
    }

    /**
     * Mise a niveau des sauvegardes V20 sans identifiants : conserve les vraies
     * decisions, mais refuse d'associer une ancienne FINISHED a une course RACE.
     * Aucun tour ou penalite de la course active n'est efface.
     * Renvoie true si une sauvegarde NBT de migration est requise.
     */
    public boolean reconcileLoadedRace(RaceStateManager race) {
        RacePhase phase = race.getCurrentPhase();
        UUID runId = race.getActiveRaceId();
        boolean hasLiveRace = phase == RacePhase.RACE || phase == RacePhase.START_SEQUENCE
                || phase == RacePhase.BROADCAST_START || phase == RacePhase.WAITING_SIGHTING
                || phase == RacePhase.SIGHTING_LAP || phase == RacePhase.WAITING_GRID
                || phase == RacePhase.WARMUP_LAP;
        // Une FINISHED pendant une phase RACE est impossible hors /gp phase forcee.
        boolean obsoleteFinalDecision = phase == RacePhase.RACE && hasOfficialPointsDecision();

        if (hasLiveRace && (obsoleteFinalDecision
                || (runId != null && activeRaceId != null && !runId.equals(activeRaceId)))) {
            // Priorite au gestionnaire de course pour une manche deja en cours.
            if (runId == null) {
                runId = UUID.randomUUID();
                race.restoreActiveRaceId(runId);
            }
            newRace(race.getTotalLaps(), null, runId);
            return true;
        }

        if (runId == null && (hasLiveRace || phase == RacePhase.FINISH)) {
            runId = UUID.randomUUID();
            race.restoreActiveRaceId(runId);
            if (activeRaceId == null) {
                if (originalDistance <= 0 || (hasLiveRace && decision == Decision.NONE
                        && originalDistance != race.getTotalLaps())) {
                    newRace(race.getTotalLaps(), null, runId);
                } else {
                    activeRaceId = runId; // V20 : preserve l'interruption en cours.
                }
            } else if (!activeRaceId.equals(runId)) {
                newRace(race.getTotalLaps(), null, runId);
            }
            return true;
        }
        if (runId != null && activeRaceId == null && hasLiveRace) {
            // Ancien snapshot RD sans identifiant : ne jamais ecraser une vraie interruption.
            if (decision == Decision.RED_FLAG || decision == Decision.RESTART_PREPARED) {
                activeRaceId = runId;
            } else {
                newRace(race.getTotalLaps(), null, runId);
            }
            return true;
        }
        if (!hasLiveRace && phase == RacePhase.IDLE && runId != null
                && activeRaceId != null && !activeRaceId.equals(runId)) {
            // Conserver l'historique officiel tant qu'aucun nouveau GP n'est configure.
            race.restoreActiveRaceId(null);
            return true;
        }
        return false;
    }

    /** Called every server tick, even while the session is paused. */
    public void observe(RaceStateManager race, boolean red, ServerWorld world) {
        if (!matchesRace(race)) return;
        boolean raceSession = RaceStateManager.isRaceSession(GPManager.getCurrentSession());
        boolean inRace = race.getCurrentPhase() == RacePhase.RACE;
        // Un nouveau rouge pendant la preparation du restart annule le depart,
        // sans inventer des tours qui n'ont pas ete courus.
        boolean restartPreparation = decision == Decision.RESTART_PREPARED
                && race.isRestartPreparationPhase();
        boolean awaitingCapture = !interruptionCaptured
                && (decision == Decision.NONE || decision == Decision.RESTART_PREPARED);
        if (red && raceSession && awaitingCapture && (inRace || restartPreparation)) {
            capture(race, world);
        }
        lastRedFlag = red;
        repairLegacyEventCounters(race, world);
    }

    /**
     * V21/V22 worlds can contain the cumulative race distance but lack event
     * counters. A positive completedBeforeSegment proves at least one prior
     * interrupted segment. When the next segment has reached Lights Out,
     * there have necessarily been at least two starts; if that segment is
     * interrupted too, at least two RED FLAG events. Earlier events cannot
     * be reconstructed exactly, so the HUD status labels inferred counts.
     */
    public void repairLegacyEventCounters(RaceStateManager race, ServerWorld world) {
        if (!matchesRace(race)) return;
        int minStarts = 0;
        int minReds = 0;
        RacePhase phase = race.getCurrentPhase();
        boolean started = phase == RacePhase.RACE || phase == RacePhase.FINISH;

        if (completedBeforeSegment > 0) {
            minStarts = started ? 2 : 1;
            minReds = interruptionCaptured ? 2 : 1;
        } else {
            if (started) minStarts = 1;
            if (interruptionCaptured) minReds = 1;
        }

        if (lightsOutCount < minStarts || redFlagCount < minReds) {
            lightsOutCount = Math.max(lightsOutCount, minStarts);
            redFlagCount = Math.max(redFlagCount, minReds);
            historicalCountsEstimated = true;
            dirty(world);
        }
    }

    public boolean hasEstimatedEventCounters() { return historicalCountsEstimated; }

    public void capture(RaceStateManager race, ServerWorld world) {
        if (!matchesRace(race)) return;
        // An approved/final decision cannot be overwritten by a later status check.
        if (interruptionCaptured || decision == Decision.CANCELLED || decision == Decision.FINISHED) return;
        if (originalDistance <= 0) originalDistance = Math.max(1, race.getTotalLaps());
        frozenLaps.clear();
        frozenLaps.putAll(race.getLapsCompletedMap());
        segmentLeaderLaps = Math.max(0, race.getTotalLaps() - race.getLapsRemaining());
        segmentDistance = race.getTotalLaps();
        interruptedCompleted = Math.min(originalDistance, completedBeforeSegment + segmentLeaderLaps);
        frozenGrid.clear();
        frozenLaps.entrySet().stream()
                .sorted(Comparator.<Map.Entry<UUID, Integer>>comparingInt(Map.Entry::getValue).reversed()
                        .thenComparing(e -> e.getKey().toString()))
                .forEach(e -> frozenGrid.add(e.getKey()));
        interruptionCaptured = true;
        redFlagCount++;
        decision = Decision.RED_FLAG;
        dirty(world);
    }

    // These methods report AVAILABLE ACTIONS, not historical threshold conditions.
    public int getSegmentDistance() { return segmentDistance > 0 ? segmentDistance : Math.max(1,RaceStateManager.INSTANCE.getTotalLaps()); }
    public int getSegmentCompleted() { return interruptionCaptured ? segmentLeaderLaps : Math.max(0,RaceStateManager.INSTANCE.getTotalLaps()-RaceStateManager.INSTANCE.getLapsRemaining()); }
    public boolean canRestart() { return decision==Decision.RED_FLAG && interruptionCaptured && RaceSafetyRules.canRestart(getSegmentCompleted(),getSegmentDistance()); }
    public boolean canCancel() { return decision==Decision.RED_FLAG && interruptionCaptured && RaceSafetyRules.halfPoints(getSegmentCompleted(),getSegmentDistance()); }
    public boolean mustFinish() { return decision==Decision.RED_FLAG && interruptionCaptured && RaceSafetyRules.mustFinish(getSegmentCompleted(),getSegmentDistance()); }
    public void configureSegment(int laps,ServerWorld world) {
        segmentDistance=laps;
        if(completedBeforeSegment==0 && lightsOutCount==0) originalDistance=laps;
        dirty(world);
    }

    /** Cumulative completed FULL laps: an interruption freezes the official value. */
    public int getCurrentCompleted(RaceStateManager race) {
        if (interruptionCaptured || hasOfficialPointsDecision()) return interruptedCompleted;
        int segmentLeader = race.getLapsCompletedMap().values().stream()
                .mapToInt(Integer::intValue).max().orElse(0);
        int total = originalDistance > 0 ? originalDistance : Math.max(1, race.getTotalLaps());
        return Math.min(total, completedBeforeSegment + segmentLeader);
    }

    /** Existing worlds without the RaceDirection tag gain a safe base distance. */
    public void reconcileMissingDistance(RaceStateManager race) {
        if (originalDistance <= 0 && !interruptionCaptured && !hasOfficialPointsDecision()) {
            originalDistance = Math.max(1, race.getTotalLaps());
        }
    }
    public int getCompletedBeforeSegment() { return completedBeforeSegment; }
    public int getRedFlagCount() { return redFlagCount; }
    public int getLightsOutCount() { return lightsOutCount; }

    /** Ne compter que les vrais depart, apres extinction des feux. */
    public void recordLightsOut(ServerWorld world) {
        lightsOutCount++;
        dirty(world);
    }

    public int getOriginalDistance() { return originalDistance; }
    public int getInterruptedCompleted() { return interruptedCompleted; }
    public Decision getDecision() { return decision; }
    public Grid getRestartGrid() { return restartGrid; }
    public double getPointsMultiplier() { return pointsMultiplier; }
    public boolean hasOfficialPointsDecision() { return decision == Decision.CANCELLED || decision == Decision.FINISHED; }
    public List<UUID> getFrozenGrid() { return new ArrayList<>(frozenGrid); }

    public boolean approveRestart(RaceStateManager race, int laps, Grid grid, ServerWorld world) {
        if (!matchesRace(race) || !canRestart() || laps < 1 || grid == null
                || laps > Math.max(0, getSegmentDistance() - getSegmentCompleted())) return false;
        // We add only the completed laps of the interrupted segment, not its planned length.
        completedBeforeSegment = interruptedCompleted;
        segmentDistance = laps;
        interruptionCaptured = false;
        decision = Decision.RESTART_PREPARED;
        pointsMultiplier = 0.0D;
        restartGrid = grid;
        dirty(world);
        return true;
    }

    public boolean cancel(ServerWorld world) {
        if (!canCancel()) return false;
        decision = Decision.CANCELLED;
        pointsMultiplier = 0.5D;
        dirty(world);
        return true;
    }

    public boolean finish(ServerWorld world) {
        if (!mustFinish()) return false;
        decision = Decision.FINISHED;
        pointsMultiplier = 1.0D;
        dirty(world);
        return true;
    }

    public CompoundNBT save() {
        CompoundNBT tag = new CompoundNBT();
        if (activeRaceId != null) tag.putString("RaceId", activeRaceId.toString());
        tag.putInt("OriginalDistance", originalDistance);
        tag.putInt("SegmentDistance",segmentDistance);
        tag.putInt("CompletedBeforeSegment", completedBeforeSegment);
        tag.putInt("InterruptedCompleted", interruptedCompleted);
        tag.putInt("SegmentLeaderLaps", segmentLeaderLaps);
        tag.putInt("RedFlagCount", redFlagCount);
        tag.putInt("LightsOutCount", lightsOutCount);
        tag.putBoolean("HistoricalCountersEstimated", historicalCountsEstimated);
        tag.putBoolean("Captured", interruptionCaptured);
        tag.putBoolean("LastRed", lastRedFlag);
        tag.putString("Decision", decision.name());
        tag.putDouble("PointsMultiplier", pointsMultiplier);
        tag.putString("RestartGrid", restartGrid.name());
        CompoundNBT laps = new CompoundNBT();
        for (Map.Entry<UUID, Integer> e : frozenLaps.entrySet()) laps.putInt(e.getKey().toString(), e.getValue());
        tag.put("FrozenLaps", laps);
        return tag;
    }

    public void load(CompoundNBT tag) {
        activeRaceId = null;
        if (tag.contains("RaceId", 8)) {
            try { activeRaceId = UUID.fromString(tag.getString("RaceId")); }
            catch (IllegalArgumentException ignored) { }
        }
        originalDistance = tag.getInt("OriginalDistance");
        segmentDistance = tag.getInt("SegmentDistance");
        completedBeforeSegment = tag.getInt("CompletedBeforeSegment");
        interruptedCompleted = tag.getInt("InterruptedCompleted");
        segmentLeaderLaps = tag.getInt("SegmentLeaderLaps");
        redFlagCount = Math.max(0, tag.getInt("RedFlagCount"));
        lightsOutCount = Math.max(0, tag.getInt("LightsOutCount"));
        historicalCountsEstimated = tag.getBoolean("HistoricalCountersEstimated");
        interruptionCaptured = tag.getBoolean("Captured");
        lastRedFlag = tag.getBoolean("LastRed");
        try { decision = Decision.valueOf(tag.getString("Decision")); }
        catch (IllegalArgumentException ex) { decision = Decision.NONE; }
        pointsMultiplier = tag.contains("PointsMultiplier", 6) ? tag.getDouble("PointsMultiplier")
                : (decision == Decision.FINISHED ? 1.0D : decision == Decision.CANCELLED ? 0.5D : 0.0D);
        try { restartGrid = Grid.valueOf(tag.getString("RestartGrid")); }
        catch (IllegalArgumentException ex) { restartGrid = Grid.ORIGINAL; }
        frozenLaps.clear(); frozenGrid.clear();
        CompoundNBT laps = tag.getCompound("FrozenLaps");
        for (String key : laps.getAllKeys()) {
            try { frozenLaps.put(UUID.fromString(key), laps.getInt(key)); }
            catch (IllegalArgumentException ignored) { }
        }
        frozenLaps.entrySet().stream()
                .sorted(Comparator.<Map.Entry<UUID, Integer>>comparingInt(Map.Entry::getValue).reversed()
                        .thenComparing(e -> e.getKey().toString()))
                .forEach(e -> frozenGrid.add(e.getKey()));
    }

    private void dirty(ServerWorld world) { if (world != null) GPData.markDirty(world); }
}
