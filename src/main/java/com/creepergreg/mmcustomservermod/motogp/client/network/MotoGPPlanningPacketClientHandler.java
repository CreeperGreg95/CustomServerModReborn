package com.creepergreg.mmcustomservermod.motogp.client.network;

import com.creepergreg.mmcustomservermod.motogp.client.MotoGPPlanningScreen;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class MotoGPPlanningPacketClientHandler {
    private MotoGPPlanningPacketClientHandler() {}
    public static void open() {
        Minecraft.getInstance().setScreen(new MotoGPPlanningScreen());
    }
}
