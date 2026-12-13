package com.creepergreg.mmcustomservermod.motogp.hud.status;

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

public class PilotPenaltyHud implements IHudComponent {

    private boolean wasVisible = false;
    private long appearTime = 0L;

    @Override
    public boolean isVisible() {
        if (!ClientRaceData.hudVisible) return false;
        if (ClientRaceData.session == null || ClientRaceData.session.isEmpty() || ClientRaceData.session.equalsIgnoreCase("none")) {
            return false;
        }
        if (ClientRaceData.phase != RacePhase.RACE) return false;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;

        String name = mc.player.getName().getString();
        return ClientRaceData.getPilotLlps(name) > 0 || ClientRaceData.getPilotWarnings(name) > 0;
    }

    @Override
    public void render(MatrixStack ms, Minecraft mc, FontRenderer font, float partialTicks) {
        if (!isVisible() || mc.player == null) {
            wasVisible = false;
            return;
        }

        long now = System.currentTimeMillis();
        if (!wasVisible) {
            wasVisible = true;
            appearTime = now;
        }

        String playerName = mc.player.getName().getString();
        int llps = ClientRaceData.getPilotLlps(playerName);
        int warns = ClientRaceData.getPilotWarnings(playerName);
        if (llps <= 0 && warns <= 0) return;

        boolean hasLlp = llps > 0;
        boolean hasWarn = warns > 0;

        StringTextComponent headerComp = new StringTextComponent("PENALTIES");
        headerComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));

        String llpText = llps + " LLP";
        StringTextComponent llpComp = new StringTextComponent(llpText);
        llpComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_GP));

        String warnText = warns + "/5 WARN";
        StringTextComponent warnComp = new StringTextComponent(warnText);
        warnComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));

        float headerScale = 0.55f;
        float rowScale = 0.85f;
        int iconSize = 9;
        int padX = 7;
        int iconGap = 5;

        int headerW = Math.round(font.width(headerComp) * headerScale);
        int llpRowW = hasLlp ? (iconSize + iconGap + Math.round(font.width(llpComp) * rowScale)) : 0;
        int warnRowW = hasWarn ? (iconSize + iconGap + Math.round(font.width(warnComp) * rowScale)) : 0;

        int width = Math.max(82, Math.max(headerW, Math.max(llpRowW, warnRowW)) + padX * 2);
        int height = (hasLlp && hasWarn) ? 39 : 26;

        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();

        float slideIn = HudAnimationController.easeOutCubic(Math.min(1.0f, (now - appearTime) / 280.0f));
        int finalX = screenWidth - width - 16;
        int offscreenX = screenWidth + 10;
        int baseX = (int) (offscreenX - ((offscreenX - finalX) * slideIn));
        int baseY = (screenHeight - height) / 2;

        // Évite tout chevauchement si la boîte PitlaneProcedureHud est aussi active (ex. sous Red Flag)
        if (ClientRaceData.restartCountdownSec > 0) {
            baseY += 36;
        }

        ms.pushPose();
        ms.translate(0, 0, 440);

        HudRenderUtils.drawBeveledRect(ms, baseX, baseY, width, height, 4, 0xEE0A0A10);
        AbstractGui.fill(ms, baseX, baseY, baseX + width, baseY + 1, hasLlp ? 0xFFFFD400 : 0xFFA5ABB4);

        ms.pushPose();
        ms.translate(baseX + padX, baseY + 3.5f, 0);
        ms.scale(headerScale, headerScale, 1f);
        font.draw(ms, headerComp, 0, 0, 0xFFAAAAAA);
        ms.popPose();

        int curY = baseY + 12;

        if (hasLlp) {
            HudRenderUtils.drawLlpCircle(ms, font, baseX + padX, curY, iconSize, 0xFFFFD400, 0xFF0A0A12);
            ms.pushPose();
            ms.translate(baseX + padX + iconSize + iconGap, curY + 1.0f, 0);
            ms.scale(rowScale, rowScale, 1f);
            font.draw(ms, llpComp, 0, 0, 0xFFFFD400);
            ms.popPose();
            curY += 13;
        }

        if (hasWarn) {
            HudRenderUtils.drawWarningTriangle(ms, baseX + padX, curY + 1, iconSize, 7, 0xFFA5ABB4);
            ms.pushPose();
            ms.translate(baseX + padX + iconSize + iconGap, curY + 1.0f, 0);
            ms.scale(rowScale, rowScale, 1f);
            font.draw(ms, warnComp, 0, 0, 0xFFFFFFFF);
            ms.popPose();
        }

        ms.popPose();
    }
}