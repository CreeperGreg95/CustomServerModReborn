package com.creepergreg.mmcustomservermod.motogp.hud.banner;

import com.creepergreg.mmcustomservermod.motogp.hud.IHudComponent;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudAnimationController;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudRenderUtils;
import com.creepergreg.mmcustomservermod.motogp.logic.RacePhase;
import com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.Style;

public class FlagBannerHud implements IHudComponent {

    private String activeFlag = "OFF";
    private String bannerText = "";
    private int bgColor = 0;
    private int textColor = 0;
    private long stateChangeTime = 0L;
    private float animProgress = 0f;

    @Override
    public boolean isVisible() {
        if (!ClientRaceData.hudVisible) return false;

        // Empêche formellement de superposer TRACK CLEAR sur WARM UP LAP ou SIGHTING LAP
        if (ClientRaceData.phase == RacePhase.SIGHTING_LAP || ClientRaceData.phase == RacePhase.WARMUP_LAP) {
            return false;
        }

        String flag = ClientRaceData.activeFlag != null ? ClientRaceData.activeFlag.toUpperCase() : "OFF";
        return !flag.equals("OFF") || animProgress > 0.01f;
    }

    @Override
    public void render(MatrixStack ms, Minecraft mc, FontRenderer font, float partialTicks) {
        if (!isVisible()) return;

        long now = System.currentTimeMillis();
        String flag = ClientRaceData.activeFlag != null ? ClientRaceData.activeFlag.toUpperCase() : "OFF";

        if (!flag.equals(activeFlag)) {
            activeFlag = flag;
            stateChangeTime = now;

            if (!flag.equals("OFF")) {
                if (flag.contains("YELLOW")) {
                    bgColor = 0xFFFFE000;
                    textColor = 0xFF000000;
                    bannerText = "YELLOW FLAG";
                } else if (flag.contains("RED")) {
                    bgColor = 0xFFE2001A;
                    textColor = 0xFFFFFFFF;
                    bannerText = "RED FLAG";
                } else if (flag.contains("BLUE")) {
                    bgColor = 0xFF0077D6;
                    textColor = 0xFFFFFFFF;
                    bannerText = "BLUE FLAG";
                } else if (flag.contains("WHITE")) {
                    bgColor = 0xFFFFFFFF;
                    textColor = 0xFF000000;
                    bannerText = "WHITE FLAG";
                } else if (flag.contains("GREEN")) {
                    bgColor = 0xFF00B030;
                    textColor = 0xFFFFFFFF;
                    bannerText = "TRACK CLEAR";
                } else {
                    bgColor = 0xFF121216;
                    textColor = 0xFFFFFFFF;
                    bannerText = flag.replace("_FLASHING", " FLAG");
                }
            }
        }

        boolean isActive = !activeFlag.equals("OFF");
        long elapsed = now - stateChangeTime;

        if (isActive) {
            animProgress = HudAnimationController.easeOutCubic(Math.min(1f, elapsed / 300.0f));
        } else {
            animProgress = Math.max(0f, 1f - HudAnimationController.easeInCubic(Math.min(1f, elapsed / 250.0f)));
        }

        if (animProgress <= 0.01f || bannerText.isEmpty()) return;

        StringTextComponent textComp = new StringTextComponent(bannerText);
        textComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_GP));

        int textW = font.width(textComp);
        int bannerHeight = 20;
        int bannerWidth = textW + 36;
        int bevel = 5;

        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int bannerX = (screenWidth - bannerWidth) / 2;

        int targetY = 16;
        int offscreenY = -bannerHeight - 6;
        int bannerY = (int)(offscreenY + (targetY - offscreenY) * animProgress);

        ms.pushPose();
        ms.translate(0, 0, 400);

        HudRenderUtils.drawBeveledRect(ms, bannerX, bannerY, bannerWidth, bannerHeight, bevel, bgColor);

        int textX = bannerX + (bannerWidth - textW) / 2;
        int textY = bannerY + (bannerHeight - font.lineHeight) / 2;
        font.draw(ms, textComp, textX, textY, textColor);

        ms.popPose();
    }
}