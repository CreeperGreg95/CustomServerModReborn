package com.creepergreg.mmcustomservermod.motogp.hud.status;

import com.creepergreg.mmcustomservermod.motogp.hud.IHudComponent;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudRenderUtils;
import com.creepergreg.mmcustomservermod.motogp.hud.common.PilotIdentityHud;
import com.creepergreg.mmcustomservermod.motogp.logic.RacePhase;
import com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.Style;

public class PilotLiveStatusHud implements IHudComponent {

    public static boolean WORK_IN_PROGRESS_VISIBLE = true;

    private static float animProgress = 0.0f;
    private static long lastFrameTime = System.currentTimeMillis();

    @Override
    public boolean isVisible() {
        return WORK_IN_PROGRESS_VISIBLE;
    }

    private boolean shouldDisplay() {
        if (!ClientRaceData.hudVisible || ClientRaceData.session == null || ClientRaceData.session.equalsIgnoreCase("none")) {
            return false;
        }
        if (ClientRaceData.phase == RacePhase.IDLE || ClientRaceData.phase == RacePhase.FINISH) {
            return false;
        }
        if (ClientRaceData.activeFlag != null && ClientRaceData.activeFlag.toUpperCase().contains("RED")) {
            return false;
        }
        return ClientRaceData.currentLapStartTime > 0;
    }

    @Override
    public void render(MatrixStack ms, Minecraft mc, FontRenderer font, float partialTicks) {
        if (!isVisible() || mc.player == null) return;

        long now = System.currentTimeMillis();
        float dt = Math.min(0.05f, (now - lastFrameTime) / 1000.0f);
        lastFrameTime = now;

        boolean targetVisible = shouldDisplay();

        if (targetVisible) {
            animProgress = Math.min(1.0f, animProgress + dt * 4.5f);
        } else {
            animProgress = Math.max(0.0f, animProgress - dt * 4.5f);
        }

        if (animProgress <= 0.001f) return;

        float ease = animProgress * animProgress * (3.0f - 2.0f * animProgress);

        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();

        int cardWidth = 140;
        int cardHeight = 34;
        int startX = (screenWidth - cardWidth) / 2;
        int baseY = screenHeight - cardHeight - 26;

        int animatedY = baseY + (int)((1.0f - ease) * 45);

        String nameStr = mc.player.getName().getString().toUpperCase();
        String posStr = "1";
        int pilotNumber = PilotIdentityHud.number(mc.player.getName().getString(), 0);
        String numStr = pilotNumber > 0 ? Integer.toString(pilotNumber) : "--";
        int teamColor = pilotNumber > 0 ? PilotIdentityHud.colour(pilotNumber) : 0xFF666666;

        long running = Math.max(0L, now - ClientRaceData.currentLapStartTime);
        String liveTimeStr = String.format("%d:%02d.%03d", (running / 60000), (running / 1000) % 60, running % 1000);

        int[] colors = (ClientRaceData.sectorColors != null && ClientRaceData.sectorColors.length == 4)
                ? ClientRaceData.sectorColors
                : new int[] { 0xFF555555, 0xFF555555, 0xFF555555, 0xFF555555 };

        int activeChronoColor = 0xFFFFFFFF;
        for (int s = 3; s >= 0; s--) {
            if (colors[s] != 0xFF555555) {
                activeChronoColor = colors[s];
                break;
            }
        }

        ms.pushPose();
        ms.translate(0, 0, 400);

        AbstractGui.fill(ms, startX, animatedY, startX + cardWidth, animatedY + cardHeight - 2, 0xEE0A0A12);

        int posBoxW = 16;
        AbstractGui.fill(ms, startX, animatedY, startX + posBoxW, animatedY + cardHeight - 2, 0xFFFFFFFF);
        StringTextComponent posComp = new StringTextComponent(posStr);
        posComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_GP));
        int pW = font.width(posComp);
        font.draw(ms, posComp, startX + (posBoxW - pW) / 2.0f, animatedY + 9, 0xFF0A0A12);

        int numBoxW = 20;
        int numBoxH = 13;
        int numBoxX = startX + cardWidth - numBoxW - 3;
        AbstractGui.fill(ms, numBoxX, animatedY + 3, numBoxX + numBoxW, animatedY + 3 + numBoxH, teamColor);

        StringTextComponent numComp = new StringTextComponent(numStr);
        numComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_GP));
        ms.pushPose();
        int nw = font.width(numComp);
        float nScale = nw > (numBoxW - 2) ? (float)(numBoxW - 2) / nw : 0.65f;
        ms.translate(numBoxX + (numBoxW - (nw * nScale)) / 2.0f, animatedY + 4.5f, 0);
        ms.scale(nScale, nScale, 1f);
        font.draw(ms, numComp, 0, 0, PilotIdentityHud.numberTextColour(teamColor));
        ms.popPose();

        int maxNameW = (numBoxX - (startX + posBoxW + 4)) - 2;
        StringTextComponent nameComp = new StringTextComponent(nameStr);
        nameComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));
        ms.pushPose();
        int realNameW = font.width(nameComp);
        float nameScale = 0.72f;
        if ((realNameW * nameScale) > maxNameW) nameScale = (float) maxNameW / (float) realNameW;
        ms.translate(startX + posBoxW + 4, animatedY + 4, 0);
        ms.scale(nameScale, nameScale, 1f);
        font.draw(ms, nameComp, 0, 0, 0xFFFFFFFF);
        ms.popPose();

        StringTextComponent timeComp = new StringTextComponent(liveTimeStr);
        timeComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));
        ms.pushPose();
        ms.translate(startX + posBoxW + 4, animatedY + 14, 0);
        ms.scale(0.68f, 0.68f, 1f);
        font.draw(ms, timeComp, 0, 0, activeChronoColor);
        ms.popPose();

        String deltaStr = ClientRaceData.latestSectorDelta;
        if (deltaStr != null && !deltaStr.trim().isEmpty()) {
            int deltaX = startX + posBoxW + 56;
            int deltaY = animatedY + 13;
            int deltaBoxW = 38;
            int deltaBoxH = 9;

            AbstractGui.fill(ms, deltaX, deltaY, deltaX + deltaBoxW, deltaY + deltaBoxH, 0xCC1A1A1A);

            StringTextComponent deltaComp = new StringTextComponent(deltaStr.trim());
            deltaComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));
            ms.pushPose();
            float dScale = 0.65f;
            int dw = (int)(font.width(deltaComp) * dScale);
            ms.translate(deltaX + (deltaBoxW - dw) / 2.0f, deltaY + 1.5f, 0);
            ms.scale(dScale, dScale, 1f);
            font.draw(ms, deltaComp, 0, 0, ClientRaceData.latestSectorDeltaColor);
            ms.popPose();
        }

        int rectY = animatedY + 24;
        int availSectW = cardWidth - posBoxW - 8;
        int rectW = (availSectW - (3 * 2)) / 4;
        int rectH = 3;

        for (int s = 0; s < 4; s++) {
            int rx = (startX + posBoxW + 4) + s * (rectW + 2);
            AbstractGui.fill(ms, rx, rectY, rx + rectW, rectY + rectH, colors[s]);
        }

        AbstractGui.fill(ms, startX + posBoxW, animatedY + cardHeight - 2, startX + cardWidth, animatedY + cardHeight, teamColor);

        ms.popPose();
    }
}