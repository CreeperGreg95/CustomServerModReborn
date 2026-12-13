package com.creepergreg.mmcustomservermod.motogp.network;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.api.distmarker.Dist;
import java.util.Map;
import java.util.HashMap;
import java.util.function.Supplier;
public final class PacketPresentationState {
    public final int towerMode;
    public final boolean results;
    public final long broadcastEndedAt, broadcastEndElapsed;
    public final long remaining, resultsElapsed;
    public final Map<Integer,Integer> colours;
    public PacketPresentationState(int towerMode, long remaining, boolean results, long resultsElapsed, Map<Integer,Integer> colours, long broadcastEndedAt, long broadcastEndElapsed) {
        this.towerMode=towerMode; this.remaining=remaining; this.results=results; this.resultsElapsed=resultsElapsed; this.colours=new HashMap<>(colours);
        this.broadcastEndedAt = broadcastEndedAt;
        this.broadcastEndElapsed = broadcastEndElapsed;
    }
    public static void encode(PacketPresentationState msg, PacketBuffer buf) {
        buf.writeVarInt(msg.towerMode); buf.writeLong(msg.remaining); buf.writeBoolean(msg.results); buf.writeLong(msg.resultsElapsed);
        buf.writeLong(msg.broadcastEndedAt);
        buf.writeLong(msg.broadcastEndElapsed);
        buf.writeVarInt(msg.colours.size()); msg.colours.forEach((n,c) -> {buf.writeInt(n);buf.writeInt(c);});
    }
    public static PacketPresentationState decode(PacketBuffer buf) {
        int towerMode=buf.readVarInt(); if(towerMode<0 || towerMode>2) throw new IllegalArgumentException("Invalid tower mode"); long remaining=buf.readLong(); boolean results=buf.readBoolean(); long elapsed=buf.readLong();
        long broadcastEndedAt = buf.readLong();
        long broadcastEndElapsed = buf.readLong();
        int count=buf.readVarInt(); if(count<0 || count>1000) throw new IllegalArgumentException("Invalid colour count");
        Map<Integer,Integer> colours=new HashMap<>(); for(int i=0;i<count;i++) colours.put(buf.readInt(),buf.readInt());
        return new PacketPresentationState(towerMode,remaining,results,elapsed,colours, broadcastEndedAt, broadcastEndElapsed);
    }
    public static void handle(PacketPresentationState msg, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
            () -> () -> com.creepergreg.mmcustomservermod.motogp.client.network.PresentationClientHandler.apply(msg)));
        context.get().setPacketHandled(true);
    }
}
