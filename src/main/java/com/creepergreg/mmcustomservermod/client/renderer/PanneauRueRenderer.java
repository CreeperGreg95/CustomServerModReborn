package com.creepergreg.mmcustomservermod.client.renderer;

import com.creepergreg.mmcustomservermod.block.PanneauRueBlock;
import com.creepergreg.mmcustomservermod.tileentity.PanneauRueTileEntity;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.util.Direction;
import net.minecraft.util.math.vector.Vector3f;

public class PanneauRueRenderer extends TileEntityRenderer<PanneauRueTileEntity> {

    private static final float MAX_WIDTH = 72.0F;

    public PanneauRueRenderer(TileEntityRendererDispatcher dispatcher) {
        super(dispatcher);
    }

    @Override
    public void render(PanneauRueTileEntity te, float partialTicks, MatrixStack ms,
                       IRenderTypeBuffer buffer, int combinedLight, int combinedOverlay) {

        Direction facing = te.getBlockState().getValue(PanneauRueBlock.FACING);
        FontRenderer font = Minecraft.getInstance().font;

        ms.pushPose();

        // 1. Positionnement global
        ms.translate(0.5D, 0.5D, 0.5D);
        float yRot = 0;
        switch (facing) {
            case NORTH: yRot = 0F;   break;
            case EAST:  yRot = 270F; break;
            case WEST:  yRot = 90F;  break;
            case SOUTH: yRot = 180F; break;
        }
        ms.mulPose(Vector3f.YP.rotationDegrees(yRot));

        // Ajustements de position
        ms.translate(0.0D, -0.18D, 0.437D); // 0.437D évite que le texte se confonde exactement avec la face du bloc
        ms.mulPose(Vector3f.ZP.rotationDegrees(180F));

        float baseScale = 0.010F;
        ms.scale(baseScale, baseScale, baseScale);

        // 2. Rendu des lignes
        renderScaledLine(ms, buffer, font, te.getCityName(), -12, 0.7f, combinedLight);
        renderScaledLine(ms, buffer, font, te.getRoadName(), 6, 1.1f, combinedLight);

        ms.popPose();
    }

    private void renderScaledLine(MatrixStack ms, IRenderTypeBuffer buffer, FontRenderer font, String text, float yOffset, float size, int combinedLight) {
        if (text == null || text.isEmpty()) return;

        ms.pushPose();
        ms.translate(0, yOffset, 0);

        float textWidth = font.width(text);

        float scaleFactor;
        if (textWidth * size > MAX_WIDTH) {
            scaleFactor = MAX_WIDTH / textWidth;
        } else {
            scaleFactor = size;
        }

        ms.scale(scaleFactor, scaleFactor, 1.0F);

        font.drawInBatch(
                text,
                -(textWidth / 2.0F),
                0,
                0xFFFFFF,
                false,                // Empêche de voir le texte à travers les murs
                ms.last().pose(),
                buffer,
                false,                // Doit être à false pour un affichage standard dans le monde
                0,
                combinedLight         // <-- On remet la vraie lumière pour que le texte ne soit pas noir/invisible
        );

        ms.popPose();
    }
    @Override
    public boolean shouldRenderOffScreen(PanneauRueTileEntity tile) { return true; }
}