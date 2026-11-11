package com.creepergreg.mmcustomservermod.motogp.client.network;

import com.creepergreg.mmcustomservermod.motogp.client.MotoGPHudOverlay;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class MotoGPPacketClientHandler {
    private MotoGPPacketClientHandler() {}
    public static void trigger(String mClass, String gp, String session) {
        MotoGPHudOverlay.trigger(mClass, gp, session);
    }
}
