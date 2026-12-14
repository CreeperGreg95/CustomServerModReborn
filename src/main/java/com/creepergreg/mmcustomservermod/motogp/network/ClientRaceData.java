package com.creepergreg.mmcustomservermod.motogp.network;

import com.creepergreg.mmcustomservermod.motogp.hud.common.HudAnimationController;
import com.creepergreg.mmcustomservermod.motogp.hud.tower.TimingTowerHud;
import com.creepergreg.mmcustomservermod.motogp.logic.RacePhase;
import com.creepergreg.mmcustomservermod.motogp.logic.RaceSessionRules;
import com.creepergreg.mmcustomservermod.motogp.logic.RaceStateManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ClientRaceData {
    public static int speedometerBps;
    public static String category = "MotoGP";
    public static String session  = "";
    public static String gpName   = "#SanMarinoGP";
    public static RacePhase phase = RacePhase.IDLE;
    public static int totalLaps = 20;
    public static int lapsRemaining = 20;
    public static int timeRemainingSec = 0;
    public static int sessionDurationSec = 3600;
    public static boolean isPaused = false;

    public static boolean hudVisible = false;
    public static long blackFlagUntil;
    public static final java.util.Set<String> pitPilots = new java.util.HashSet<>();
    public static boolean inPitLane, disqualified;
    public static int pitReturnSeconds;
    public static int hudAnimationId = 1;
    private static int lastAnimationId = -999;
    private static boolean isFirstSync = true;

    public static List<String> registeredPilotNames = new ArrayList<>();
    public static Map<String, String> pilotStatuses = new HashMap<>();
    public static Map<String, Integer> pilotNumbers = new HashMap<>();
    public static Map<String, Integer> pilotWarnings = new HashMap<>();
    public static Map<String, Integer> pilotLlps = new HashMap<>();
    public static String activeFlag = "OFF";
    public static int restartCountdownSec = 0;
    public static boolean startConfirmed = false;

    public static boolean isSessionActive() {
        String normalized = RaceSessionRules.normalize(session);
        return !normalized.isEmpty() && phase != RacePhase.IDLE && phase != RacePhase.FINISH
                && (RaceStateManager.isRaceSession(normalized) || RaceStateManager.isTimedSession(normalized));
    }

    public static String latestSectorDelta = "";
    public static int latestSectorDeltaColor = 0xFF777777;

    public static long currentLapStartTime = 0L;
    public static String currentLapTimeFormatted = "";
    public static int[] sectorColors = { 0xFF555555, 0xFF555555, 0xFF555555, 0xFF555555 };

    public static void update(PacketSyncRaceState packet) {
        boolean wasVisible = hudVisible;
        category            = packet.category;
        session             = packet.session;
        gpName              = packet.gpName;
        phase               = packet.phase;
        totalLaps           = packet.totalLaps;
        lapsRemaining       = packet.lapsRemaining;
        timeRemainingSec    = packet.timeRemainingSec;
        sessionDurationSec  = packet.sessionDurationSec > 0 ? packet.sessionDurationSec : 3600;
        isPaused            = packet.isPaused;
        hudVisible          = packet.hudVisible;
        hudAnimationId      = packet.hudAnimationId;
        activeFlag          = (packet.activeFlag != null) ? packet.activeFlag : "OFF";
        restartCountdownSec = packet.restartCountdownSec;
        startConfirmed      = packet.startConfirmed;

        registeredPilotNames.clear();
        pilotStatuses.clear();
        pitPilots.clear();
        if (packet.pilotNames != null) {
            for (String raw : packet.pilotNames) {
                if (raw.contains("|")) {
                    String[] split = raw.split("\\|", 2);
                    String name = split[0];
                    String badge = split.length > 1 ? split[1] : "";
                    if (badge.startsWith("PIT:")) {
                        pitPilots.add(name.replaceAll("^[0-9]+\\s+", "").trim());
                        badge = badge.substring(4);
                    }
                    registeredPilotNames.add(name);
                    pilotStatuses.put(name.replaceAll("^[0-9]+\\s+", "").trim(), badge);
                } else {
                    registeredPilotNames.add(raw);
                }
            }
        }

        pilotNumbers.clear();
        if (packet.customNumbers != null) {
            pilotNumbers.putAll(packet.customNumbers);
        }

        pilotWarnings.clear();
        if (packet.pilotWarnings != null) {
            for (Map.Entry<String, Integer> e : packet.pilotWarnings.entrySet()) {
                pilotWarnings.put(e.getKey().toUpperCase(Locale.ROOT), e.getValue());
            }
        }

        pilotLlps.clear();
        if (packet.pilotLlps != null) {
            for (Map.Entry<String, Integer> e : packet.pilotLlps.entrySet()) {
                pilotLlps.put(e.getKey().toUpperCase(Locale.ROOT), e.getValue());
            }
        }

        if (session == null || session.isEmpty() || session.equalsIgnoreCase("none")) {
            TimingTowerHud.hideTower();
        }

        // Filtre au premier join / chargement du monde
        if (isFirstSync) {
            isFirstSync = false;
            lastAnimationId = packet.hudAnimationId;
            if (hudVisible) {
                HudAnimationController.show();
            } else {
                HudAnimationController.hide();
            }
            return;
        }

        if (packet.hudAnimationId != lastAnimationId || wasVisible != hudVisible) {
            lastAnimationId = packet.hudAnimationId;
            if (hudVisible) {
                HudAnimationController.show();
                com.creepergreg.mmcustomservermod.motogp.client.MotoGPAudioManager.playOpeningSequence();
            } else {
                HudAnimationController.hide();
                com.creepergreg.mmcustomservermod.motogp.client.MotoGPAudioManager.stopAll(0.08f);
            }
        }
    }

    public static int getPilotWarnings(String rawName) {
        String key = cleanPilotKey(rawName);
        return key.isEmpty() ? 0 : pilotWarnings.getOrDefault(key, 0);
    }

    public static int getPilotLlps(String rawName) {
        String key = cleanPilotKey(rawName);
        return key.isEmpty() ? 0 : pilotLlps.getOrDefault(key, 0);
    }

    private static String cleanPilotKey(String rawName) {
        if (rawName == null) return "";
        String clean = rawName.replaceAll("^[0-9]+\\s+", "").trim();
        if (clean.contains("|")) clean = clean.split("\\|", 2)[0].trim();
        return clean.toUpperCase(Locale.ROOT);
    }

    public static void resetSyncState() {
        isFirstSync = true;
        lastAnimationId = -999;
    }

    public static void updatePilotStatus(String pilotName, String status) {
        pilotStatuses.put(pilotName, status);
    }

    public static void resetPilotStatuses() {
        pilotStatuses.clear();
        pitPilots.clear();
    }
}
