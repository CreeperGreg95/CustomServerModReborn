package com.creepergreg.mmcustomservermod.client.renderer;

import com.creepergreg.mmcustomservermod.tileentity.PanneauDirectionTileEntity;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Matrix3f;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3f;

public class PanneauDirectionRenderer extends TileEntityRenderer<PanneauDirectionTileEntity> {

    // ── Textures avec Flèches intégrées ───────────────────────────────────────
    private static final ResourceLocation TEX_VERTE            = new ResourceLocation("minecraftmodde", "textures/entity/panneau_vert.png");
    private static final ResourceLocation TEX_BLANCHE          = new ResourceLocation("minecraftmodde", "textures/entity/panneau_blanc.png");
    private static final ResourceLocation TEX_BLEUE            = new ResourceLocation("minecraftmodde", "textures/entity/panneau_bleu.png");

    // ── Textures Rectangulaires (Sans Flèche) ────────────────────────────────
    private static final ResourceLocation TEX_RECT_VERTE       = new ResourceLocation("minecraftmodde", "textures/entity/panneau_rect_vert.png");
    private static final ResourceLocation TEX_RECT_BLANCHE     = new ResourceLocation("minecraftmodde", "textures/entity/panneau_rect_blanc.png");
    private static final ResourceLocation TEX_RECT_BLEUE       = new ResourceLocation("minecraftmodde", "textures/entity/panneau_rect_bleu.png");

    // ── Textures Décoratives (Flèches individuelles) ─────────────────────────
    private static final ResourceLocation TEX_FLECHE_BLANCHE   = new ResourceLocation("minecraftmodde", "textures/entity/fleche_blanche.png");
    private static final ResourceLocation TEX_FLECHE_NOIRE     = new ResourceLocation("minecraftmodde", "textures/entity/fleche_noire.png");

    // ── Textures 1 Ligne avec Logo Autoroute ────────────────────────────────
    private static final ResourceLocation TEX_AUTOROUTE_GAUCHE = new ResourceLocation("minecraftmodde", "textures/entity/panneau_autoroute_gauche.png");
    private static final ResourceLocation TEX_AUTOROUTE_DROITE = new ResourceLocation("minecraftmodde", "textures/entity/panneau_autoroute_droite.png");

    // ── Cartouches & Poteau ──────────────────────────────────────────────────
    private static final ResourceLocation CART_JAUNE           = new ResourceLocation("minecraftmodde", "textures/entity/cartouche_jaune.png");
    private static final ResourceLocation CART_ROUGE           = new ResourceLocation("minecraftmodde", "textures/entity/cartouche_rouge.png");
    private static final ResourceLocation CART_BLANC           = new ResourceLocation("minecraftmodde", "textures/entity/cartouche_blanc.png");
    private static final ResourceLocation CART_VERT            = new ResourceLocation("minecraftmodde", "textures/entity/cartouche_vert.png");

    private static final ResourceLocation TEX_POTEAU           = new ResourceLocation("minecraftmodde", "textures/blocks/poteau_metal.png");

    private static final int FULL_BRIGHT = 15728880;

    public PanneauDirectionRenderer(TileEntityRendererDispatcher dispatcher) {
        super(dispatcher);
    }

    @Override
    public boolean shouldRenderOffScreen(PanneauDirectionTileEntity te) {
        return true;
    }

