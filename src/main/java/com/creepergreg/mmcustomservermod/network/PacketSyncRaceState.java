package com.creepergreg.mmcustomservermod.network;

import com.creepergreg.mmcustomservermod.logic.RacePhase;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class PacketSyncRaceState {

    public String category;
    public String gpName;
    public RacePhase phase;
    public int totalLaps;
    public int lapsRemaining;
    public int timeRemainingSec;
    public boolean isPaused;

    public PacketSyncRaceState() {}

    public PacketSyncRaceState(String category, String gpName, RacePhase phase, int totalLaps, int lapsRemaining, int timeRemainingSec, boolean isPaused) {
        this.category = category;
        this.gpName = gpName;
        this.phase = phase;
        this.totalLaps = totalLaps;
        this.lapsRemaining = lapsRemaining;
        this.timeRemainingSec = timeRemainingSec;
        this.isPaused = isPaused;
    }

    public static void encode(PacketSyncRaceState msg, PacketBuffer buf) {
        buf.writeUtf(msg.category);
        buf.writeUtf(msg.gpName);
        buf.writeEnum(msg.phase);
        buf.writeInt(msg.totalLaps);
        buf.writeInt(msg.lapsRemaining);
        buf.writeInt(msg.timeRemainingSec);
        buf.writeBoolean(msg.isPaused);
    }

    public static PacketSyncRaceState decode(PacketBuffer buf) {
        return new PacketSyncRaceState(
                buf.readUtf(32767),
                buf.readUtf(32767),
                buf.readEnum(RacePhase.class),
                buf.readInt(),
                buf.readInt(),
                buf.readInt(),
                buf.readBoolean()
        );
    }

    public static void handle(PacketSyncRaceState msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            // Stocke l'état reçu côté client (utilisé par le HUD à l'étape 3)
            ClientRaceData.update(msg);
        });
        ctx.get().setPacketHandled(true);
    }
}