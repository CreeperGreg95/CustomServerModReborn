package com.creepergreg.mmcustomservermod.motogp.network;

import com.creepergreg.mmcustomservermod.motogp.client.MotoGPSettingsScreen;
import net.minecraft.client.Minecraft;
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
            // 'setScreen' au lieu de 'displayGuiScreen' en Mojmap
            Minecraft.getInstance().setScreen(new MotoGPSettingsScreen());
        });
        ctx.get().setPacketHandled(true);
    }
}