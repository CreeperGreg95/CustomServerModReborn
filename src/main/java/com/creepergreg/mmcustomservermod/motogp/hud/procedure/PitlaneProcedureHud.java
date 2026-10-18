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

    /** Un RED FLAG interrompt aussi l'annonce d'ouverture de la pit lane. */
    private static boolean isRedFlag() {
        return ClientRaceData.activeFlag != null &&
                ClientRaceData.activeFlag.toUpperCase(java.util.Locale.ROOT).contains("RED");
    }

    @Override
    public boolean isVisible() {
        if (!ClientRaceData.hudVisible || isRedFlag()) return false;
        RacePhase p = ClientRaceData.phase;
        // V24 : pendant le warm-up, seul le bandeau WARM UP LAP est affiche.
        // Ne plus laisser PIT LANE IS CLOSED pendant tout le tour de chauffe.
        if (p == RacePhase.WARMUP_LAP) return false;
        return p == RacePhase.SIGHTING_LAP
                || p == RacePhase.WAITING_GRID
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

        // Format un peu plus large pour "PIT LANE CLOSES IN", tout en restant
        // compact sur les echelles GUI reduites.
        int width  = Math.min(122, Math.max(86, screenWidth - 32));
        int height = 30;

        int sec = (ClientRaceData.restartCountdownSec > 0) ? ClientRaceData.restartCountdownSec : Math.max(0, ClientRaceData.timeRemainingSec);

        String headerText;
        boolean greenLightOn, redLightOn;
        String contentText;
        int contentColor;

        if (ClientRaceData.restartCountdownSec > 0) {
            // Ancienne presentation de compte a rebours, conservee pour compatibilite.
            headerText   = "PIT LANE OPENS IN";
            redLightOn   = true;
            greenLightOn = false;
            contentText  = formatCountdown(sec);
            contentColor = 0xFFFFFFFF;
        } else if (ClientRaceData.restartCountdownSec == -1) {
            // Compatibilite avec l'ancienne fenetre de pit lane ouverte.
            headerText   = "PIT LANE IS";
            redLightOn   = false;
            greenLightOn = true;
            contentText  = "OPEN";
            contentColor = 0xFF00FF00;
        } else if (phase == RacePhase.WAITING_SIGHTING) {
            headerText   = "PIT LANE OPENS IN";
            redLightOn   = true;
            greenLightOn = false;
            contentText  = formatCountdown(sec);
            contentColor = 0xFFFFFFFF;
        } else if (phase == RacePhase.SIGHTING_LAP) {
            // Toute la minute d'ouverture, et non seulement les 3 premieres secondes.
            // Le temps provient du serveur via PacketSyncRaceState.
            headerText   = "PIT LANE CLOSES IN";
            redLightOn   = false;
            greenLightOn = true;
            contentText  = formatCountdown(sec);
            contentColor = 0xFFFFFFFF;
        } else {
            // WAITING_GRID et WARMUP_LAP : la pit lane est fermee.
            // Ne plus afficher "PROCEDURE CLOSED" (etat ambigu / premature).
            headerText   = "PIT LANE IS";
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
        float tScale = Math.min(0.68f, (width - 12.0f) / Math.max(1, font.width(headerComp)));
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
        float cScale = Math.min(1.38f,
                (width - (contentX - baseX) - 5.0f) / Math.max(1, font.width(mainComp)));
        ms.translate(contentX, baseY + 11.0f, 0);
        ms.scale(cScale, cScale, 1f);
        font.draw(ms, mainComp, 0, 0, contentColor);
        ms.popPose();

        ms.popPose();
    }

    private static String formatCountdown(int seconds) {
        int value = Math.max(0, seconds);
        if (value >= 3600) {
            return String.format(java.util.Locale.ROOT, "%d:%02d:%02d",
                    value / 3600, (value % 3600) / 60, value % 60);
        }
        return String.format(java.util.Locale.ROOT, "%02d:%02d", value / 60, value % 60);
    }
}
