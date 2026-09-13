package com.creepergreg.mmcustomservermod.client.renderer;

import com.creepergreg.mmcustomservermod.client.OnlineImageManager;
import com.creepergreg.mmcustomservermod.tileentity.ScreenTileEntity;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.block.HorizontalBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3f;

public class ScreenTileEntityRenderer extends TileEntityRenderer<ScreenTileEntity> {

    private static final int FULL_BRIGHT = 0xF000F0;
    private static final ResourceLocation FRAME_TEXTURE = new ResourceLocation("minecraft", "textures/block/black_concrete.png");

    public ScreenTileEntityRenderer(TileEntityRendererDispatcher dispatcher) {
        super(dispatcher);
    }

    // Permet d'ignorer les limites de distance standard du frustum culling
    @Override
    public boolean shouldRenderOffScreen(ScreenTileEntity te) {
        return true;
    }

    @Override
    public void render(ScreenTileEntity te, float partialTicks, MatrixStack matrixStack, IRenderTypeBuffer buffer, int combinedLight, int combinedOverlay) {
        String url = te.getImageUrl();
        if (url == null || url.isEmpty()) return;

        if (te.isPrivate()) {
            ClientPlayerEntity player = Minecraft.getInstance().player;
            if (player == null || !player.getGameProfile().getName().equalsIgnoreCase(te.getAuthor())) {
                return;
            }
        }

        ResourceLocation imageTexture = OnlineImageManager.getOrLoadTexture(url);

        Direction facing = te.getBlockState().getValue(HorizontalBlock.FACING);
        float width = te.getDisplayWidth();
        float height = te.getDisplayHeight();
        int depth = te.getDepthOffset();

        float border = 0.05F;
        float thickness = 0.08F;

        matrixStack.pushPose();
        matrixStack.translate(0.5D, 0.0D, 0.5D);
        matrixStack.mulPose(Vector3f.YP.rotationDegrees(-facing.toYRot()));

        double zOffset = -0.5D + (depth / 16.0D) + 0.005D;
        matrixStack.translate(-width / 2.0D, 0.0D, zOffset);

        // 1. BOÎTIER 3D
        IVertexBuilder frameBuilder = buffer.getBuffer(RenderType.entitySolid(FRAME_TEXTURE));

        float minX = -border;
        float maxX = width + border;
        float minY = -border;
        float maxY = height + border;
        float frontZ = 0.0F;
        float backZ = -thickness;

        // Dos
        addQuad(frameBuilder, matrixStack, maxX, minY, backZ, minX, minY, backZ, minX, maxY, backZ, maxX, maxY, backZ, 0, 0, -1, combinedLight, maxX - minX, maxY - minY);
        // Haut
        addQuad(frameBuilder, matrixStack, minX, maxY, frontZ, maxX, maxY, frontZ, maxX, maxY, backZ, minX, maxY, backZ, 0, 1, 0, combinedLight, maxX - minX, thickness);
        // Bas
        addQuad(frameBuilder, matrixStack, minX, minY, backZ, maxX, minY, backZ, maxX, minY, frontZ, minX, minY, frontZ, 0, -1, 0, combinedLight, maxX - minX, thickness);
        // Gauche
        addQuad(frameBuilder, matrixStack, minX, minY, backZ, minX, minY, frontZ, minX, maxY, frontZ, minX, maxY, backZ, -1, 0, 0, combinedLight, thickness, maxY - minY);
        // Droite
        addQuad(frameBuilder, matrixStack, maxX, minY, frontZ, maxX, minY, backZ, maxX, maxY, backZ, maxX, maxY, frontZ, 1, 0, 0, combinedLight, thickness, maxY - minY);

        // Bordures avant
        addQuad(frameBuilder, matrixStack, minX, minY, frontZ, maxX, minY, frontZ, maxX, 0.0F, frontZ, minX, 0.0F, frontZ, 0, 0, 1, combinedLight, maxX - minX, border);
        addQuad(frameBuilder, matrixStack, minX, height, frontZ, maxX, height, frontZ, maxX, maxY, frontZ, minX, maxY, frontZ, 0, 0, 1, combinedLight, maxX - minX, border);
        addQuad(frameBuilder, matrixStack, minX, 0.0F, frontZ, 0.0F, 0.0F, frontZ, 0.0F, height, frontZ, minX, height, frontZ, 0, 0, 1, combinedLight, border, height);
        addQuad(frameBuilder, matrixStack, width, 0.0F, frontZ, maxX, 0.0F, frontZ, maxX, height, frontZ, width, height, frontZ, 0, 0, 1, combinedLight, border, height);

        // 2. IMAGE HD
        if (imageTexture != null) {
            IVertexBuilder screenBuilder = buffer.getBuffer(RenderType.entityCutout(imageTexture));
            float screenZ = frontZ + 0.001F;

            addVertex(screenBuilder, matrixStack, 0.0F,  0.0F,   screenZ, 0.0F, 1.0F, 0, 0, 1, FULL_BRIGHT);
            addVertex(screenBuilder, matrixStack, width, 0.0F,   screenZ, 1.0F, 1.0F, 0, 0, 1, FULL_BRIGHT);
            addVertex(screenBuilder, matrixStack, width, height, screenZ, 1.0F, 0.0F, 0, 0, 1, FULL_BRIGHT);
            addVertex(screenBuilder, matrixStack, 0.0F,  height, screenZ, 0.0F, 0.0F, 0, 0, 1, FULL_BRIGHT);
        }

        matrixStack.popPose();
    }

    private void addQuad(IVertexBuilder builder, MatrixStack matrixStack,
                         float x1, float y1, float z1,
                         float x2, float y2, float z2,
                         float x3, float y3, float z3,
                         float x4, float y4, float z4,
                         float nx, float ny, float nz, int light, float uMax, float vMax) {
        addVertex(builder, matrixStack, x1, y1, z1, 0.0F, vMax, nx, ny, nz, light);
        addVertex(builder, matrixStack, x2, y2, z2, uMax, vMax, nx, ny, nz, light);
        addVertex(builder, matrixStack, x3, y3, z3, uMax, 0.0F, nx, ny, nz, light);
        addVertex(builder, matrixStack, x4, y4, z4, 0.0F, 0.0F, nx, ny, nz, light);
    }

    private void addVertex(IVertexBuilder builder, MatrixStack matrixStack, float x, float y, float z, float u, float v, float nx, float ny, float nz, int light) {
        builder.vertex(matrixStack.last().pose(), x, y, z)
                .color(255, 255, 255, 255)
                .uv(u, v)
                .overlayCoords(0, 10)
                .uv2(light)
                .normal(matrixStack.last().normal(), nx, ny, nz)
                .endVertex();
    }
}