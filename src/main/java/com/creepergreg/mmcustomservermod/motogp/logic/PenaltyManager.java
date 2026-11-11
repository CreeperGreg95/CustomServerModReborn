package com.creepergreg.mmcustomservermod.motogp.logic;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.text.StringTextComponent;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PenaltyManager {
    private static final Map<UUID, Integer> warnings = new HashMap<>();
    private static final Map<UUID, Integer> pendingLLP = new HashMap<>();
    private static final Map<UUID, Integer> lapsSinceLLPReceived = new HashMap<>();
    private static final Map<UUID, Double> postRaceTimePenalties = new HashMap<>(); // Pénalité en secondes (+3s par LLP non fait)

    private static int riderNumber(ServerPlayerEntity player) {
        String name = player.getName().getString();
        for (Map.Entry<String, Integer> entry : GPManager.getAllCustomPilotNumbers().entrySet()) {
            if (entry.getKey().equalsIgnoreCase(name)) return entry.getValue();
        }
        // Define the number with /gp number <player> <num> for accurate broadcasts.
        return 0;
    }

    /** Award a detected or admin-confirmed jump start: two LLPs. */
    public static void applyJumpStart(ServerPlayerEntity player) {
        if (player == null || !GPManager.isHudVisible()) return;
        UUID id = player.getUUID();
        pendingLLP.merge(id, 2, Integer::sum);
        lapsSinceLLPReceived.put(id, 0);
        RaceDirectionAnnouncements.jumpStart(riderNumber(player), player.getName().getString());
        player.sendMessage(new StringTextComponent("§c§l[MotoGP] JUMP START - DOUBLE LONG LAP PENALTY (3 tours)"), id);
    }

    public static void addWarning(ServerPlayerEntity player) {
        if (player == null || !GPManager.isHudVisible()) return;
        UUID id = player.getUUID();
        int w = warnings.merge(id, 1, Integer::sum);

        RaceDirectionAnnouncements.warning(riderNumber(player), player.getName().getString(), w);

        if (w >= 5) {
            warnings.put(id, 0);
            addLLP(player);
            player.sendMessage(new StringTextComponent("§c§l[PÉNALITÉ] 5/5 Track Limits atteints ! ➔ 1 LONG LAP PENALTY (À faire sous 3 tours)"), id);
            // The 5/5 warning and LLP are broadcast in sequence.
        } else {
            player.sendMessage(new StringTextComponent("§e[Track Limits] Avertissement " + w + "/5"), id);
            // Warning broadcast already queued.
        }
    }

    public static void addLLP(ServerPlayerEntity player) {
        if (player == null || !GPManager.isHudVisible()) return;
        UUID id = player.getUUID();
        pendingLLP.merge(id, 1, Integer::sum);
        lapsSinceLLPReceived.put(id, 0);
        RaceDirectionAnnouncements.longLapAssigned(riderNumber(player), player.getName().getString(), 1);
    }

    public static void validateLLP(ServerPlayerEntity player) {
        if (player == null || !GPManager.isHudVisible()) return;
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
        } else {
            // Entrée non autorisée dans le couloir de pénalité
            addWarning(player);
            player.sendMessage(new StringTextComponent("§c[LLP] Passage non requis dans la boucle ! +1 Warning."), id);
        }
    }

    /**
     * Appelé par le gestionnaire de course dès qu'un pilote franchit la ligne d'arrivée d'un tour.
     */
    public static void onPlayerCompleteLap(ServerPlayerEntity player) {
        if (player == null || !GPManager.isHudVisible()) return;
        UUID id = player.getUUID();
        if (pendingLLP.getOrDefault(id, 0) > 0) {
            int laps = lapsSinceLLPReceived.merge(id, 1, Integer::sum);
            int lapsLeft = 3 - laps;

            if (lapsLeft > 0) {
                player.sendMessage(new StringTextComponent("§6[LLP] Rappel : Il vous reste " + lapsLeft + " tour(s) pour effectuer votre LLP !"), id);
            } else {
                // Règle officielle : non respecté au bout de 3 tours ➔ Conversion en +3.000s au temps final
                int count = pendingLLP.remove(id);
                lapsSinceLLPReceived.remove(id);
                double addedTime = count * 3.0;
                postRaceTimePenalties.merge(id, addedTime, Double::sum);
                RaceDirectionAnnouncements.longLapNotServed(riderNumber(player), player.getName().getString(), count);

                player.sendMessage(new StringTextComponent("§4§l[PÉNALITÉ EXPIRÉE] Long Lap non effectué sous 3 tours ! Pénalité de +" + addedTime + "s ajoutée au temps de course."), id);
            }
        }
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
    }

    public static void resetAll() {
        pendingLLP.clear();
        warnings.clear();
        lapsSinceLLPReceived.clear();
        postRaceTimePenalties.clear();
    }
}