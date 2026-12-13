package com.creepergreg.mmcustomservermod.motogp.logic;

import com.creepergreg.mmcustomservermod.motogp.data.GPData;
import com.creepergreg.mmcustomservermod.motogp.network.PacketSectorUpdate;
import com.creepergreg.mmcustomservermod.network.ModNetwork;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.network.PacketDistributor;

import java.util.*;

public class SectorManager {
    private static final int TOTAL_SECTORS = 4;
    private static final Map<UUID, Map<Integer, Long>> sectorEntryTimes = new HashMap<>();
    private static final Map<UUID, Set<Integer>> completedSectorsThisLap = new HashMap<>();
    private static final Map<UUID, Long> lapStartTime = new HashMap<>();
    // 1..4 : secteur attendu. 5 : tour clôturé sous damier.
    private static final Map<UUID, Integer> expectedSector = new HashMap<>();
    private static final Map<UUID, Boolean> awaitingExit = new HashMap<>();

    private static final Map<UUID, Map<Integer, Long>> sectorBests = new HashMap<>();
    private static final Map<Integer, Long> sessionSectorBests = new HashMap<>();

    private static final Map<UUID, Long> totalBestTime = new HashMap<>();
    private static long overallSessionBest = Long.MAX_VALUE;

    private static final Map<UUID, String> pilotBadges = new HashMap<>();
    private static final Map<UUID, int[]> playerCurrentSectorColors = new HashMap<>();

    public static boolean onPlayerPassGate(ServerPlayerEntity player, int sectorId, boolean isExit) {
        UUID uuid = player.getUUID();
        long now = System.currentTimeMillis();

        String currentSession = GPManager.getCurrentSession();
        if (currentSession == null || currentSession.isEmpty() || currentSession.equalsIgnoreCase("none")) {
            return false;
        }

        if (CircuitFlagManager.isRedFlagActive()) {
            // Ne notifier qu'une fois : le balayage peut détecter le joueur à chaque tick.
            if (lapStartTime.containsKey(uuid)) {
                resetPlayerLap(uuid);
                ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                        new PacketSectorUpdate(-1, 0, 0, "LAP CANCELLED"));
            }
            return false;
        }

        RacePhase currentPhase = RaceStateManager.INSTANCE.getCurrentPhase();
        if (currentPhase != RacePhase.RACE && currentPhase != RacePhase.FINISH) {
            resetPlayerLap(uuid);
            return false;
        }
        if (sectorId < 1 || sectorId > TOTAL_SECTORS) return false;

        // Un FINISH déjà consommé ne peut pas lancer de nouveau tour.
        if (expectedSector.getOrDefault(uuid, 0) == TOTAL_SECTORS + 1) return false;

        if (!com.creepergreg.mmcustomservermod.motogp.logic.RaceSafetyManager.eligible(player.getUUID())) return false;
        GPManager.registerPilot(player);

        if (!isExit) {
            if (!lapStartTime.containsKey(uuid)) {
                // Lancement initial exclusivement à l'entrée S1.
                if (sectorId != 1 || currentPhase == RacePhase.FINISH) return false;
                armLap(player, now, true);
                return false;
            }
            if (expectedSector.getOrDefault(uuid, 1) != sectorId
                    || awaitingExit.getOrDefault(uuid, false)) return false;

            // Entrée du secteur attendu : la première détection fait foi.
            sectorEntryTimes.computeIfAbsent(uuid, k -> new HashMap<>()).putIfAbsent(sectorId, now);
            awaitingExit.put(uuid, true);
            return false;
        }

        // Sortie : aucune tolérance temporelle artificielle (une moto peut franchir en <150 ms).
        if (!lapStartTime.containsKey(uuid)
                || expectedSector.getOrDefault(uuid, 1) != sectorId
                || !awaitingExit.getOrDefault(uuid, false)) return false;

        Map<Integer, Long> entries = sectorEntryTimes.get(uuid);
        if (entries == null || !entries.containsKey(sectorId)) return false;

        long duration = Math.max(0L, now - entries.get(sectorId));
        entries.remove(sectorId);
        awaitingExit.put(uuid, false);
        expectedSector.put(uuid, sectorId + 1);
        completedSectorsThisLap.computeIfAbsent(uuid, k -> new HashSet<>()).add(sectorId);

