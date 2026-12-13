package com.creepergreg.mmcustomservermod.motogp.hud.procedure;

import com.creepergreg.mmcustomservermod.motogp.hud.IHudComponent;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudAnimationController;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudRenderUtils;
import com.creepergreg.mmcustomservermod.motogp.logic.RacePhase;
import com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.Style;

public class PitlaneProcedureHud implements IHudComponent {

    private static final ResourceLocation FONT_WIDE = new ResourceLocation("minecraftmodde", "mgpdisplaymediumwide");

    private RacePhase lastPhase = RacePhase.IDLE;
    private boolean lastRestartActive = false;
    private long phaseChangeTime = 0L;

    @Override
    public boolean isVisible() {
        RacePhase p = ClientRaceData.phase;
        if (!ClientRaceData.hudVisible || p == RacePhase.START_SEQUENCE) return false;
        return p == RacePhase.BROADCAST_START
                || p == RacePhase.SIGHTING_LAP
                || p == RacePhase.WAITING_GRID
                || p == RacePhase.WAITING_SIGHTING
                || p == RacePhase.WARMUP_LAP
                || ClientRaceData.restartCountdownSec > 0;
    }

    @Override
    public void render(MatrixStack ms, Minecraft mc, FontRenderer font, float partialTicks) {
        if (!isVisible()) {
            lastRestartActive = false;
            lastPhase = ClientRaceData.phase;
            return;
        }

        long now = System.currentTimeMillis();
        boolean restartActive = ClientRaceData.restartCountdownSec > 0;
        if (ClientRaceData.phase != lastPhase || (restartActive && !lastRestartActive)) {
            lastPhase = ClientRaceData.phase;
            phaseChangeTime = now;
        }
        lastRestartActive = restartActive;

        long elapsedMs = now - phaseChangeTime;
        RacePhase phase = ClientRaceData.phase;

        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();
        int height = 28;
        int sec = (ClientRaceData.restartCountdownSec > 0)
                ? ClientRaceData.restartCountdownSec
                : Math.max(0, ClientRaceData.timeRemainingSec);

        String headerText;
        boolean greenLightOn;
        boolean redLightOn;
        String contentText;
        int contentColor;

        if (ClientRaceData.restartCountdownSec > 0) {
            headerText = "PIT LANE OPENS IN";
            redLightOn = true;
            greenLightOn = false;
            contentText = String.format("%02d:%02d", sec / 60, sec % 60);
            contentColor = 0xFFFFFFFF;
        } else if (phase == RacePhase.BROADCAST_START || phase == RacePhase.WAITING_SIGHTING) {
            headerText = "SIGHTING LAP IN";
            redLightOn = true;
            greenLightOn = false;
            contentText = String.format("%02d:%02d", sec / 60, sec % 60);
            contentColor = 0xFFFFFFFF;
        } else if (phase == RacePhase.SIGHTING_LAP) {
            headerText = "SIGHTING LAP ENDS IN";
            redLightOn = false;
            greenLightOn = true;
            contentText = String.format("%02d:%02d", sec / 60, sec % 60);
            contentColor = elapsedMs < 5000L ? 0xFF00FF00 : 0xFFFFFFFF;
        } else if (phase == RacePhase.WAITING_GRID) {
            headerText = "WARM UP LAP IN";
            redLightOn = true;
            greenLightOn = false;
            contentText = String.format("%02d:%02d", sec / 60, sec % 60);
            contentColor = 0xFFFFFFFF;
        } else if (phase == RacePhase.WARMUP_LAP) {
            headerText = ClientRaceData.startConfirmed ? "LIGHTS OUT IN" : "WARM UP LAP";
            redLightOn = false;
            greenLightOn = true;
            contentText = String.format("%02d:%02d", sec / 60, sec % 60);
            contentColor = 0xFFFFFFFF;
        } else {
            return;
        }

        final int padLeft = 6;
        final int padRight = 7;
        final int lightW = 13;
        final int lightH = 5;
        final int lightGap = 2;
        final int lightYLocal = 13;
        final int contentGap = 7;
        final float headerScale = 0.58f;
        final float contentScale = (contentText.length() <= 5) ? 1.18f : 0.96f;

        StringTextComponent headerComp = new StringTextComponent(headerText);
        headerComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));
        int headerWidthPx = (int) Math.ceil(font.width(headerComp) * headerScale);

        StringTextComponent mainComp = new StringTextComponent(contentText);
        mainComp.setStyle(Style.EMPTY.withFont(FONT_WIDE));
        int contentWidthPx = (int) Math.ceil(font.width(mainComp) * contentScale);

        int contentStartX = padLeft + lightW + contentGap;
        int bodyWidth = contentStartX + contentWidthPx + padRight;
        int headerWidth = padLeft + headerWidthPx + padRight;
        int width = Math.max(96, Math.max(bodyWidth, headerWidth));

        float slideIn = HudAnimationController.easeOutCubic(Math.min(1f, elapsedMs / 300.0f));
        int finalX = screenWidth - width - 16;
        int offscreenX = screenWidth + 10;
        int baseX = (int) (offscreenX - ((offscreenX - finalX) * slideIn));
        int baseY = (screenHeight - height) / 2;

        ms.pushPose();
        ms.translate(0, 0, 450);

        int bevel = 4;
        AbstractGui.fill(ms, baseX, baseY, baseX + width, baseY + height - bevel, 0xEE0A0A10);
        for (int i = 0; i < bevel; i++) {
            int lineY = baseY + height - bevel + i;
            int lineW = width - (i + 1);
            AbstractGui.fill(ms, baseX, lineY, baseX + lineW, lineY + 1, 0xEE0A0A10);
        }

        ms.pushPose();
        ms.translate(baseX + padLeft, baseY + 3.2f, 0);
        ms.scale(headerScale, headerScale, 1f);
        font.draw(ms, headerComp, 0, 0, 0xFFFFFFFF);
        ms.popPose();

        int lightX = baseX + padLeft;
        int lightY = baseY + lightYLocal;
        AbstractGui.fill(ms, lightX, lightY, lightX + lightW, lightY + lightH,
                redLightOn ? 0xFFFF0000 : 0xFF350808);
        AbstractGui.fill(ms, lightX, lightY + lightH + lightGap, lightX + lightW,
                lightY + (lightH * 2) + lightGap,
                greenLightOn ? 0xFF00FF00 : 0xFF052B05);

        float lightsCenterY = lightYLocal + ((lightH * 2) + lightGap) / 2.0f;
        float contentHeightPx = font.lineHeight * contentScale;
        float contentY = baseY + lightsCenterY - (contentHeightPx / 2.0f) + 0.9f;

        ms.pushPose();
        ms.translate(baseX + contentStartX, contentY, 0);
        ms.scale(contentScale, contentScale, 1f);
        font.draw(ms, mainComp, 0, 0, contentColor);
        ms.popPose();

        ms.popPose();
    }
}
