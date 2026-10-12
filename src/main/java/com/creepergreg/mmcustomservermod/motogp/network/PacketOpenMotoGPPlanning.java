package com.creepergreg.mmcustomservermod.motogp.network;

import com.creepergreg.mmcustomservermod.motogp.client.MotoGPPlanningScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class PacketOpenMotoGPPlanning {

    public static void encode(PacketOpenMotoGPPlanning msg, PacketBuffer buf) {}
    public static PacketOpenMotoGPPlanning decode(PacketBuffer buf) { return new PacketOpenMotoGPPlanning(); }

    public static void handle(PacketOpenMotoGPPlanning msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            Minecraft.getInstance().setScreen(new MotoGPPlanningScreen());
        });
        ctx.get().setPacketHandled(true);
    }
}