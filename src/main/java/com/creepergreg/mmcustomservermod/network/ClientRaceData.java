package com.creepergreg.mmcustomservermod.network;

import com.creepergreg.mmcustomservermod.logic.RacePhase;

public class ClientRaceData {
    public static String category = "MotoGP";
    public static String gpName = "#SanMarinoGP";
    public static RacePhase phase = RacePhase.IDLE;
    public static int totalLaps = 20;
    public static int lapsRemaining = 20;
    public static int timeRemainingSec = 0;
    public static boolean isPaused = false;

    public static void update(PacketSyncRaceState packet) {
        category = packet.category;
        gpName = packet.gpName;
        phase = packet.phase;
        totalLaps = packet.totalLaps;
        lapsRemaining = packet.lapsRemaining;
        timeRemainingSec = packet.timeRemainingSec;
        isPaused = packet.isPaused;
    }
}