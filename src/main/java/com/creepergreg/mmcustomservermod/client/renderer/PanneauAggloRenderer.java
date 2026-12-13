package com.creepergreg.mmcustomservermod.client.renderer;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import com.creepergreg.mmcustomservermod.block.PanneauAggloBlock;
import com.creepergreg.mmcustomservermod.tileentity.PanneauAggloTileEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.util.Direction;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3f;

public class PanneauAggloRenderer extends TileEntityRenderer<PanneauAggloTileEntity> {

    public PanneauAggloRenderer(TileEntityRendererDispatcher rendererDispatcherIn) {
        super(rendererDispatcherIn);
    }

    @Override
    public void render(PanneauAggloTileEntity te, float partialTicks, MatrixStack matrixStack, IRenderTypeBuffer buffer, int combinedLight, int combinedOverlay) {
        Direction dir = te.getBlockState().getValue(PanneauAggloBlock.FACING);

        matrixStack.pushPose();
        matrixStack.translate(0.5D, 0.0D, 0.5D);
        matrixStack.mulPose(Vector3f.YP.rotationDegrees(-dir.toYRot()));

        float poleH = te.getPoleHeight();

        // 1. Mât métallique
        drawColoredBox(matrixStack, buffer, -0.04F, 0.0F, -0.04F, 0.04F, poleH + 0.45F, 0.04F, 185, 190, 195, combinedLight);

        // Positionnement du panneau
        matrixStack.translate(0.0D, poleH + 0.35D, 0.05D);

        float width = 1.45F;
        float height = 0.50F;
        float halfW = width / 2.0F;
        float halfH = height / 2.0F;
        float depth = 0.025F;

        // 2. Caisson arrière aluminium
        drawColoredBox(matrixStack, buffer, -halfW, -halfH, -depth, halfW, halfH, 0.0F, 195, 200, 205, combinedLight);

        // 3. Cadre rouge officiel
        drawColoredQuad(matrixStack, buffer, -halfW, -halfH, halfW, halfH, 0.001F, 220, 25, 25, combinedLight);

        // Fond blanc intérieur
        float borderThickness = 0.04F;
        drawColoredQuad(matrixStack, buffer, -halfW + borderThickness, -halfH + borderThickness, halfW - borderThickness, halfH - borderThickness, 0.002F, 245, 245, 245, combinedLight);

        FontRenderer font = Minecraft.getInstance().font;

        // 4. Cartouche Supérieur (Auto-élargi)
        if (te.isShowCartouche() && !te.getCartoucheText().trim().isEmpty() && te.getCartoucheType() != 6) {
            String cText = te.getCartoucheText().trim();
            float cartTextPx = font.width(cText);
            float cW = Math.max(0.44F, (cartTextPx * 0.012F) + 0.12F);
            float cH = 0.18F;
            float cY = halfH + (cH / 2.0F) + 0.015F;
            int[] rgb = getCartoucheRGB(te.getCartoucheType());

            drawColoredBox(matrixStack, buffer, -cW / 2.0F, cY - cH / 2.0F, -depth, cW / 2.0F, cY + cH / 2.0F, 0.0F, 195, 200, 205, combinedLight);
            drawColoredQuad(matrixStack, buffer, -cW / 2.0F, cY - cH / 2.0F, cW / 2.0F, cY + cH / 2.0F, 0.002F, rgb[0], rgb[1], rgb[2], combinedLight);

            // Texte Cartouche
            matrixStack.pushPose();
            matrixStack.translate(0.0D, cY, 0.008D);
            matrixStack.scale(0.012F, -0.012F, 0.012F);
            int cartTextColor = (te.getCartoucheType() == 0 || te.getCartoucheType() == 5) ? 0xFF000000 : 0xFFFFFFFF;
            font.drawInBatch(cText, -cartTextPx / 2.0F, -3.5F, cartTextColor, false, matrixStack.last().pose(), buffer, false, 0, combinedLight);
            matrixStack.popPose();
        }

        // 5. Textes du Panneau
        matrixStack.pushPose();
        matrixStack.translate(0.0D, 0.0D, 0.008D);

        String main = te.getMainText().length() > 30 ? te.getMainText().substring(0, 30) : te.getMainText();
        String sub = te.getSubText().length() > 30 ? te.getSubText().substring(0, 30) : te.getSubText();

        float baseScale = 0.0135F;
        float maxAvailableWidth = 86.0F;

        float mainTextW = font.width(main);
        float scaleMultiplier = (mainTextW > maxAvailableWidth) ? (maxAvailableWidth / mainTextW) : 1.0F;

        // Texte Principal
        matrixStack.pushPose();
        matrixStack.scale(baseScale * scaleMultiplier, -baseScale * scaleMultiplier, baseScale);

        float yPos;
        if (sub.isEmpty()) {
            yPos = -4.0F;
        } else {
            yPos = (scaleMultiplier < 0.9F) ? -13.0F : -10.5F;
        }
        font.drawInBatch(main.toUpperCase(), -mainTextW / 2.0F, yPos, 0xFF111111, false, matrixStack.last().pose(), buffer, false, 0, combinedLight);
        matrixStack.popPose();

        // Sous-texte
        if (!sub.isEmpty()) {
            float subTextW = font.width(sub);
            float subScaleMult = (subTextW > (maxAvailableWidth / 0.65F)) ? ((maxAvailableWidth / 0.65F) / subTextW) : 1.0F;

            matrixStack.pushPose();
            matrixStack.scale(baseScale * 0.65F * subScaleMult, -baseScale * 0.65F * subScaleMult, baseScale);
            font.drawInBatch(sub, -subTextW / 2.0F, 5.5F, 0xFF222222, false, matrixStack.last().pose(), buffer, false, 0, combinedLight);
            matrixStack.popPose();
        }
        matrixStack.popPose();

        // 6. Barre rouge diagonale (EB20 Sortie) - Tracée avec découpe exacte aux bords du panneau
        if (te.isExit()) {
            matrixStack.pushPose();
            matrixStack.translate(0.0D, 0.0D, 0.012D);

            float dy = 0.038F; // Épaisseur verticale
            float dx = dy * (width / height); // Épaisseur horizontale projetée

            Matrix4f matrix = matrixStack.last().pose();
            IVertexBuilder builder = buffer.getBuffer(RenderType.leash());

            // 4 sommets calculés pour rester strictement sur le pourtour du panneau
            float x1 = -halfW;
            float y1 = -halfH + dy;

            float x2 = -halfW + dx;
            float y2 = -halfH;

            float x3 = halfW;
            float y3 = halfH - dy;

            float x4 = halfW - dx;
            float y4 = halfH;

            builder.vertex(matrix, x1, y1, 0.0F).color(220, 25, 25, 255).uv2(combinedLight).endVertex();
            builder.vertex(matrix, x2, y2, 0.0F).color(220, 25, 25, 255).uv2(combinedLight).endVertex();
            builder.vertex(matrix, x3, y3, 0.0F).color(220, 25, 25, 255).uv2(combinedLight).endVertex();
            builder.vertex(matrix, x4, y4, 0.0F).color(220, 25, 25, 255).uv2(combinedLight).endVertex();

            matrixStack.popPose();
        }

        matrixStack.popPose();
    }

