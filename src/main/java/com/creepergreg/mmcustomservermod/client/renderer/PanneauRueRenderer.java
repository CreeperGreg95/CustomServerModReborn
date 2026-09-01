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

    // Réduit pour ne pas toucher les bordures blanches verticales
    // 70 est une valeur sûre pour laisser une petite marge interne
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

        // On pousse le texte vers le bas (0.15D) pour qu'il ne flotte plus au dessus
        // On ajuste le Z (0.438D) pour qu'il soit juste collé à la surface
        ms.translate(0.0D, -0.18D, 0.438D);
        ms.mulPose(Vector3f.ZP.rotationDegrees(180F));

        // On réduit un peu le scale de base pour avoir plus de précision
        float baseScale = 0.010F;
        ms.scale(baseScale, baseScale, baseScale);

        // 2. Rendu des lignes
        // Y -12 = Haut du panneau / Y 4 = Bas du panneau
        renderScaledLine(ms, buffer, font, te.getCityName(), -12, 0.7f);
        renderScaledLine(ms, buffer, font, te.getRoadName(), 6, 1.1f);

        ms.popPose();
    }

    private void renderScaledLine(MatrixStack ms, IRenderTypeBuffer buffer, FontRenderer font, String text, float yOffset, float size) {
        if (text == null || text.isEmpty()) return;

        ms.pushPose();
        ms.translate(0, yOffset, 0);

        float textWidth = font.width(text);

        // Calcul du scale pour respecter MAX_WIDTH
        float scaleFactor;
        if (textWidth * size > MAX_WIDTH) {
            scaleFactor = MAX_WIDTH / textWidth; // On force la largeur max
        } else {
            scaleFactor = size; // On garde la taille désirée si c'est assez court
        }

        ms.scale(scaleFactor, scaleFactor, 1.0F);

        // Centrage horizontal parfait
        font.drawInBatch(
                text,
                -(textWidth / 2.0F),
                0,
                0xFFFFFF,
                false,
                ms.last().pose(),
                buffer,
                true,
                0,
                0xF000F0
        );

        ms.popPose();
    }
}