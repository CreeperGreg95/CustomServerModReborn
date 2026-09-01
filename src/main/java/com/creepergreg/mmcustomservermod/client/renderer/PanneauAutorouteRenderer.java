package com.creepergreg.mmcustomservermod.client.renderer;

import com.creepergreg.mmcustomservermod.block.PanneauAutorouteBlock;
import com.creepergreg.mmcustomservermod.tileentity.PanneauAutorouteTileEntity;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.util.Direction;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3f;

public class PanneauAutorouteRenderer extends TileEntityRenderer<PanneauAutorouteTileEntity> {

    public PanneauAutorouteRenderer(TileEntityRendererDispatcher dispatcher) {
        super(dispatcher);
    }

    @Override
    public void render(PanneauAutorouteTileEntity te, float pt, MatrixStack ms, IRenderTypeBuffer buffer, int light, int overlay) {
        Direction facing = te.getBlockState().getValue(PanneauAutorouteBlock.FACING);
        FontRenderer font = Minecraft.getInstance().font;

        ms.pushPose();
        ms.translate(0.5D, 0.5D, 0.5D);

        float yRot = facing.toYRot();
        ms.mulPose(Vector3f.YP.rotationDegrees(180.0F - yRot));

        ms.translate(0.0D, 1.0D, 0.44D);
        ms.mulPose(Vector3f.ZP.rotationDegrees(180.0F));

        float scale = 0.02F;
        ms.scale(scale, scale, scale);

        int nbV = te.getNbVoies();
        int lV = te.getLargeurVoie();
        float largeurTotale = te.getBauGauche() + (nbV * lV) + te.getBauDroite();
        float offsetCentreX = -((largeurTotale / 2.0f) - 0.5f) * (1.0f / scale);

        float availableWidth = (largeurTotale * (1.0f / scale)) - 8f;

        String labelDest1 = truncate(font, te.getDest1(), 2.0f, availableWidth);
        String labelDest2 = truncate(font, te.getDest2(), 1.6f, availableWidth);
        String labelDest3 = truncate(font, te.getDest3(), 1.6f, availableWidth);
        String labelCartouche = truncate(font, te.getCartouche(), 1.4f, availableWidth);

        draw(ms, buffer, font, labelDest1, offsetCentreX, -25, 2.0f, 0xFFFFFF);
        draw(ms, buffer, font, labelDest2, offsetCentreX, -5,  1.6f, 0xFFFFFF);
        draw(ms, buffer, font, labelDest3, offsetCentreX, 15,  1.6f, 0xFFFFFF);

        if (!te.getCartouche().isEmpty()) {
            drawCartouche(ms, buffer, font, labelCartouche, offsetCentreX, -55, 1.4f);
        }

        for (int i = 0; i < nbV; i++) {
            float posFleche = te.getBauGauche() + (i * lV) + (lV / 2.0f);
            float xFleche = -(posFleche - 0.5f) * (1.0f / scale);
            draw(ms, buffer, font, "↓", xFleche, 45, 3.0f, 0xFFFFFF);
        }

        ms.popPose();
    }

    /**
     * Tronque le texte pour qu'il tienne dans availableWidth à l'échelle donnée.
     * Ajoute "..." si le texte a été coupé.
     */
    private String truncate(FontRenderer font, String txt, float scale, float availableWidth) {
        if (txt == null || txt.isEmpty()) return txt;
        String upper = txt.toUpperCase();
        if (font.width(upper) * scale <= availableWidth) return upper;

        String ellipsis = "...";
        float maxWidth = availableWidth / scale;

        // On retire des caractères un par un jusqu'à ce que ça rentre
        String truncated = upper;
        while (!truncated.isEmpty() && font.width(truncated + ellipsis) > maxWidth) {
            truncated = truncated.substring(0, truncated.length() - 1);
        }
        return truncated + ellipsis;
    }

    private void draw(MatrixStack ms, IRenderTypeBuffer buf, FontRenderer font,
                      String txt, float x, float y, float s, int col) {
        if (txt == null || txt.isEmpty()) return;
        ms.pushPose();
        ms.translate(x, y, 0);
        ms.scale(s, s, 1.0f);
        font.drawInBatch(txt, -font.width(txt) / 2f, 0, col, false, ms.last().pose(), buf, false, 0, 0xF000F0);
        ms.popPose();
    }

    private void drawCartouche(MatrixStack ms, IRenderTypeBuffer buf, FontRenderer font, String txt, float x, float y, float s) {
        if (txt == null || txt.isEmpty()) return;

        ms.pushPose();
        ms.translate(x, y, -0.01D);
        ms.scale(s, s, 1.0F);

        float textWidth = font.width(txt.toUpperCase());
        float textHeight = 8.0F;
        float padding = 2.0F;

        float x1 = -textWidth / 2f - padding;
        float x2 = textWidth / 2f + padding;
        float y1 = -padding;
        float y2 = textHeight + padding;

        int r = 255, g = 0, b = 0;
        char firstChar = txt.toUpperCase().charAt(0);
        if (firstChar == 'E') { r = 0; g = 128; b = 0; }

        IVertexBuilder builder = buf.getBuffer(RenderType.lightning());
        Matrix4f matrix = ms.last().pose();

        builder.vertex(matrix, x1, y2, 0.0F).color(r, g, b, 255).endVertex();
        builder.vertex(matrix, x2, y2, 0.0F).color(r, g, b, 255).endVertex();
        builder.vertex(matrix, x2, y1, 0.0F).color(r, g, b, 255).endVertex();
        builder.vertex(matrix, x1, y1, 0.0F).color(r, g, b, 255).endVertex();

        font.drawInBatch(
                txt.toUpperCase(),
                -textWidth / 2f,
                0,
                0xFFFFFFFF,
                false,
                matrix,
                buf,
                false,
                0,
                0xF000F0
        );

        ms.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(PanneauAutorouteTileEntity te) {
        return true;
    }
}