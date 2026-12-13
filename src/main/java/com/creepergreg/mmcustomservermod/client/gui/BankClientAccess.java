package com.creepergreg.mmcustomservermod.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class BankClientAccess {
    private BankClientAccess() {}

    public static void openOrUpdate(long webEmeralds, long pendingEmeralds, int mcEmeralds, int mcFreeSpace,
                                    boolean autoClaimEnabled, long depositedTotal, long withdrawnTotal,
                                    String feedbackMessage, boolean feedbackSuccess) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof BankScreen) {
            ((BankScreen) mc.screen).updateData(
                    webEmeralds, pendingEmeralds, mcEmeralds, mcFreeSpace,
                    autoClaimEnabled, depositedTotal, withdrawnTotal,
                    feedbackMessage, feedbackSuccess
            );
        } else {
            mc.setScreen(new BankScreen(
                    webEmeralds, pendingEmeralds, mcEmeralds, mcFreeSpace,
                    autoClaimEnabled, depositedTotal, withdrawnTotal,
                    feedbackMessage, feedbackSuccess
            ));
        }
    }
}