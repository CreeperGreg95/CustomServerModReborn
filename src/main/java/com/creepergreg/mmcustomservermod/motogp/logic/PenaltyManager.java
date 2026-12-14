package com.creepergreg.mmcustomservermod.motogp.logic;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.text.StringTextComponent;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class PenaltyManager {
    private static final Map<UUID, Integer> warnings = new HashMap<>();
    private static final Map<UUID, Integer> pendingLLP = new HashMap<>();
    private static final Map<UUID, Integer> lapsSinceLLPReceived = new HashMap<>();
    private static final Map<UUID, Long> lastPitLaneIrregularityNanos = new HashMap<>();
    private static final Map<UUID, Double> postRaceTimePenalties = new HashMap<>();
    private static final Map<UUID, String> pilotNames = new HashMap<>();

    public static boolean isRaceSessionType() {
        String session = RaceSessionRules.normalize(GPManager.getCurrentSession());
        return !session.isEmpty() && RaceStateManager.isRaceSession(session)
                && !RaceStateManager.isTimedSession(session);
    }

    private static boolean raceSessionActive() {
        return isRaceSessionType() && RaceStateManager.INSTANCE.getCurrentPhase() == RacePhase.RACE;
    }

    private static boolean canReceiveDuringLiveSession() {
        String session = RaceSessionRules.normalize(GPManager.getCurrentSession());
        return RaceStateManager.INSTANCE.getCurrentPhase() == RacePhase.RACE
                && ("RACE".equals(session) || "SPRINT".equals(session)
                || RaceStateManager.isTimedSession(session));
    }

    private static void rememberPlayer(ServerPlayerEntity player) {
        if (player != null) {
            pilotNames.put(player.getUUID(), player.getName().getString().toUpperCase(Locale.ROOT));
        }
    }

    private static int riderNumber(ServerPlayerEntity player) {
        String name = player.getName().getString();
        for (Map.Entry<String, Integer> entry : GPManager.getAllCustomPilotNumbers().entrySet()) {
            if (entry.getKey().equalsIgnoreCase(name)) return entry.getValue();
        }
        return 0;
    }

    /** Award a detected or admin-confirmed jump start: two LLPs. */
    public static void applyJumpStart(ServerPlayerEntity player) {
        if (player == null || !isRaceSessionType()
                || RaceStateManager.INSTANCE.getCurrentPhase() != RacePhase.START_SEQUENCE) return;
        rememberPlayer(player);
        UUID id = player.getUUID();
        pendingLLP.merge(id, 2, Integer::sum);
        lapsSinceLLPReceived.put(id, 0);
        RaceDirectionAnnouncements.jumpStart(riderNumber(player), player.getName().getString());
        player.sendMessage(new StringTextComponent("§c§l[MotoGP] JUMP START - DOUBLE LONG LAP PENALTY (3 tours)"), id);
        RaceStateManager.INSTANCE.syncToAll();
    }

    public static void addWarning(ServerPlayerEntity player) {
        if (player == null || !raceSessionActive()) return;
        rememberPlayer(player);
        UUID id = player.getUUID();
        int w = warnings.merge(id, 1, Integer::sum);

        RaceDirectionAnnouncements.warning(riderNumber(player), player.getName().getString(), w);

        if (w >= 5) {
            warnings.put(id, 0);
            player.sendMessage(new StringTextComponent("§c§l[PÉNALITÉ] 5/5 Track Limits atteints ! ➔ 1 LONG LAP PENALTY (À faire sous 3 tours)"), id);
            addLLP(player);
        } else {
            player.sendMessage(new StringTextComponent("§e[Track Limits] Avertissement " + w + "/5"), id);
            RaceStateManager.INSTANCE.syncToAll();
        }
    }

    public static void addLLP(ServerPlayerEntity player) {
        if (player == null || !raceSessionActive()) return;
        rememberPlayer(player);
        UUID id = player.getUUID();
        pendingLLP.merge(id, 1, Integer::sum);
        lapsSinceLLPReceived.put(id, 0);
        RaceDirectionAnnouncements.longLapAssigned(riderNumber(player), player.getName().getString(), 1);
        RaceStateManager.INSTANCE.syncToAll();
    }

    public static void trackLimitDuringLLP(ServerPlayerEntity player) {
        if (player == null || !raceSessionActive()) return;
        UUID id = player.getUUID();
        int remaining = Math.max(0, 3 - lapsSinceLLPReceived.getOrDefault(id, 0));
        String message = "§c§lBLACK FLAG / RETURN TO PIT LANE §r§c— Track limits durant le LLP : essai annulé. "
                + remaining + " tour(s) restant(s) pour effectuer le LLP.";
        player.sendMessage(new StringTextComponent(message), id);
        RaceDirectionAnnouncements.llpTrackLimitAttempt(riderNumber(player), player.getName().getString(), remaining);
    }

    public static void addPitLaneIrregularityLLP(ServerPlayerEntity player) {
        if (player == null || !canReceiveDuringLiveSession()) return;
        rememberPlayer(player);
        UUID id = player.getUUID();
        long now = System.nanoTime();
        long last = lastPitLaneIrregularityNanos.getOrDefault(id, Long.MIN_VALUE);
        if (last != Long.MIN_VALUE && now - last < 10_000_000_000L) return;
        lastPitLaneIrregularityNanos.put(id, now);
        pendingLLP.merge(id, 1, Integer::sum);
        lapsSinceLLPReceived.put(id, 0);
        RaceDirectionAnnouncements.irregularPitLane(riderNumber(player), player.getName().getString());
        player.sendMessage(new StringTextComponent("§c[MotoGP] Pit lane irregular entry/exit — 1 Long Lap Penalty"), id);
        RaceStateManager.INSTANCE.syncToAll();
    }

    public static boolean addSpeedLimitLLP(ServerPlayerEntity player, int speedBps) {
        if (player == null || !canReceiveDuringLiveSession()) return false;
        rememberPlayer(player);
        UUID id = player.getUUID();
        pendingLLP.merge(id, 1, Integer::sum);
        lapsSinceLLPReceived.put(id, 0);
        if (raceSessionActive()) {
            RaceDirectionAnnouncements.speedLimit(riderNumber(player), player.getName().getString(), speedBps);
            player.sendMessage(new StringTextComponent("§c[MotoGP] Pit lane speed limit exceeded: "
                    + speedBps + " B/s (limit " + RaceSpeedometer.PIT_LIMIT_BPS + " B/s) — 1 Long Lap Penalty"), id);
            RaceStateManager.INSTANCE.syncToAll();
        }
        return true;
    }

    public static void validateLLP(ServerPlayerEntity player) {
        if (player == null || !raceSessionActive()) return;
        rememberPlayer(player);
        UUID id = player.getUUID();
        int currentPending = pendingLLP.getOrDefault(id, 0);

        if (currentPending > 0) {
            int remaining = currentPending - 1;
            if (remaining <= 0) {
                pendingLLP.remove(id);
                lapsSinceLLPReceived.remove(id);
            } else {
                pendingLLP.put(id, remaining);
                lapsSinceLLPReceived.put(id, 0);
            }
            player.sendMessage(new StringTextComponent("§a§l[LLP] Long Lap Penalty effectuée avec succès !"), id);
            RaceStateManager.INSTANCE.syncToAll();
        } else {
            addWarning(player);
            player.sendMessage(new StringTextComponent("§c[LLP] Passage non requis dans la boucle ! +1 Warning."), id);
        }
    }

    /**
     * Appelé par le gestionnaire de course dès qu'un pilote franchit la ligne d'arrivée d'un tour.
     */
    public static void onPlayerCompleteLap(ServerPlayerEntity player) {
        if (player == null || !raceSessionActive()) return;
        rememberPlayer(player);
        UUID id = player.getUUID();
        if (pendingLLP.getOrDefault(id, 0) > 0) {
            int laps = lapsSinceLLPReceived.merge(id, 1, Integer::sum);
            int lapsLeft = 3 - laps;

            if (lapsLeft > 0) {
                player.sendMessage(new StringTextComponent("§6[LLP] Rappel : Il vous reste " + lapsLeft + " tour(s) pour effectuer votre LLP !"), id);
            } else {
                int count = pendingLLP.remove(id);
                lapsSinceLLPReceived.remove(id);
                double addedTime = count * 3.0;
                postRaceTimePenalties.merge(id, addedTime, Double::sum);
                RaceDirectionAnnouncements.longLapNotServed(riderNumber(player), player.getName().getString(), count);

                player.sendMessage(new StringTextComponent("§4§l[PÉNALITÉ EXPIRÉE] Long Lap non effectué sous 3 tours ! Pénalité de +" + addedTime + "s ajoutée au temps de course."), id);
                RaceStateManager.INSTANCE.syncToAll();
            }
        }
    }

    public static Map<String, Integer> getAllPilotWarnings() {
        Map<String, Integer> map = new HashMap<>();
        for (Map.Entry<UUID, Integer> e : warnings.entrySet()) {
            if (e.getValue() != null && e.getValue() > 0) {
                String name = pilotNames.get(e.getKey());
                if (name != null && !name.isEmpty()) {
                    map.put(name, e.getValue());
                }
            }
        }
        return map;
    }

    public static Map<String, Integer> getAllPilotLlps() {
        Map<String, Integer> map = new HashMap<>();
        // Les LLP sont conservées en mémoire pendant les séances chronométrées,
        // mais ne sont affichées qu'en Sprint ou en Grand Prix.
        if (!isRaceSessionType()) return map;
        for (Map.Entry<UUID, Integer> e : pendingLLP.entrySet()) {
            if (e.getValue() != null && e.getValue() > 0) {
                String name = pilotNames.get(e.getKey());
                if (name != null && !name.isEmpty()) {
                    map.put(name, e.getValue());
                }
            }
        }
        return map;
    }

    public static int getPendingLLP(UUID id) {
        return pendingLLP.getOrDefault(id, 0);
    }

    public static int getWarnings(UUID id) {
        return warnings.getOrDefault(id, 0);
    }

    public static double getTimePenalty(UUID id) {
        return postRaceTimePenalties.getOrDefault(id, 0.0);
    }

    public static void clearPenalties(UUID pilotUuid) {
        pendingLLP.remove(pilotUuid);
        warnings.remove(pilotUuid);
        lapsSinceLLPReceived.remove(pilotUuid);
        postRaceTimePenalties.remove(pilotUuid);
        RaceStateManager.INSTANCE.syncToAll();
    }

    public static void resetWarningsOnly() {
        warnings.clear();
        RaceStateManager.INSTANCE.syncToAll();
    }

    public static void resetAll() {
        pendingLLP.clear();
        warnings.clear();
        lapsSinceLLPReceived.clear();
        lastPitLaneIrregularityNanos.clear();
        postRaceTimePenalties.clear();
    }
}
