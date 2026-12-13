package com.creepergreg.mmcustomservermod.motogp.hud.banner;

import com.creepergreg.mmcustomservermod.motogp.hud.IHudComponent;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudAnimationController;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudRenderUtils;
import com.creepergreg.mmcustomservermod.motogp.logic.RacePhase;
import com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextFormatting;

public class ProcedureBannerHud implements IHudComponent {

    private static final int INITIAL_Y = 15;
    private static final int SHIFTED_Y = 40; // Sous FlagBannerHud (y=16, h=20) + 4px d'espace

    private RacePhase lastPhase = RacePhase.IDLE;
    private boolean lastConfirmed = false;
    private boolean wasRendering = false;
    private long lastRenderTime = 0L;
    private float offsetT = 0f;
    private float showT = 0f;
    private String lastBannerText = "SIGHTING LAP";
    private int lastLineColor = 0xFFE2001A;

    private boolean shouldBannerBeActive() {
        boolean redFlag = ClientRaceData.activeFlag != null &&
                ClientRaceData.activeFlag.toUpperCase(java.util.Locale.ROOT).contains("RED");
        if (!ClientRaceData.hudVisible || redFlag) return false;
        if (ClientRaceData.phase == RacePhase.SIGHTING_LAP) return true;
        if (ClientRaceData.phase == RacePhase.WARMUP_LAP) {
            return true;
        }
        return false;
    }

    @Override
    public boolean isVisible() {
        boolean redFlag = ClientRaceData.activeFlag != null &&
                ClientRaceData.activeFlag.toUpperCase(java.util.Locale.ROOT).contains("RED");
        if (!ClientRaceData.hudVisible || redFlag) {
            showT = 0f;
            wasRendering = false;
            return false;
        }
        return shouldBannerBeActive() || showT > 0.01f;
    }

    @Override
    public void render(MatrixStack ms, Minecraft mc, FontRenderer font, float partialTicks) {
        if (!isVisible()) return;

        long now = System.currentTimeMillis();
        boolean active = shouldBannerBeActive();
        boolean flagActive = ClientRaceData.activeFlag != null
                && !ClientRaceData.activeFlag.trim().isEmpty()
                && !ClientRaceData.activeFlag.equalsIgnoreCase("OFF");

        if (!wasRendering) {
            wasRendering = true;
            lastPhase = ClientRaceData.phase;
            lastConfirmed = ClientRaceData.startConfirmed;
            lastRenderTime = now;
            offsetT = flagActive ? 1.0f : 0.0f;
            showT = 0f;
        }

        long deltaMs = Math.max(0L, Math.min(100L, now - lastRenderTime));
        lastRenderTime = now;

        if (active) {
            if (ClientRaceData.phase != lastPhase || ClientRaceData.startConfirmed != lastConfirmed) {
                lastPhase = ClientRaceData.phase;
                lastConfirmed = ClientRaceData.startConfirmed;
            }
            if (ClientRaceData.phase == RacePhase.WARMUP_LAP) {
                if (ClientRaceData.startConfirmed) {
                    lastBannerText = "START CONFIRMED";
                    lastLineColor = 0xFF00D030;
                } else {
                    lastBannerText = "WARM UP LAP";
                    lastLineColor = 0xFFE2001A;
                }
            } else {
                lastBannerText = "SIGHTING LAP";
                lastLineColor = 0xFFE2001A;
            }
            showT = Math.min(1.0f, showT + (deltaMs / 350.0f));
        } else {
            showT = Math.max(0.0f, showT - (deltaMs / 280.0f));
        }

        if (flagActive) {
            offsetT = Math.min(1.0f, offsetT + (deltaMs / 220.0f));
        } else {
            offsetT = Math.max(0.0f, offsetT - (deltaMs / 320.0f));
        }

        if (showT <= 0.01f) {
            wasRendering = false;
            return;
        }

        StringTextComponent textComp = new StringTextComponent(lastBannerText);
        textComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION).withColor(TextFormatting.WHITE));

        int textWidth    = font.width(textComp);
        int bannerWidth  = textWidth + 30;
        int bannerHeight = 18;
        int bevel        = 5;

        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int bannerX     = (screenWidth - bannerWidth) / 2;

        float easedOffset = HudAnimationController.easeInOutCubic(offsetT);
        float targetY = INITIAL_Y + (SHIFTED_Y - INITIAL_Y) * easedOffset;

        float slideDown = active
                ? HudAnimationController.easeOutCubic(showT)
                : 1.0f - HudAnimationController.easeInCubic(1.0f - showT);
        float offscreenY = -bannerHeight - 5.0f;
        int bannerY = Math.round(offscreenY + (targetY - offscreenY) * slideDown);

        ms.pushPose();
        ms.translate(0, 0, 390);
        HudRenderUtils.drawBeveledRect(ms, bannerX, bannerY, bannerWidth, bannerHeight, bevel, 0xEE0B0B0E);
        AbstractGui.fill(ms, bannerX, bannerY + bannerHeight - 1, bannerX + bannerWidth - bevel, bannerY + bannerHeight, lastLineColor);

        int textX = bannerX + (bannerWidth - textWidth) / 2;
        int textY = bannerY + (bannerHeight - font.lineHeight) / 2;
        font.draw(ms, textComp, textX, textY, 0xFFFFFF);
        ms.popPose();
    }
}