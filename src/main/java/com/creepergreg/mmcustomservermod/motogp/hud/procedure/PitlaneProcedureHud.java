package com.creepergreg.mmcustomservermod.motogp.hud.procedure;

import com.creepergreg.mmcustomservermod.motogp.hud.IHudComponent;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudAnimationController;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudRenderUtils;
import com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData;
import com.creepergreg.mmcustomservermod.motogp.logic.RacePhase;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.Style;

public class PitlaneProcedureHud implements IHudComponent {

    private RacePhase lastPhase = RacePhase.IDLE;
    private long phaseChangeTime = 0L;

    @Override
    public boolean isVisible() {
        if (!ClientRaceData.hudVisible) return false;
        RacePhase p = ClientRaceData.phase;
        return p == RacePhase.SIGHTING_LAP
                || p == RacePhase.WAITING_GRID
                || p == RacePhase.WARMUP_LAP
                || p == RacePhase.WAITING_SIGHTING
                || ClientRaceData.restartCountdownSec != 0;
    }

    @Override
    public void render(MatrixStack ms, Minecraft mc, FontRenderer font, float partialTicks) {
        if (!isVisible()) return;

        long now = System.currentTimeMillis();
        if (ClientRaceData.phase != lastPhase) {
            lastPhase = ClientRaceData.phase;
            phaseChangeTime = now;
        }

        long elapsedMs = now - phaseChangeTime;
        RacePhase phase = ClientRaceData.phase;

        int screenWidth  = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();

        // Dimensions compactes
        int width  = 86;
        int height = 28;

        int sec = (ClientRaceData.restartCountdownSec > 0) ? ClientRaceData.restartCountdownSec : Math.max(0, ClientRaceData.timeRemainingSec);

        String headerText;
        boolean greenLightOn, redLightOn;
        String contentText;
        int contentColor;

        if (ClientRaceData.restartCountdownSec > 0) {
            headerText   = "PIT LANE OPENS IN";
            redLightOn   = true;
            greenLightOn = false;
            contentText  = String.format("0:%02d:%02d", (sec % 3600) / 60, sec % 60);
            contentColor = 0xFFFFFFFF;
        } else if (ClientRaceData.restartCountdownSec == -1) {
            headerText   = "PIT LANE IS";
            redLightOn   = false;
            greenLightOn = true;
            contentText  = "OPEN";
            contentColor = 0xFF00FF00;
        } else if (phase == RacePhase.WAITING_GRID) {
            headerText   = "WARM UP LAP IN";
            redLightOn   = true;
            greenLightOn = false;
            contentText  = String.format("0:%02d:%02d", (sec % 3600) / 60, sec % 60);
            contentColor = 0xFFFFFFFF;
        } else if (phase == RacePhase.WAITING_SIGHTING && sec > 0) {
            headerText   = "PIT LANE OPENS IN";
            redLightOn   = true;
            greenLightOn = false;
            contentText  = String.format("0:%02d:%02d", (sec % 3600) / 60, sec % 60);
            contentColor = 0xFFFFFFFF;
        } else if (phase == RacePhase.SIGHTING_LAP && elapsedMs < 3000L) {
            headerText   = "PIT LANE IS";
            redLightOn   = false;
            greenLightOn = true;
            contentText  = "OPEN";
            contentColor = 0xFF00FF00;
        } else {
            headerText   = "PROCEDURE";
            redLightOn   = true;
            greenLightOn = false;
            contentText  = "CLOSED";
            contentColor = 0xFFFF2200;
        }

        float slideIn = HudAnimationController.easeOutCubic(Math.min(1f, elapsedMs / 300.0f));
        int finalX = screenWidth - width - 16;
        int offscreenX = screenWidth + 10;
        int baseX = (int)(offscreenX - ((offscreenX - finalX) * slideIn));
        int baseY = (screenHeight - height) / 2;

        ms.pushPose();
        ms.translate(0, 0, 450);

        // 1. Fond noir avec biseau 45° inférieur droit
        int biseau = 4;
        AbstractGui.fill(ms, baseX, baseY, baseX + width, baseY + height - biseau, 0xEE0A0A10);
        for (int i = 0; i < biseau; i++) {
            int lineY = baseY + height - biseau + i;
            int lineW = width - (i + 1);
            AbstractGui.fill(ms, baseX, lineY, baseX + lineW, lineY + 1, 0xEE0A0A10);
        }

        // 2. Header
        StringTextComponent headerComp = new StringTextComponent(headerText);
        headerComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));
        ms.pushPose();
        float tScale = 0.58f;
        ms.translate(baseX + 6, baseY + 3.5f, 0);
        ms.scale(tScale, tScale, 1f);
        font.draw(ms, headerComp, 0, 0, 0xFFFFFFFF);
        ms.popPose();

        // 3. Feux LED ajustés
        int lightX = baseX + 6;
        int lightY = baseY + 12;
        int lightW = 13;
        int lightH = 5;
        int lightGap = 2;

        // Feu Rouge
        AbstractGui.fill(ms, lightX, lightY, lightX + lightW, lightY + lightH,
                redLightOn ? 0xFFFF0000 : 0xFF350808);
        // Feu Vert
        AbstractGui.fill(ms, lightX, lightY + lightH + lightGap, lightX + lightW, lightY + (lightH * 2) + lightGap,
                greenLightOn ? 0xFF00FF00 : 0xFF052B05);

        // 4. Chrono grand format (1.38f : occupe tout l'espace disponible)
        int contentX = lightX + lightW + 4;
        StringTextComponent mainComp = new StringTextComponent(contentText);
        mainComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_GP));
        ms.pushPose();
        float cScale = 1.38f;
        ms.translate(contentX, baseY + 10.5f, 0);
        ms.scale(cScale, cScale, 1f);
        font.draw(ms, mainComp, 0, 0, contentColor);
        ms.popPose();

        ms.popPose();
    }
}