    private int[] getCartoucheRGB(int type) {
        switch (type) {
            case 1: // N - Rouge (Nationale)
            case 2: // A - Rouge (Autoroute)
                return new int[]{215, 30, 30};
            case 3: // E - Vert (Européenne)
                return new int[]{0, 150, 70};
            case 4: // M - Bleu clair (Métropolitaine)
                return new int[]{0, 175, 235};
            case 5: // C - Blanc (Communale)
                return new int[]{240, 240, 240};
            case 0: // D - Jaune (Départementale)
            default:
                return new int[]{255, 205, 0};
        }
    }

    private void drawColoredQuad(MatrixStack matrixStack, IRenderTypeBuffer buffer, float minX, float minY, float maxX, float maxY, float z, int r, int g, int b, int light) {
        Matrix4f matrix = matrixStack.last().pose();
        IVertexBuilder builder = buffer.getBuffer(RenderType.leash());
        builder.vertex(matrix, minX, minY, z).color(r, g, b, 255).uv2(light).endVertex();
        builder.vertex(matrix, maxX, minY, z).color(r, g, b, 255).uv2(light).endVertex();
        builder.vertex(matrix, maxX, maxY, z).color(r, g, b, 255).uv2(light).endVertex();
        builder.vertex(matrix, minX, maxY, z).color(r, g, b, 255).uv2(light).endVertex();
    }

