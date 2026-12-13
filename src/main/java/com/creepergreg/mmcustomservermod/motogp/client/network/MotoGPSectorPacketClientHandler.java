package com.creepergreg.mmcustomservermod.motogp.client.network;

import com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData;
import com.creepergreg.mmcustomservermod.motogp.network.PacketSectorUpdate;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class MotoGPSectorPacketClientHandler {
    private MotoGPSectorPacketClientHandler() { }

    public static void apply(PacketSectorUpdate msg) {
            if (msg.sectorIndex == -1) {
                ClientRaceData.currentLapStartTime = msg.lapStartTime;
                ClientRaceData.currentLapTimeFormatted = msg.formattedLap;
                ClientRaceData.latestSectorDelta = "";
                ClientRaceData.sectorColors = new int[]{ 0xFF555555, 0xFF555555, 0xFF555555, 0xFF555555 };
            } else if (msg.sectorIndex >= 0 && msg.sectorIndex < 4) {
                if (ClientRaceData.sectorColors != null && ClientRaceData.sectorColors.length == 4) {
                    ClientRaceData.sectorColors[msg.sectorIndex] = msg.color;
                }
                if (msg.sectorIndex == 3 && msg.lapStartTime == 0) {
                    ClientRaceData.currentLapStartTime = 0;
                    ClientRaceData.currentLapTimeFormatted = msg.formattedLap;
                    ClientRaceData.latestSectorDelta = "";
                } else {
                    ClientRaceData.latestSectorDelta = msg.formattedLap;
                    ClientRaceData.latestSectorDeltaColor = msg.color;
                }
            }
    }
}
