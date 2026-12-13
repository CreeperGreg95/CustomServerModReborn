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

import java.util.Locale;

public class ProcedureBannerHud implements IHudComponent {

    private static final int INITIAL_Y = 15;
    private static final int SHIFTED_Y = 40; // Sous FlagBannerHud (y=16, h=20) + 4px d'espace
    private static final int BANNER_HEIGHT = 18;

    public static int maxBottomY(FontRenderer font) {
        return SHIFTED_Y + BANNER_HEIGHT + font.lineHeight;
    }

    private boolean wasRendering = false;
    private long lastRenderTime = 0L;
    private float offsetT = 0f;
    private float showT = 0f;
    private String lastBannerText = "SIGHTING LAP";
    private boolean showStartConfirmed;

    private boolean isProcedurePhase() {
        return ClientRaceData.phase == RacePhase.SIGHTING_LAP
                || ClientRaceData.phase == RacePhase.WARMUP_LAP;
    }

    @Override
    public boolean isVisible() {
        boolean redFlag = ClientRaceData.activeFlag != null &&
                ClientRaceData.activeFlag.toUpperCase(Locale.ROOT).contains("RED");
        if (!ClientRaceData.hudVisible || redFlag) {
            showT = 0f;
            wasRendering = false;
            return false;
        }
        return isProcedurePhase() || wasRendering;
    }

    @Override
    public void render(MatrixStack ms, Minecraft mc, FontRenderer font, float partialTicks) {
        if (!isVisible()) return;

        long now = System.currentTimeMillis();
        boolean active = isProcedurePhase();
        boolean flagActive = ClientRaceData.activeFlag != null
                && !ClientRaceData.activeFlag.trim().isEmpty()
                && !ClientRaceData.activeFlag.equalsIgnoreCase("OFF");

        if (!wasRendering) {
            wasRendering = true;
            lastRenderTime = now;
            offsetT = flagActive ? 1.0f : 0.0f;
            showT = 0f;
        }

        long deltaMs = Math.max(0L, Math.min(100L, now - lastRenderTime));
        lastRenderTime = now;

        if (active) {
            boolean warmUp = ClientRaceData.phase == RacePhase.WARMUP_LAP;
            lastBannerText = warmUp ? "WARM UP LAP" : "SIGHTING LAP";
            showStartConfirmed = warmUp && ClientRaceData.startConfirmed;
            showT = Math.min(1.0f, showT + (deltaMs / 350.0f));
        } else {
            showT = Math.max(0.0f, showT - (deltaMs / 280.0f));
        }

        if (flagActive) {
            offsetT = Math.min(1.0f, offsetT + (deltaMs / 220.0f));
        } else {
            offsetT = Math.max(0.0f, offsetT - (deltaMs / 320.0f));
        }

        // The first frame has no elapsed time. Keep its timestamp for the next frame.
        if (!active && showT <= 0f) {
            wasRendering = false;
            return;
        }

        StringTextComponent textComp = new StringTextComponent(lastBannerText);
        textComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION).withColor(TextFormatting.WHITE));
        StringTextComponent confirmation = new StringTextComponent("START CONFIRMED");
        confirmation.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));

        int textWidth    = font.width(textComp);
        int confirmationWidth = showStartConfirmed ? font.width(confirmation) : 0;
        int bannerWidth  = Math.max(textWidth, confirmationWidth) + 30;
        int bannerHeight = BANNER_HEIGHT + (showStartConfirmed ? font.lineHeight : 0);
        int bevel        = 5;

        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int bannerX     = (screenWidth - bannerWidth) / 2;

        float easedOffset = HudAnimationController.easeInOutCubic(offsetT);
        float targetY = INITIAL_Y + (SHIFTED_Y - INITIAL_Y) * easedOffset;

        float slideDown = HudAnimationController.easeOutCubic(showT);
        float offscreenY = -bannerHeight - 5.0f;
        int bannerY = Math.round(offscreenY + (targetY - offscreenY) * slideDown);

        ms.pushPose();
        ms.translate(0, 0, 390);
        HudRenderUtils.drawBeveledRect(ms, bannerX, bannerY, bannerWidth, bannerHeight, bevel, 0xEE0B0B0E);
        int lineColor = showStartConfirmed ? 0xFF00D030 : 0xFFE2001A;
        AbstractGui.fill(ms, bannerX, bannerY + bannerHeight - 1, bannerX + bannerWidth - bevel, bannerY + bannerHeight, lineColor);

        int textX = bannerX + (bannerWidth - textWidth) / 2;
        int textY = bannerY + (BANNER_HEIGHT - font.lineHeight) / 2;
        font.draw(ms, textComp, textX, textY, 0xFFFFFF);
        if (showStartConfirmed) {
            font.draw(ms, confirmation, bannerX + (bannerWidth - confirmationWidth) / 2,
                    textY + font.lineHeight, lineColor);
        }
        ms.popPose();
    }

}