        Long prevSessionBest = sessionSectorBests.get(sectorId);
        Map<Integer, Long> pBests = sectorBests.computeIfAbsent(uuid, k -> new HashMap<>());
        Long prevPersonalBest = pBests.get(sectorId);

        boolean isSessionBest = prevSessionBest == null || duration < prevSessionBest;
        boolean isPersonalBest = prevPersonalBest == null || duration < prevPersonalBest;

        int color;
        String deltaStr;

        if (isSessionBest) {
            sessionSectorBests.put(sectorId, duration);
            pBests.put(sectorId, duration);
            color = 0xFFE2001A;
            if (prevSessionBest == null) {
                deltaStr = "";
            } else {
                long diff = duration - prevSessionBest;
                deltaStr = formatDelta(diff);
            }
        } else if (isPersonalBest) {
            pBests.put(sectorId, duration);
            color = 0xFFFF6600;
            if (prevPersonalBest != null) {
                deltaStr = formatDelta(duration - prevPersonalBest);
            } else {
                deltaStr = formatDelta(duration - prevSessionBest);
            }
        } else {
            long diff = duration - prevPersonalBest;
            color = 0xFF777777;
            deltaStr = formatDelta(diff);
        }

        int[] colors = playerCurrentSectorColors.computeIfAbsent(uuid, k -> new int[]{ 0xFF555555, 0xFF555555, 0xFF555555, 0xFF555555 });
        if (sectorId >= 1 && sectorId <= 4) {
            colors[sectorId - 1] = color;
        }

