package com.creepergreg.mmcustomservermod.broadcast.network;


import net.minecraft.network.PacketBuffer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class PacketSyncCircuitCameras {

    public static class CameraSyncEntry {
        public final String cameraId;
        public final double x, y, z;
        public final boolean isLiveRegie;
        public final int targetEntityId;
        public final int interestScore;
        public final float defaultYaw;
        public final float defaultPitch;

        public CameraSyncEntry(String cameraId, double x, double y, double z, boolean isLiveRegie,
                               int targetEntityId, int interestScore, float defaultYaw, float defaultPitch) {
            this.cameraId = cameraId;
            this.x = x;
            this.y = y;
            this.z = z;
            this.isLiveRegie = isLiveRegie;
            this.targetEntityId = targetEntityId;
            this.interestScore = interestScore;
            this.defaultYaw = defaultYaw;
            this.defaultPitch = defaultPitch;
        }
    }

    public final String circuitId;
    public final List<CameraSyncEntry> entries;

    public PacketSyncCircuitCameras(String circuitId, List<CameraSyncEntry> entries) {
        this.circuitId = circuitId;
        this.entries = entries;
    }

    public static void encode(PacketSyncCircuitCameras msg, PacketBuffer buf) {
        buf.writeUtf(msg.circuitId, 64);
        buf.writeInt(msg.entries.size());
        for (CameraSyncEntry e : msg.entries) {
            buf.writeUtf(e.cameraId, 32);
            buf.writeDouble(e.x);
            buf.writeDouble(e.y);
            buf.writeDouble(e.z);
            buf.writeBoolean(e.isLiveRegie);
            buf.writeInt(e.targetEntityId);
            buf.writeInt(e.interestScore);
            buf.writeFloat(e.defaultYaw);
            buf.writeFloat(e.defaultPitch);
        }
    }

    public static PacketSyncCircuitCameras decode(PacketBuffer buf) {
        String circuitId = buf.readUtf(64);
        int count = buf.readInt();
        if (count < 0 || count > 4096) throw new IllegalArgumentException("Invalid camera count");
        List<CameraSyncEntry> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(new CameraSyncEntry(
                    buf.readUtf(32),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readBoolean(),
                    buf.readInt(),
                    buf.readInt(),
                    buf.readFloat(),
                    buf.readFloat()
            ));
        }
        return new PacketSyncCircuitCameras(circuitId, list);
    }

    public static void handle(PacketSyncCircuitCameras msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.creepergreg.mmcustomservermod.broadcast.client.CameraSyncClientHandler.apply(msg))
        );
        ctx.get().setPacketHandled(true);
    }

}
