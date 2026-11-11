package com.creepergreg.mmcustomservermod.motogp.client.network;

import com.creepergreg.mmcustomservermod.motogp.client.MotoGPConfig;
import com.creepergreg.mmcustomservermod.motogp.client.MotoGPHudOverlay;
import com.creepergreg.mmcustomservermod.motogp.client.MotoGPSettingsScreen;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class MotoGPSettingsPacketClientHandler {
    private MotoGPSettingsPacketClientHandler() { }

    public static void open() {
        Minecraft.getInstance().setScreen(new MotoGPSettingsScreen());
    }

    public static void apply(MotoGPConfig config) {
        MotoGPHudOverlay.applyConfig(config);
    }
}