        long start = lapStartTime.getOrDefault(uuid, now);
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new PacketSectorUpdate(sectorId - 1, color, start, deltaStr));

        String chatSuffix = deltaStr.isEmpty() ? "" : " " + deltaStr;
        player.sendMessage(new StringTextComponent("§e[Secteur " + sectorId + "/4] §f" + formatTime(duration) + chatSuffix), uuid);

        RaceStateManager.INSTANCE.onPlayerSectorCompleted(player, sectorId, now);

        if (sectorId == TOTAL_SECTORS) {
            finishLap(player, now);
        }
        return true;
    }

    private static String formatDelta(long diffMs) {
        if (diffMs == 0L) {
            return "+0.000";
        }
        String sign = diffMs < 0L ? "-" : "+";
        return sign + String.format(Locale.US, "%.3f", Math.abs(diffMs) / 1000.0);
    }

    private static void finishLap(ServerPlayerEntity player, long now) {
        UUID uuid = player.getUUID();
        long totalTime = now - lapStartTime.getOrDefault(uuid, now);

        // Abaissé à 400ms pour ne plus jamais rejeter un tour de test rapide
        if (totalTime < 400) {
            resetPlayerLap(uuid);
            return;
        }

        String formattedLap = formatTime(totalTime);
        long previousPB = totalBestTime.getOrDefault(uuid, Long.MAX_VALUE);

        boolean isPersonalBest = totalTime < previousPB;
        boolean isOverallBest = totalTime < overallSessionBest;

        if (isPersonalBest) {
            totalBestTime.put(uuid, totalTime);
            if (isOverallBest) {
                overallSessionBest = totalTime;
                pilotBadges.put(uuid, formattedLap + "_BEST");
            } else {
                pilotBadges.put(uuid, formattedLap + "_PB");
            }
        } else {
            if (previousPB != Long.MAX_VALUE) {
                String existingPBFormatted = formatTime(previousPB);
                if (previousPB <= overallSessionBest) {
                    pilotBadges.put(uuid, existingPBFormatted + "_BEST");
                } else {
                    pilotBadges.put(uuid, existingPBFormatted + "_PB");
                }
            }
        }

        String deltaChat = "";
        if (previousPB != Long.MAX_VALUE) {
            long diff = totalTime - previousPB;
            if (diff == 0L) {
                deltaChat = " §e+0.000";
            } else {
                deltaChat = (diff < 0L ? " §a-" : " §c+") + String.format(Locale.US, "%.3f", Math.abs(diff) / 1000.0);
            }
        }

        player.sendMessage(new StringTextComponent("§6[TOUR COMPLET] §fTemps : §e" + formattedLap + deltaChat), uuid);

        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new PacketSectorUpdate(3, playerCurrentSectorColors.getOrDefault(uuid, new int[4])[3], 0, formattedLap));

        RaceStateManager.INSTANCE.onLapCrossed(player);

        // Si sous damier : arrêt net du chrono, aucun nouveau tour relancé
        if (RaceStateManager.INSTANCE.getCurrentPhase() == RacePhase.FINISH) {
            resetPlayerLap(uuid);
            expectedSector.put(uuid, TOTAL_SECTORS + 1);
            player.sendMessage(new StringTextComponent("§a[MotoGP] Drapeau à damier validé ! Rentrée aux stands (In-Lap)..."), uuid);
            return;
        }

        // Le passage de ligne démarre S1 sans exiger un deuxième portique au même endroit.
        armLap(player, now, false);

        if (player.getLevel() instanceof ServerWorld) {
            GPData.markDirty((ServerWorld) player.getLevel());
        }
    }

    private static void armLap(ServerPlayerEntity player, long now, boolean announce) {
        UUID uuid = player.getUUID();
        resetPlayerLap(uuid);
        lapStartTime.put(uuid, now);
        expectedSector.put(uuid, 1);
        awaitingExit.put(uuid, true);
        sectorEntryTimes.computeIfAbsent(uuid, k -> new HashMap<>()).put(1, now);
        playerCurrentSectorColors.put(uuid,
                new int[]{0xFF555555, 0xFF555555, 0xFF555555, 0xFF555555});
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new PacketSectorUpdate(-1, 0, now, ""));
        if (announce) {
            player.sendMessage(new StringTextComponent("§b[MotoGP] Tour lancé ! Chronométrage en cours..."), uuid);
        }
    }

    public static void cancelAllActiveLapsOnRedFlag(MinecraftServer server) {
        if (lapStartTime.isEmpty()) return;
        Set<UUID> active = new HashSet<>(lapStartTime.keySet());
        for (UUID uuid : active) {
            resetPlayerLap(uuid);
            if (server != null && server.getPlayerList() != null) {
                ServerPlayerEntity p = server.getPlayerList().getPlayer(uuid);
                if (p != null) {
                    ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p),
                            new PacketSectorUpdate(-1, 0, 0, "LAP CANCELLED"));
                }
            }
        }
    }

    public static void resetPlayerLap(UUID uuid) {
        completedSectorsThisLap.remove(uuid);
        sectorEntryTimes.remove(uuid);
        lapStartTime.remove(uuid);
        expectedSector.remove(uuid);
        awaitingExit.remove(uuid);
    }

    public static String getPilotBadge(UUID uuid) { return pilotBadges.getOrDefault(uuid, ""); }
    public static long getPersonalBestTime(UUID uuid) { return totalBestTime.getOrDefault(uuid, Long.MAX_VALUE); }
    public static Map<UUID, Long> getTotalBestTimeMap() { return totalBestTime; }
    public static void restoreTotalBestTimes(Map<UUID, Long> map) {
        totalBestTime.clear();
        if (map != null) totalBestTime.putAll(map);
    }
    public static long getOverallSessionBest() { return overallSessionBest; }
    public static void setOverallSessionBest(long best) {
        overallSessionBest = best <= 1000 ? Long.MAX_VALUE : best;
    }

    public static void registerSimulatedLap(UUID uuid, long timeMs) {
        totalBestTime.put(uuid, timeMs);
        if (timeMs < overallSessionBest) {
            overallSessionBest = timeMs;
            pilotBadges.put(uuid, formatTime(timeMs) + "_BEST");
        } else {
            pilotBadges.put(uuid, formatTime(timeMs) + "_PB");
        }
    }

    public static void removePilotTiming(UUID uuid) {
        totalBestTime.remove(uuid);
        pilotBadges.remove(uuid);
        sectorBests.remove(uuid);
    }

    public static void resetAllTimings() {
        overallSessionBest = Long.MAX_VALUE;
        totalBestTime.clear();
        sectorBests.clear();
        sessionSectorBests.clear();
        pilotBadges.clear();
        playerCurrentSectorColors.clear();
        sectorEntryTimes.clear();
        completedSectorsThisLap.clear();
        lapStartTime.clear();
        expectedSector.clear();
        awaitingExit.clear();
    }

    public static String formatTime(long ms) {
        return String.format(Locale.US, "%d:%02d.%03d", (ms / 60000), (ms / 1000) % 60, ms % 1000);
    }
}