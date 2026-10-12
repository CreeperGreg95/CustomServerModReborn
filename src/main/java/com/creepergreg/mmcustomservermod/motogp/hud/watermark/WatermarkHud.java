package com.creepergreg.mmcustomservermod.motogp.hud.watermark;

import com.creepergreg.mmcustomservermod.motogp.hud.IHudComponent;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudAnimationController;
import com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.ResourceLocation;

public class WatermarkHud implements IHudComponent {

    private static final ResourceLocation LOGO_WATERMARK = new ResourceLocation("minecraftmodde", "textures/gui/watermark.png");
    private final int width = 48;
    private final int height = 12;

    @Override
    public boolean isVisible() {
        return ClientRaceData.hudVisible || HudAnimationController.getWatermarkAlpha() > 0.01f;
    }

    @Override
    public void render(MatrixStack ms, Minecraft mc, FontRenderer font, float partialTicks) {
        float alpha = HudAnimationController.getWatermarkAlpha();
        if (alpha <= 0.01f) return;

        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        int x  = sw - width  - 14;
        int y  = sh - height - 12;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.color4f(1f, 1f, 1f, alpha);
        mc.getTextureManager().bind(LOGO_WATERMARK);
        RenderSystem.texParameter(3553, 10241, 9729);
        RenderSystem.texParameter(3553, 10240, 9729);
        AbstractGui.blit(ms, x, y, 0, 0, width, height, width, height);
        RenderSystem.color4f(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }
}