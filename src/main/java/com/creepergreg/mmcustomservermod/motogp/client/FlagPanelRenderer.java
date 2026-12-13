package com.creepergreg.mmcustomservermod.motogp.client;

import com.creepergreg.mmcustomservermod.motogp.blocks.FlagPanelBlock;
import com.creepergreg.mmcustomservermod.motogp.tileentity.FlagPanelTileEntity;
import com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3f;

public class FlagPanelRenderer extends TileEntityRenderer<FlagPanelTileEntity> {

    private static final ResourceLocation TEX =
            new ResourceLocation("minecraft", "textures/block/white_concrete.png");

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

        float mast = Math.max(0.5f, Math.min(5.0f, te.getMastHeight()));
        FlagPanelTileEntity.FlagState displayedState = ClientRaceData.isSessionActive()
                ? te.getFlagState() : FlagPanelTileEntity.FlagState.OFF;

        // Couleur LED selon l'état du drapeau
        int r = 255, g = 255, b = 255;
        boolean hasColor = true;

        switch (displayedState) {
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

        int ledR, ledG, ledB;
        if (hasColor && te.isBlinkOn()) {
            ledR = r;
            ledG = g;
            ledB = b;
        } else {
            ledR = hasColor ? r / 7 : 12;
            ledG = hasColor ? g / 7 : 12;
            ledB = hasColor ? b / 7 : 12;
        }

        Direction facing = te.getBlockState().getValue(FlagPanelBlock.FACING);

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
        ms.mulPose(Vector3f.YP.rotationDegrees(rotation));
        ms.translate(-0.5D, 0.0D, -0.5D);

        IVertexBuilder vb = buffer.getBuffer(RenderType.entitySolid(TEX));

        // 1. MÂT VERTICAL
        drawBox(ms, vb, 0.44f, 0.0f, 0.44f, 0.56f, mast, 0.56f, 25, 25, 25, combinedOverlay);

        // 2. BRAS EN L DE FIXATION
        float armThick = 0.07f;
        float armTop   = mast + armThick;
        float armBot   = mast;

        drawBox(ms, vb, 0.44f, armBot, 0.46f, 1.00f, armTop, 0.54f, 85, 85, 85, combinedOverlay);
        drawBox(ms, vb, 0.94f, armBot - 0.12f, 0.46f, 1.06f, armTop, 0.54f, 75, 75, 75, combinedOverlay);

        // 3. CAISSON NOIR DU PANNEAU
        float pw   = 0.80f;
        float ph   = 0.80f;
        float pd   = 0.14f;

        float pMinX = 0.60f;
        float pMaxX = 1.40f;
        float pMaxY = armBot;
        float pMinY = pMaxY - ph;
        float pMinZ = 0.5f - pd / 2f; // 0.43
        float pMaxZ = 0.5f + pd / 2f; // 0.57

        drawBox(ms, vb, pMinX, pMinY, pMinZ, pMaxX, pMaxY, pMaxZ, 18, 18, 18, combinedOverlay);

        // 4. DALLE LED RECTO-VERSO (Décollée de 1.5mm, visible de face et de dos)
        float border  = 0.06f;
        float ledMinX = pMinX + border;
        float ledMaxX = pMaxX - border;
        float ledMinY = pMinY + border;
        float ledMaxY = pMaxY - border;

        float frontZ = pMinZ - 0.0015f;
        float backZ  = pMaxZ + 0.0015f;

        // Face avant (vers les pilotes qui arrivent)
        drawDoubleSidedQuad(ms, vb, ledMinX, ledMinY, ledMaxX, ledMaxY, frontZ, ledR, ledG, ledB, combinedOverlay);

        // Face arrière (pour le public / retour)
        drawDoubleSidedQuad(ms, vb, ledMinX, ledMinY, ledMaxX, ledMaxY, backZ, ledR, ledG, ledB, combinedOverlay);

        ms.popPose();
    }

    private void drawDoubleSidedQuad(
            MatrixStack ms, IVertexBuilder vb,
            float minX, float minY, float maxX, float maxY, float z,
            int r, int g, int b, int combinedOverlay) {

        // Enroulement Sens 1 (Face)
        vertex(ms, vb, minX, minY, z, 0f, 1f, 0f, 0f, -1f, r, g, b, combinedOverlay);
        vertex(ms, vb, maxX, minY, z, 1f, 1f, 0f, 0f, -1f, r, g, b, combinedOverlay);
        vertex(ms, vb, maxX, maxY, z, 1f, 0f, 0f, 0f, -1f, r, g, b, combinedOverlay);
        vertex(ms, vb, minX, maxY, z, 0f, 0f, 0f, 0f, -1f, r, g, b, combinedOverlay);

        // Enroulement Sens 2 (Inverse - immunise contre le Backface Culling)
        vertex(ms, vb, minX, maxY, z, 0f, 0f, 0f, 0f, 1f, r, g, b, combinedOverlay);
        vertex(ms, vb, maxX, maxY, z, 1f, 0f, 0f, 0f, 1f, r, g, b, combinedOverlay);
        vertex(ms, vb, maxX, minY, z, 1f, 1f, 0f, 0f, 1f, r, g, b, combinedOverlay);
        vertex(ms, vb, minX, minY, z, 0f, 1f, 0f, 0f, 1f, r, g, b, combinedOverlay);
    }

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
