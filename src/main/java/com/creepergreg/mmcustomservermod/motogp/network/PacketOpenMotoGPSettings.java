package com.creepergreg.mmcustomservermod.motogp.network;

import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class PacketOpenMotoGPSettings {

    public static void encode(PacketOpenMotoGPSettings msg, PacketBuffer buf) {
        // Paquet vide (sert juste de signal)
    }

    public static PacketOpenMotoGPSettings decode(PacketBuffer buf) {
        return new PacketOpenMotoGPSettings();
    }

    public static void handle(PacketOpenMotoGPSettings msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.creepergreg.mmcustomservermod.motogp.client.network.MotoGPSettingsPacketClientHandler.open());
        });
        ctx.get().setPacketHandled(true);
    }
}