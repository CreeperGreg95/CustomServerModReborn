package com.creepergreg.mmcustomservermod.motogp.logic;

import com.creepergreg.mmcustomservermod.motogp.data.GPData;
import com.creepergreg.mmcustomservermod.motogp.network.PacketSectorUpdate;
import com.creepergreg.mmcustomservermod.network.ModNetwork;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.network.PacketDistributor;

import java.util.*;

public class SectorManager {
    private static final int TOTAL_SECTORS = 4;
    private static final Map<UUID, Map<Integer, Long>> sectorEntryTimes = new HashMap<>();
    private static final Map<UUID, Set<Integer>> completedSectorsThisLap = new HashMap<>();
    private static final Map<UUID, Long> lapStartTime = new HashMap<>();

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

        // Blocage silencieux sous Red Flag
        if (CircuitFlagManager.isRedFlagActive()) {
            resetPlayerLap(uuid);
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new PacketSectorUpdate(-1, 0, 0, "LAP CANCELLED"));
            return false;
        }

        RacePhase currentPhase = RaceStateManager.INSTANCE.getCurrentPhase();
        if (currentPhase != RacePhase.RACE) {
            resetPlayerLap(uuid);
            return false;
        }

        GPManager.registerPilot(player);

        if (!isExit) {
            Map<Integer, Long> entries = sectorEntryTimes.computeIfAbsent(uuid, k -> new HashMap<>());
            if (!entries.containsKey(sectorId)) {
                entries.put(sectorId, now);

                if (sectorId == 1 && !lapStartTime.containsKey(uuid)) {
                    lapStartTime.put(uuid, now);
                    completedSectorsThisLap.computeIfAbsent(uuid, k -> new HashSet<>()).clear();

                    int[] colors = new int[]{ 0xFF555555, 0xFF555555, 0xFF555555, 0xFF555555 };
                    playerCurrentSectorColors.put(uuid, colors);

                    ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                            new PacketSectorUpdate(-1, 0, now, ""));

                    player.sendMessage(new StringTextComponent("§b[MotoGP] Tour lancé ! Chronométrage en cours..."), uuid);
                }
            }
            return false;
        }

        Map<Integer, Long> entries = sectorEntryTimes.get(uuid);
        if (entries == null || !entries.containsKey(sectorId)) return false;

        Set<Integer> completed = completedSectorsThisLap.computeIfAbsent(uuid, k -> new HashSet<>());
        if (sectorId > 1 && !completed.contains(sectorId - 1)) return false;
        if (completed.contains(sectorId)) return false;

        long duration = now - entries.get(sectorId);
        if (duration < 300) return false;

        completed.add(sectorId);
        entries.remove(sectorId);

        boolean isSessionBest = !sessionSectorBests.containsKey(sectorId) || duration < sessionSectorBests.get(sectorId);
        Map<Integer, Long> pBests = sectorBests.computeIfAbsent(uuid, k -> new HashMap<>());
        boolean isPersonalBest = !pBests.containsKey(sectorId) || duration < pBests.get(sectorId);

        int color;
        String deltaStr;

        if (isSessionBest) {
            sessionSectorBests.put(sectorId, duration);
            pBests.put(sectorId, duration);
            color = 0xFFE2001A; // Rouge
            deltaStr = "-0.000";
        } else if (isPersonalBest) {
            long diff = pBests.containsKey(sectorId) ? (duration - pBests.get(sectorId)) : 0;
            pBests.put(sectorId, duration);
            color = 0xFFFF6600; // Orange
            deltaStr = "-" + String.format("%.3f", Math.abs(diff) / 1000.0);
        } else {
            long diff = duration - pBests.get(sectorId);
            color = 0xFF777777; // Gris
            deltaStr = "+" + String.format("%.3f", diff / 1000.0);
        }

        int[] colors = playerCurrentSectorColors.computeIfAbsent(uuid, k -> new int[]{ 0xFF555555, 0xFF555555, 0xFF555555, 0xFF555555 });
        if (sectorId >= 1 && sectorId <= 4) {
            colors[sectorId - 1] = color;
        }

        long start = lapStartTime.getOrDefault(uuid, now);
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new PacketSectorUpdate(sectorId - 1, color, start, deltaStr));

        player.sendMessage(new StringTextComponent("§e[Secteur " + sectorId + "/4] §f" + formatTime(duration) + " " + deltaStr), uuid);

        if (sectorId == TOTAL_SECTORS && completed.size() == TOTAL_SECTORS) {
            finishLap(player, now);
        }
        return true;
    }

    private static void finishLap(ServerPlayerEntity player, long now) {
        UUID uuid = player.getUUID();
        long totalTime = now - lapStartTime.getOrDefault(uuid, now);

        if (totalTime < 2000) {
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
            deltaChat = (diff <= 0 ? " §a-" : " §c+") + String.format("%.3f", Math.abs(diff) / 1000.0);
        }

        player.sendMessage(new StringTextComponent("§6[TOUR COMPLET] §fTemps : §e" + formattedLap + deltaChat), uuid);

        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new PacketSectorUpdate(3, playerCurrentSectorColors.getOrDefault(uuid, new int[4])[3], 0, formattedLap));

        RaceStateManager.INSTANCE.onLapCrossed(player);

        resetPlayerLap(uuid);
        lapStartTime.put(uuid, now);
        Map<Integer, Long> entries = sectorEntryTimes.computeIfAbsent(uuid, k -> new HashMap<>());
        entries.put(1, now);

        int[] colors = new int[]{ 0xFF555555, 0xFF555555, 0xFF555555, 0xFF555555 };
        playerCurrentSectorColors.put(uuid, colors);

        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new PacketSectorUpdate(-1, 0, now, ""));

        // Sauvegarde sur le disque lors d'un nouveau temps
        if (player.getLevel() instanceof ServerWorld) {
            GPData.markDirty((ServerWorld) player.getLevel());
        }

        GPManager.syncToAllClients();
    }

    public static void resetPlayerLap(UUID uuid) {
        completedSectorsThisLap.remove(uuid);
        sectorEntryTimes.remove(uuid);
        lapStartTime.remove(uuid);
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
    }

    public static String formatTime(long ms) {
        return String.format("%d:%02d.%03d", (ms / 60000), (ms / 1000) % 60, ms % 1000);
    }
}