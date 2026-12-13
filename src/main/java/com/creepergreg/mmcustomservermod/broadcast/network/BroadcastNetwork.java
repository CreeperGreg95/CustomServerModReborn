package com.creepergreg.mmcustomservermod.broadcast.network;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.simple.SimpleChannel;

public class BroadcastNetwork {
    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("minecraftmodde", "broadcast_channel"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int packetId = 0;

    public static void register() {
        INSTANCE.registerMessage(
                packetId++,
                PacketSyncCircuitCameras.class,
                PacketSyncCircuitCameras::encode,
                PacketSyncCircuitCameras::decode,
                PacketSyncCircuitCameras::handle,
                java.util.Optional.of(net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_CLIENT)
        );
    }
}