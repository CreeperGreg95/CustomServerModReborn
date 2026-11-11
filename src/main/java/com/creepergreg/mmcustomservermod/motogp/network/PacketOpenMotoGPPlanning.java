package com.creepergreg.mmcustomservermod.motogp.network;

import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class PacketOpenMotoGPPlanning {

    public static void encode(PacketOpenMotoGPPlanning msg, PacketBuffer buf) {}
    public static PacketOpenMotoGPPlanning decode(PacketBuffer buf) { return new PacketOpenMotoGPPlanning(); }

    public static void handle(PacketOpenMotoGPPlanning msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.creepergreg.mmcustomservermod.motogp.client.network.MotoGPPlanningPacketClientHandler.open());
        });
        ctx.get().setPacketHandled(true);
    }
}