    @Override
    public void render(PanneauDirectionTileEntity tile, float partialTicks, MatrixStack matrixStack,
                       IRenderTypeBuffer buffer, int combinedLight, int combinedOverlay) {

        int   poleHeight  = Math.max(1, tile.getPoleHeight());
        float signYOffset = (poleHeight - 1);

        // ── 1. Mât 3D au sol ────────────────────────────────────────────────
        matrixStack.pushPose();
        matrixStack.translate(0.5D, 0.0D, 0.5D);
        matrixStack.mulPose(Vector3f.YP.rotationDegrees(-tile.getRotationYaw()));

        IVertexBuilder poleBuilder = buffer.getBuffer(RenderType.entitySolid(TEX_POTEAU));
        renderBox(matrixStack, poleBuilder, -0.0625F, 0.0F, -0.0625F, 0.0625F, 0.5F + signYOffset, 0.0625F, combinedLight);
        matrixStack.popPose();

        // ── 2. Panneau + Bague ──────────────────────────────────────────────
        matrixStack.pushPose();
        matrixStack.translate(0.5D, 0.5D + signYOffset, 0.5D);
        matrixStack.mulPose(Vector3f.YP.rotationDegrees(-tile.getRotationYaw()));

        Matrix4f matrix = matrixStack.last().pose();
        Matrix3f normal = matrixStack.last().normal();

        renderBox(matrixStack, poleBuilder, -0.09F, -0.08F, -0.09F, 0.09F, 0.08F, 0.09F, combinedLight);

        int lines = Math.min(3, Math.max(1, tile.getLineCount()));
        float halfW = 0.85F;
        float halfH = (lines == 1) ? 0.22F : ((lines == 2) ? 0.32F : 0.42F);

        ResourceLocation signTex;
        float u0 = 0.0F;
        float u1 = 1.0F;

        if (tile.getArrowDirection() == 0) {
            if (tile.getBgType() == 2) {
                if (lines == 1 && tile.getIconType() == 1) {
                    signTex = TEX_AUTOROUTE_DROITE;
                } else if (lines == 1 && tile.getIconType() == 2) {
                    signTex = TEX_AUTOROUTE_GAUCHE;
                } else {
                    signTex = TEX_RECT_BLEUE;
                }
            } else if (tile.getBgType() == 1) {
                signTex = TEX_RECT_BLANCHE;
            } else {
                signTex = TEX_RECT_VERTE;
            }
        } else {
            if      (tile.getBgType() == 1) signTex = TEX_BLANCHE;
            else if (tile.getBgType() == 2) signTex = TEX_BLEUE;
            else                            signTex = TEX_VERTE;

            u0 = (tile.getArrowDirection() == 1) ? 1.0F : 0.0F;
            u1 = (tile.getArrowDirection() == 1) ? 0.0F : 1.0F;
        }

        float zFront = -0.115F;
        float zBack  = -0.105F;

        IVertexBuilder signBuilder = buffer.getBuffer(RenderType.entityCutout(signTex));
        drawFace(matrix, normal, signBuilder, -halfW, halfH, zFront,  halfW, halfH, zFront,  halfW, -halfH, zFront, -halfW, -halfH, zFront, 0, 0, -1, u0, 0F, u1, 1F, combinedLight);
        drawFace(matrix, normal, signBuilder,  halfW, halfH, zBack,  -halfW, halfH, zBack,  -halfW, -halfH, zBack,   halfW, -halfH, zBack,  0, 0,  1, u1, 0F, u0, 1F, combinedLight);

        // ── 2.1 Flèche intérieure (Face Avant UNIQUEMENT) ────────────────────
        if (tile.getArrowDirection() == 0 && tile.getCustomArrowType() > 0) {
            ResourceLocation arrowTex = (tile.getBgType() == 1) ? TEX_FLECHE_NOIRE : TEX_FLECHE_BLANCHE;
            IVertexBuilder arrowBuilder = buffer.getBuffer(RenderType.entityCutout(arrowTex));

            float arrowCenterX = (tile.getCustomArrowType() == 1) ? 0.63F : -0.63F;
            float arrowCenterY = 0.02F;
            float arrowSize = (lines == 1) ? 0.11F : ((lines == 2) ? 0.14F : 0.16F);

            matrixStack.pushPose();
            matrixStack.translate(arrowCenterX, arrowCenterY, zFront - 0.001D);
            matrixStack.mulPose(Vector3f.ZP.rotationDegrees(-tile.getCustomArrowAngle()));
            Matrix4f fMat = matrixStack.last().pose();
            Matrix3f fNorm = matrixStack.last().normal();

            drawFace(fMat, fNorm, arrowBuilder,
                    -arrowSize,  arrowSize, 0,
                    arrowSize,  arrowSize, 0,
                    arrowSize, -arrowSize, 0,
                    -arrowSize, -arrowSize, 0,
                    0, 0, -1, 0.0F, 0.0F, 1.0F, 1.0F, combinedLight);
            matrixStack.popPose();
        }

        // ── 3. Cartouche ────────────────────────────────────────────────────
        if (tile.getCartoucheType() > 0) {
            ResourceLocation cartTex = CART_JAUNE;
            if      (tile.getCartoucheType() == 2) cartTex = CART_ROUGE;
            else if (tile.getCartoucheType() == 3) cartTex = CART_BLANC;
            else if (tile.getCartoucheType() == 4) cartTex = CART_VERT;

            String cText = tile.getCartoucheText();
            if (cText == null || cText.trim().isEmpty()) cText = "A 13";

            FontRenderer font = Minecraft.getInstance().font;
            float textPixelWidth = font.width(cText);

            float cHeight = 0.11F;
            float cBottom;

            if (tile.getArrowDirection() == 0) {
                if (tile.getBgType() == 2) {
                    if (lines == 1)      cBottom = halfH - 0.04F;
                    else if (lines == 2) cBottom = halfH - 0.055F;
                    else                 cBottom = halfH - 0.07F;
                } else if (tile.getBgType() == 1) {
                    if (lines == 1)      cBottom = halfH - 0.09F;
                    else if (lines == 2) cBottom = halfH - 0.14F;
                    else                 cBottom = halfH - 0.19F;
                } else {
                    if (lines == 1)      cBottom = halfH - 0.09F;
                    else if (lines == 2) cBottom = halfH - 0.14F;
                    else                 cBottom = halfH - 0.18F;
                }
            } else {
                if (lines == 1)      cBottom = halfH - 0.08F;
                else if (lines == 2) cBottom = halfH - 0.12F;
                else                 cBottom = halfH - 0.18F;
            }
            float cTop = cBottom + cHeight;

            float cHalfW   = Math.max(0.12F, (textPixelWidth * 0.0075F / 2.0F) + 0.035F);
            float cCenterX = 0.0F;

            IVertexBuilder cartBuilder = buffer.getBuffer(RenderType.entityCutout(cartTex));
            drawFace(matrix, normal, cartBuilder,
                    cCenterX - cHalfW, cTop,    zFront - 0.002F,
                    cCenterX + cHalfW, cTop,    zFront - 0.002F,
                    cCenterX + cHalfW, cBottom, zFront - 0.002F,
                    cCenterX - cHalfW, cBottom, zFront - 0.002F,
                    0, 0, -1, 0F, 0F, 1F, 1F, combinedLight);
            drawFace(matrix, normal, cartBuilder,
                    cCenterX + cHalfW, cTop,    zBack + 0.002F,
                    cCenterX - cHalfW, cTop,    zBack + 0.002F,
                    cCenterX - cHalfW, cBottom, zBack + 0.002F,
                    cCenterX + cHalfW, cBottom, zBack + 0.002F,
                    0, 0,  1, 1F, 0F, 0F, 1F, combinedLight);

            matrixStack.pushPose();
            matrixStack.translate(cCenterX, (cBottom + cTop) / 2.0D, zFront - 0.015D);
            matrixStack.mulPose(Vector3f.YP.rotationDegrees(180.0F));
            float cScale = 0.0075F;
            matrixStack.scale(cScale, -cScale, cScale);

            int cColor = (tile.getCartoucheType() == 2 || tile.getCartoucheType() == 4) ? 0xFFFFFFFF : 0xFF000000;
            font.drawInBatch(cText, -textPixelWidth / 2.0F, -3.5F, cColor, false, matrixStack.last().pose(), buffer, false, 0, FULL_BRIGHT);
            matrixStack.popPose();
        }

        // ── 4. Textes de Destination ─────────────────────────────────────────
        matrixStack.pushPose();
        matrixStack.translate(0.0D, 0.0D, zFront - 0.015D);
        matrixStack.mulPose(Vector3f.YP.rotationDegrees(180.0F));
        float textScale = 0.0095F;
        matrixStack.scale(textScale, -textScale, textScale);

        FontRenderer font = Minecraft.getInstance().font;
        int textColor = (tile.getBgType() == 1) ? 0xFF111111 : 0xFFFFFFFF;

        int[] yOffsets = (lines == 1) ? new int[]{-4} : ((lines == 2) ? new int[]{-10, 3} : new int[]{-16, -3, 10});

        float textX = -76.0F;

        if (tile.getArrowDirection() == 0 && tile.getCustomArrowType() == 1) {
            textX = -38.0F;
        } else if (tile.getBgType() == 2 && tile.getArrowDirection() == 0 && lines == 1 && tile.getIconType() == 1) {
            textX = -38.0F;
        }

        for (int i = 0; i < lines; i++) {
            String text = tile.getLine(i);
            if (text == null || text.trim().isEmpty()) {
                if (i == 0) text = "CAEN";
                else continue;
            }

            // 🟢 Limitation stricte à 21 caractères max à l'affichage
            if (text.length() > 21) {
                text = text.substring(0, 21);
            }

            text = tile.isPointOfInterest() ? "§o" + text : text.toUpperCase();

            font.drawInBatch(text, textX, yOffsets[i], textColor, false, matrixStack.last().pose(), buffer, false, 0, FULL_BRIGHT);
        }

        matrixStack.popPose();
        matrixStack.popPose();
    }

