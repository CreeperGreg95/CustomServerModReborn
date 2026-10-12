package com.creepergreg.mmcustomservermod.motogp.client;

import com.creepergreg.mmcustomservermod.motogp.tileentity.FlagPanelTileEntity;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;

import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;

public class FlagPanelRenderer
        extends TileEntityRenderer<FlagPanelTileEntity> {

    private static final ResourceLocation TEX =
            new ResourceLocation("minecraft", "textures/block/white_wool.png");

    private static final int FULL_BRIGHT = 0xF000F0;

    public FlagPanelRenderer(TileEntityRendererDispatcher dispatcher) {
        super(dispatcher);
    }

    @Override
    public boolean shouldRenderOffScreen(FlagPanelTileEntity te) {
        return true;
    }

    @Override
    public void render(
            FlagPanelTileEntity te,
            float partialTicks,
            MatrixStack ms,
            IRenderTypeBuffer buffer,
            int combinedLight,
            int combinedOverlay) {

        if (te == null) return;

        // --------------------------------------------------------
        // HAUTEUR DU MÂT
        // --------------------------------------------------------

        float mast = Math.max(0.5f, Math.min(5.0f, te.getMastHeight()));

        // --------------------------------------------------------
        // COULEUR LED de base
        // --------------------------------------------------------

        int r = 255, g = 255, b = 255;
        boolean hasColor = true;

        switch (te.getFlagState()) {
            case GREEN_FLASHING:  r = 30;  g = 255; b = 60;  break;
            case YELLOW_FLASHING: r = 255; g = 220; b = 20;  break;
            case RED_FLASHING:    r = 255; g = 30;  b = 30;  break;
            case WHITE_FLASHING:  r = 255; g = 255; b = 255; break;
            case BLUE_FLASHING:   r = 40;  g = 100; b = 255; break;
            case OFF:
            default:
                hasColor = false;
                break;
        }

        // --------------------------------------------------------
        // CLIGNOTEMENT → atténue la LED, ne cache PAS la structure
        // --------------------------------------------------------

        // LED allumée ou très sombre (structure toujours visible)
        int ledR, ledG, ledB;
        if (hasColor && te.isBlinkOn()) {
            ledR = r;
            ledG = g;
            ledB = b;
        } else {
            // Éteint ou blink OFF → LED quasi noire
            ledR = hasColor ? r / 8 : 0;
            ledG = hasColor ? g / 8 : 0;
            ledB = hasColor ? b / 8 : 0;
        }

        // --------------------------------------------------------
        // ORIENTATION
        // --------------------------------------------------------

        Direction facing =
                te.getBlockState().getValue(
                        com.creepergreg.mmcustomservermod.motogp.blocks.FlagPanelBlock.FACING
                );

        ms.pushPose();

        float rotation;
        switch (facing) {
            case SOUTH: rotation = 180.0f; break;
            case WEST:  rotation = 90.0f;  break;
            case EAST:  rotation = -90.0f; break;
            case NORTH:
            default:    rotation = 0.0f;   break;
        }

        ms.translate(0.5D, 0.0D, 0.5D);
        ms.mulPose(net.minecraft.util.math.vector.Vector3f.YP.rotationDegrees(rotation));
        ms.translate(-0.5D, 0.0D, -0.5D);

        IVertexBuilder vb = buffer.getBuffer(RenderType.entitySolid(TEX));

        // --------------------------------------------------------
        // MÂT — fin, centré (comme Image 2)
        // --------------------------------------------------------

        drawBox(
                ms, vb,
                0.44f, 0.0f,  0.44f,
                0.56f, mast,  0.56f,
                18, 18, 18,
                combinedOverlay
        );

        // --------------------------------------------------------
        // BRAS EN L — part du sommet du mât vers le panneau
        // --------------------------------------------------------

        float armThick = 0.07f;
        float armTop   = mast + armThick;   // dessus du bras
        float armBot   = mast;              // dessous du bras = sommet du panneau

        // Bras horizontal (mât → centre panneau)
        drawBox(ms, vb,
                0.44f,  armBot, 0.46f,
                1.00f,  armTop, 0.54f,
                90, 90, 90,
                combinedOverlay);

        // Petit crochet vertical au bout du bras (fixation panneau)
        drawBox(ms, vb,
                0.94f,  armBot - 0.12f, 0.46f,
                1.06f,  armTop,         0.54f,
                80, 80, 80,
                combinedOverlay);

        // --------------------------------------------------------
        // PANNEAU — suspendu SOUS le bras
        // --------------------------------------------------------

        float pw   = 0.80f;
        float ph   = 0.80f;
        float pd   = 0.14f;

        float pMinX = 0.5f - pw / 2f + 0.5f;   // 0.60
        float pMaxX = 0.5f + pw / 2f + 0.5f;   // 1.40
        float pMaxY = armBot;                   // haut du panneau = dessous du bras
        float pMinY = pMaxY - ph;               // panneau pend vers le bas
        float pMinZ = 0.5f - pd / 2f;
        float pMaxZ = 0.5f + pd / 2f;

        // Cadre noir
        drawBox(ms, vb,
                pMinX, pMinY, pMinZ,
                pMaxX, pMaxY, pMaxZ,
                20, 20, 20,
                combinedOverlay);

        // --------------------------------------------------------
        // SURFACE LED
        // --------------------------------------------------------

        float border  = 0.055f;
        float ledMinX = pMinX + border;
        float ledMaxX = pMaxX - border;
        float ledMinY = pMinY + border;
        float ledMaxY = pMaxY - border;
        float ledMinZ = pMinZ - 0.008f;
        float ledMaxZ = pMinZ + 0.020f;

        int ledRb = Math.min(255, ledR + 15);
        int ledGb = Math.min(255, ledG + 15);
        int ledBb = Math.min(255, ledB + 15);

        drawBox(ms, vb,
                ledMinX, ledMinY, ledMinZ,
                ledMaxX, ledMaxY, ledMaxZ,
                ledRb, ledGb, ledBb,
                combinedOverlay);

        // Halo central
        drawBox(ms, vb,
                ledMinX + 0.04f, ledMinY + 0.04f, ledMinZ - 0.004f,
                ledMaxX - 0.04f, ledMaxY - 0.04f, ledMaxZ,
                Math.min(255, ledRb + 30),
                Math.min(255, ledGb + 30),
                Math.min(255, ledBb + 30),
                combinedOverlay);

        ms.popPose();
    }

    // ============================================================
    // CUBE — 6 faces toujours dessinées
    // ============================================================

    private void drawBox(
            MatrixStack ms, IVertexBuilder vb,
            float minX, float minY, float minZ,
            float maxX, float maxY, float maxZ,
            int r, int g, int b,
            int combinedOverlay) {

        // AVANT
        vertex(ms, vb, minX, minY, minZ, 0f, 1f,  0f,  0f, -1f, r, g, b, combinedOverlay);
        vertex(ms, vb, maxX, minY, minZ, 1f, 1f,  0f,  0f, -1f, r, g, b, combinedOverlay);
        vertex(ms, vb, maxX, maxY, minZ, 1f, 0f,  0f,  0f, -1f, r, g, b, combinedOverlay);
        vertex(ms, vb, minX, maxY, minZ, 0f, 0f,  0f,  0f, -1f, r, g, b, combinedOverlay);
        // ARRIÈRE
        vertex(ms, vb, maxX, minY, maxZ, 0f, 1f,  0f,  0f,  1f, r, g, b, combinedOverlay);
        vertex(ms, vb, minX, minY, maxZ, 1f, 1f,  0f,  0f,  1f, r, g, b, combinedOverlay);
        vertex(ms, vb, minX, maxY, maxZ, 1f, 0f,  0f,  0f,  1f, r, g, b, combinedOverlay);
        vertex(ms, vb, maxX, maxY, maxZ, 0f, 0f,  0f,  0f,  1f, r, g, b, combinedOverlay);
        // GAUCHE
        vertex(ms, vb, minX, minY, maxZ, 0f, 1f, -1f,  0f,  0f, r, g, b, combinedOverlay);
        vertex(ms, vb, minX, minY, minZ, 1f, 1f, -1f,  0f,  0f, r, g, b, combinedOverlay);
        vertex(ms, vb, minX, maxY, minZ, 1f, 0f, -1f,  0f,  0f, r, g, b, combinedOverlay);
        vertex(ms, vb, minX, maxY, maxZ, 0f, 0f, -1f,  0f,  0f, r, g, b, combinedOverlay);
        // DROITE
        vertex(ms, vb, maxX, minY, minZ, 0f, 1f,  1f,  0f,  0f, r, g, b, combinedOverlay);
        vertex(ms, vb, maxX, minY, maxZ, 1f, 1f,  1f,  0f,  0f, r, g, b, combinedOverlay);
        vertex(ms, vb, maxX, maxY, maxZ, 1f, 0f,  1f,  0f,  0f, r, g, b, combinedOverlay);
        vertex(ms, vb, maxX, maxY, minZ, 0f, 0f,  1f,  0f,  0f, r, g, b, combinedOverlay);
        // DESSOUS
        vertex(ms, vb, minX, minY, maxZ, 0f, 0f,  0f, -1f,  0f, r, g, b, combinedOverlay);
        vertex(ms, vb, maxX, minY, maxZ, 1f, 0f,  0f, -1f,  0f, r, g, b, combinedOverlay);
        vertex(ms, vb, maxX, minY, minZ, 1f, 1f,  0f, -1f,  0f, r, g, b, combinedOverlay);
        vertex(ms, vb, minX, minY, minZ, 0f, 1f,  0f, -1f,  0f, r, g, b, combinedOverlay);
        // DESSUS
        vertex(ms, vb, minX, maxY, minZ, 0f, 1f,  0f,  1f,  0f, r, g, b, combinedOverlay);
        vertex(ms, vb, maxX, maxY, minZ, 1f, 1f,  0f,  1f,  0f, r, g, b, combinedOverlay);
        vertex(ms, vb, maxX, maxY, maxZ, 1f, 0f,  0f,  1f,  0f, r, g, b, combinedOverlay);
        vertex(ms, vb, minX, maxY, maxZ, 0f, 0f,  0f,  1f,  0f, r, g, b, combinedOverlay);
    }

    // ============================================================
    // VERTEX
    // ============================================================

    private void vertex(
            MatrixStack ms, IVertexBuilder vb,
            float x, float y, float z,
            float u, float v,
            float nx, float ny, float nz,
            int r, int g, int b,
            int combinedOverlay) {

        vb.vertex(ms.last().pose(), x, y, z)
                .color(r, g, b, 255)
                .uv(u, v)
                .overlayCoords(combinedOverlay)
                .uv2(FULL_BRIGHT)
                .normal(ms.last().normal(), nx, ny, nz)
                .endVertex();
    }
}