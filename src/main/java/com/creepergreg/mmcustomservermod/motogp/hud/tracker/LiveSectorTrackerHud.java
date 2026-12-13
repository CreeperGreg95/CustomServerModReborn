package com.creepergreg.mmcustomservermod.motogp.hud.tracker;

import com.creepergreg.mmcustomservermod.motogp.hud.IHudComponent;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudRenderUtils;
import com.creepergreg.mmcustomservermod.motogp.logic.RacePhase;
import com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.Style;

public class LiveSectorTrackerHud implements IHudComponent {

    private static boolean wasPaused = false;
    private static long pauseStartTimestamp = 0L;
    private static boolean wasRedFlag = false;
    private static long redFlagStartTimestamp = 0L;

    @Override
    public boolean isVisible() {
        return ClientRaceData.hudVisible
                && ClientRaceData.session != null
                && !ClientRaceData.session.isEmpty()
                && !ClientRaceData.session.equalsIgnoreCase("none")
                && ClientRaceData.phase != RacePhase.IDLE;
    }

    @Override
    public void render(MatrixStack ms, Minecraft mc, FontRenderer font, float partialTicks) {
        if (!isVisible()) return;

        long now = System.currentTimeMillis();
        boolean isPaused = mc.isPaused();
        boolean isRedFlag = ClientRaceData.activeFlag != null && ClientRaceData.activeFlag.toUpperCase().contains("RED");
        boolean invalidLap = "LAP INVALID".equals(ClientRaceData.currentLapTimeFormatted);
        boolean isLapCancelled = invalidLap || "LAP CANCELLED".equals(ClientRaceData.currentLapTimeFormatted) || isRedFlag;

        boolean isSessionFinished = ClientRaceData.phase == RacePhase.IDLE
                || (ClientRaceData.phase == RacePhase.FINISH && ClientRaceData.currentLapStartTime == 0);
        if (isSessionFinished) {
            ClientRaceData.currentLapStartTime = 0;
            ClientRaceData.currentLapTimeFormatted = "0:00.000";
            ClientRaceData.sectorColors = new int[] { 0xFF555555, 0xFF555555, 0xFF555555, 0xFF555555 };
        }

        if (isPaused) {
            if (!wasPaused) { wasPaused = true; pauseStartTimestamp = now; }
        } else if (wasPaused) {
            wasPaused = false;
            if (ClientRaceData.currentLapStartTime > 0) ClientRaceData.currentLapStartTime += (now - pauseStartTimestamp);
        }

        if (isRedFlag) {
            if (!wasRedFlag) { wasRedFlag = true; redFlagStartTimestamp = now; }
        } else if (wasRedFlag) {
            wasRedFlag = false;
            if (ClientRaceData.currentLapStartTime > 0) ClientRaceData.currentLapStartTime += (now - redFlagStartTimestamp);
        }

        int rectW = 18;
        int numRects = 4;
        int gap = 2;
        int totalWidth = (rectW * numRects) + (gap * (numRects - 1)); // 78 px

        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int x = screenWidth - totalWidth - 16;
        int y = 14;

        ms.pushPose();
        ms.translate(0, 0, 400);

        String timeStr;
        if (isSessionFinished || "LAP CANCELLED".equals(ClientRaceData.currentLapTimeFormatted)) {
            timeStr = "0:00.000";
        } else if (!invalidLap && ClientRaceData.currentLapTimeFormatted != null && !ClientRaceData.currentLapTimeFormatted.isEmpty()) {
            timeStr = ClientRaceData.currentLapTimeFormatted;
        } else if (ClientRaceData.currentLapStartTime > 0) {
            long currentRef = isPaused ? pauseStartTimestamp : (isRedFlag ? redFlagStartTimestamp : now);
            long running = Math.max(0L, currentRef - ClientRaceData.currentLapStartTime);
            timeStr = String.format("%d:%02d.%03d", (running / 60000), (running / 1000) % 60, running % 1000);
        } else {
            timeStr = "0:00.000";
        }

        StringTextComponent timeComp = new StringTextComponent(timeStr);
        timeComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));

        ms.pushPose();
        float textScale = 0.92f;
        int textW = (int)(font.width(timeComp) * textScale);
        ms.translate(x + (totalWidth - textW), y, 0);
        ms.scale(textScale, textScale, 1f);
        int timerTextColor = isRedFlag ? 0xFFFF2222 : 0xFFFFFFFF;
        font.draw(ms, timeComp, 0, 0, timerTextColor);
        ms.popPose();

        int rectY = y + 12;
        int rectH = 3;

        int[] colors = isSessionFinished
                ? new int[] { 0xFF555555, 0xFF555555, 0xFF555555, 0xFF555555 }
                : ((ClientRaceData.sectorColors != null && ClientRaceData.sectorColors.length == 4)
                ? ClientRaceData.sectorColors
                : new int[] { 0xFF555555, 0xFF555555, 0xFF555555, 0xFF555555 });

        for (int i = 0; i < numRects; i++) {
            int rx = x + i * (rectW + gap);
            AbstractGui.fill(ms, rx, rectY, rx + rectW, rectY + rectH, colors[i]);
        }

        if (isLapCancelled && !isSessionFinished) {
            int badgeW = totalWidth;
            int badgeH = 11;
            int badgeY = rectY + rectH + 3;
            drawBiseauBadge(ms, font, x, badgeY, badgeW, badgeH, "LAP CANCELLED", 0xFFE2001A, 0xFFFFFFFF);
        }

        ms.popPose();
    }

    private static void drawBiseauBadge(MatrixStack ms, FontRenderer font, int x, int y, int w, int h, String text, int bgColor, int textColor) {
        int biseau = 4;
        AbstractGui.fill(ms, x, y, x + w, y + h - biseau, bgColor);
        for (int i = 0; i < biseau; i++) {
            int lineY = y + h - biseau + i;
            int lineW = w - (i + 1);
            AbstractGui.fill(ms, x, lineY, x + lineW, lineY + 1, bgColor);
        }

        StringTextComponent comp = new StringTextComponent(text);
        comp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));
        ms.pushPose();
        float scale = 0.62f;
        int tw = (int)(font.width(comp) * scale);
        ms.translate(x + (w - tw) / 2.0f, y + 2.5f, 0);
        ms.scale(scale, scale, 1f);
        font.draw(ms, comp, 0, 0, textColor);
        ms.popPose();
    }
}