    private void renderBox(MatrixStack matrixStack, IVertexBuilder b,
                           float minX, float minY, float minZ,
                           float maxX, float maxY, float maxZ, int light) {
        Matrix4f m = matrixStack.last().pose();
        Matrix3f n = matrixStack.last().normal();

        drawFace(m, n, b, minX, maxY, minZ, maxX, maxY, minZ, maxX, minY, minZ, minX, minY, minZ, 0, 0, -1, 0F, 0F, 1F, 1F, light);
        drawFace(m, n, b, maxX, maxY, maxZ, minX, maxY, maxZ, minX, minY, maxZ, maxX, minY, maxZ, 0, 0, 1, 0F, 0F, 1F, 1F, light);
        drawFace(m, n, b, minX, maxY, maxZ, minX, maxY, minZ, minX, minY, minZ, minX, minY, maxZ, -1, 0, 0, 0F, 0F, 1F, 1F, light);
        drawFace(m, n, b, maxX, maxY, minZ, maxX, maxY, maxZ, maxX, minY, maxZ, maxX, minY, minZ, 1, 0, 0, 0F, 0F, 1F, 1F, light);
        drawFace(m, n, b, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, minX, maxY, minZ, 0, 1, 0, 0F, 0F, 1F, 1F, light);
        drawFace(m, n, b, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ, 0, -1, 0, 0F, 0F, 1F, 1F, light);
    }

    private void drawFace(Matrix4f m, Matrix3f n, IVertexBuilder b,
                          float x0, float y0, float z0,
                          float x1, float y1, float z1,
                          float x2, float y2, float z2,
                          float x3, float y3, float z3,
                          float nx, float ny, float nz,
                          float u0, float v0, float u1, float v1, int light) {
        b.vertex(m, x0, y0, z0).color(255, 255, 255, 255).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        b.vertex(m, x1, y1, z1).color(255, 255, 255, 255).uv(u1, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        b.vertex(m, x2, y2, z2).color(255, 255, 255, 255).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
        b.vertex(m, x3, y3, z3).color(255, 255, 255, 255).uv(u0, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
    }
}