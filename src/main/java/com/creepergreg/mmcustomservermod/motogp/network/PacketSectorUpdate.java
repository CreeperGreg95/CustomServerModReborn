package com.creepergreg.mmcustomservermod.motogp.network;

import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class PacketSectorUpdate {

    public final int sectorIndex;
    public final int color;
    public final long lapStartTime;
    public final String formattedLap;

    public PacketSectorUpdate(int sectorIndex, int color, long lapStartTime, String formattedLap) {
        this.sectorIndex = sectorIndex;
        this.color = color;
        this.lapStartTime = lapStartTime;
        this.formattedLap = formattedLap != null ? formattedLap : "";
    }

    public static void encode(PacketSectorUpdate msg, PacketBuffer buffer) {
        buffer.writeInt(msg.sectorIndex);
        buffer.writeInt(msg.color);
        buffer.writeLong(msg.lapStartTime);
        buffer.writeUtf(msg.formattedLap);
    }

    public static PacketSectorUpdate decode(PacketBuffer buffer) {
        return new PacketSectorUpdate(
                buffer.readInt(),
                buffer.readInt(),
                buffer.readLong(),
                buffer.readUtf(32767)
        );
    }

    public static void handle(PacketSectorUpdate msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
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
                    ClientRaceData.currentLapTimeFormatted = msg.formattedLap;
                    ClientRaceData.latestSectorDelta = "";
                } else {
                    ClientRaceData.latestSectorDelta = msg.formattedLap;
                    ClientRaceData.latestSectorDeltaColor = msg.color;
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}