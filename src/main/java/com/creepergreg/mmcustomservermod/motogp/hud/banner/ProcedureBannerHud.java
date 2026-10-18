package com.creepergreg.mmcustomservermod.motogp.hud.banner;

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
import net.minecraft.util.text.TextFormatting;

public class ProcedureBannerHud implements IHudComponent {

    private RacePhase lastPhase = RacePhase.IDLE;
    private long phaseChangeTime = 0L;

    @Override
    public boolean isVisible() {
        // Ne pas maintenir une annonce de pre-depart pendant un RED FLAG.
        boolean redFlag = ClientRaceData.activeFlag != null &&
                ClientRaceData.activeFlag.toUpperCase(java.util.Locale.ROOT).contains("RED");
        return ClientRaceData.hudVisible && !redFlag &&
                (ClientRaceData.phase == RacePhase.SIGHTING_LAP || ClientRaceData.phase == RacePhase.WARMUP_LAP);
    }

    @Override
    public void render(MatrixStack ms, Minecraft mc, FontRenderer font, float partialTicks) {
        if (!isVisible()) return;

        long now = System.currentTimeMillis();
        if (ClientRaceData.phase != lastPhase) {
            lastPhase = ClientRaceData.phase;
            phaseChangeTime = now;
        }

        String text = (ClientRaceData.phase == RacePhase.WARMUP_LAP) ? "WARM UP LAP" : "SIGHTING LAP";
        StringTextComponent textComp = new StringTextComponent(text);
        textComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION).withColor(TextFormatting.WHITE));

        int textWidth    = font.width(textComp);
        int bannerWidth  = textWidth + 30;
        int bannerHeight = 18;
        int bevel        = 5;

        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int bannerX     = (screenWidth - bannerWidth) / 2;

        // Slide-down depuis le haut
        long elapsed = now - phaseChangeTime;
        float slideDown = HudAnimationController.easeOutCubic(Math.min(1f, elapsed / 350.0f));
        int bannerY = (int)(-bannerHeight - 5 + ((15 + bannerHeight + 5) * slideDown));

        ms.pushPose();
        HudRenderUtils.drawBeveledRect(ms, bannerX, bannerY, bannerWidth, bannerHeight, bevel, 0xEE0B0B0E);
        AbstractGui.fill(ms, bannerX, bannerY + bannerHeight - 1, bannerX + bannerWidth - bevel, bannerY + bannerHeight, 0xFFE2001A);

        int textX = bannerX + (bannerWidth - textWidth) / 2;
        int textY = bannerY + (bannerHeight - font.lineHeight) / 2;
        font.draw(ms, textComp, textX, textY, 0xFFFFFF);
        ms.popPose();
    }
}