    private void drawColoredBox(MatrixStack matrixStack, IRenderTypeBuffer buffer, float x1, float y1, float z1, float x2, float y2, float z2, int r, int g, int b, int light) {
        Matrix4f matrix = matrixStack.last().pose();
        IVertexBuilder builder = buffer.getBuffer(RenderType.leash());

        // Face avant (Z+)
        builder.vertex(matrix, x1, y1, z2).color(r, g, b, 255).uv2(light).endVertex();
        builder.vertex(matrix, x2, y1, z2).color(r, g, b, 255).uv2(light).endVertex();
        builder.vertex(matrix, x2, y2, z2).color(r, g, b, 255).uv2(light).endVertex();
        builder.vertex(matrix, x1, y2, z2).color(r, g, b, 255).uv2(light).endVertex();

        // Face arrière (Z-)
        builder.vertex(matrix, x2, y1, z1).color(r, g, b, 255).uv2(light).endVertex();
        builder.vertex(matrix, x1, y1, z1).color(r, g, b, 255).uv2(light).endVertex();
        builder.vertex(matrix, x1, y2, z1).color(r, g, b, 255).uv2(light).endVertex();
        builder.vertex(matrix, x2, y2, z1).color(r, g, b, 255).uv2(light).endVertex();

        // Face gauche (X-)
        builder.vertex(matrix, x1, y1, z1).color(r, g, b, 255).uv2(light).endVertex();
        builder.vertex(matrix, x1, y1, z2).color(r, g, b, 255).uv2(light).endVertex();
        builder.vertex(matrix, x1, y2, z2).color(r, g, b, 255).uv2(light).endVertex();
        builder.vertex(matrix, x1, y2, z1).color(r, g, b, 255).uv2(light).endVertex();

        // Face droite (X+)
        builder.vertex(matrix, x2, y1, z2).color(r, g, b, 255).uv2(light).endVertex();
        builder.vertex(matrix, x2, y1, z1).color(r, g, b, 255).uv2(light).endVertex();
        builder.vertex(matrix, x2, y2, z1).color(r, g, b, 255).uv2(light).endVertex();
        builder.vertex(matrix, x2, y2, z2).color(r, g, b, 255).uv2(light).endVertex();

        // Face haut (Y+)
        builder.vertex(matrix, x1, y2, z2).color(r, g, b, 255).uv2(light).endVertex();
        builder.vertex(matrix, x2, y2, z2).color(r, g, b, 255).uv2(light).endVertex();
        builder.vertex(matrix, x2, y2, z1).color(r, g, b, 255).uv2(light).endVertex();
        builder.vertex(matrix, x1, y2, z1).color(r, g, b, 255).uv2(light).endVertex();

        // Face bas (Y-)
        builder.vertex(matrix, x1, y1, z1).color(r, g, b, 255).uv2(light).endVertex();
        builder.vertex(matrix, x2, y1, z1).color(r, g, b, 255).uv2(light).endVertex();
        builder.vertex(matrix, x2, y1, z2).color(r, g, b, 255).uv2(light).endVertex();
        builder.vertex(matrix, x1, y1, z2).color(r, g, b, 255).uv2(light).endVertex();
    }
    @Override
    public boolean shouldRenderOffScreen(PanneauAggloTileEntity tile) { return true; }
}