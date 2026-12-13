package com.creepergreg.mmcustomservermod.broadcast.client;

import com.creepergreg.mmcustomservermod.broadcast.tileentity.CameraTileEntity;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3f;

public class CameraTileEntityRenderer extends TileEntityRenderer<CameraTileEntity> {

    private static final int FULL_BRIGHT = 0xF000F0;

    public CameraTileEntityRenderer(TileEntityRendererDispatcher dispatcher) {
        super(dispatcher);
    }

    @Override
    public boolean shouldRenderOffScreen(CameraTileEntity te) {
        return true;
    }

    @Override
    public void render(CameraTileEntity te, float partialTicks, MatrixStack matrixStack,
                       IRenderTypeBuffer buffer, int combinedLight, int combinedOverlay) {
        if (CameraRenderManager.isRenderingCamera && te.getBlockPos().equals(CameraRenderManager.activeCameraPos)) {
            return;
        }

        float yaw = te.getDefaultYaw();
        float pitch = te.getDefaultPitch();
        boolean isTracking = false;

        int targetId = te.getTargetEntityId();
        if (targetId != -1 && Minecraft.getInstance().level != null) {
            Entity target = Minecraft.getInstance().level.getEntity(targetId);
            if (target != null) {
                isTracking = true;
                BlockPos pos = te.getBlockPos();
                double tx = MathHelper.lerp(partialTicks, target.xo, target.getX());
                double ty = MathHelper.lerp(partialTicks, target.yo, target.getY()) + target.getBbHeight() * 0.65D;
                double tz = MathHelper.lerp(partialTicks, target.zo, target.getZ());

                double dx = tx - (pos.getX() + 0.5D);
                double dy = ty - (pos.getY() + 0.90D);
                double dz = tz - (pos.getZ() + 0.5D);
                double horiz = Math.sqrt(dx * dx + dz * dz);

                yaw = (float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
                pitch = (float) (-(MathHelper.atan2(dy, horiz) * (180.0 / Math.PI)));
            }
        }

        IVertexBuilder b = buffer.getBuffer(RenderType.entitySolid(SolidColorTexture.get()));

        matrixStack.pushPose();
        matrixStack.translate(0.5D, 0.0D, 0.5D);

        // 1. Trépied
        for (int i = 0; i < 3; i++) {
            matrixStack.pushPose();
            matrixStack.mulPose(Vector3f.YP.rotationDegrees(i * 120.0F));
            matrixStack.translate(0.0D, 0.52D, 0.0D);
            matrixStack.mulPose(Vector3f.XP.rotationDegrees(22.0F));
            drawBox(b, matrixStack, -0.03f, -0.55f, -0.03f, 0.03f, 0.0f, 0.03f, 45, 48, 54, combinedLight);
            matrixStack.popPose();
        }
        drawBox(b, matrixStack, -0.045f, 0.48f, -0.045f, 0.045f, 0.78f, 0.045f, 65, 68, 75, combinedLight);
        drawBox(b, matrixStack, -0.09f, 0.76f, -0.09f, 0.09f, 0.83f, 0.09f, 30, 32, 36, combinedLight);

        // 2. Tête rotative
        matrixStack.translate(0.0D, 0.90D, 0.0D);
        matrixStack.mulPose(Vector3f.YP.rotationDegrees(-yaw));
        matrixStack.mulPose(Vector3f.XP.rotationDegrees(pitch));

        drawCameraHead(b, matrixStack, combinedLight, isTracking);

        matrixStack.popPose();
    }

    public static void drawCameraHead(IVertexBuilder b, MatrixStack ms, int light, boolean isRecording) {
        drawBox(b, ms, -0.14f, -0.11f, -0.26f, 0.14f, 0.12f, 0.18f, 52, 56, 62, light);
        drawBox(b, ms, -0.03f, 0.12f, -0.18f, 0.03f, 0.20f, 0.12f, 30, 32, 36, light);
        drawBox(b, ms, -0.18f, -0.06f, -0.15f, -0.14f, 0.06f, 0.05f, 35, 38, 44, light);
        drawBox(b, ms, -0.185f, -0.045f, -0.13f, -0.18f, 0.045f, 0.03f, 30, 120, 180, FULL_BRIGHT);

        drawBox(b, ms, -0.08f, -0.08f, 0.18f, 0.08f, 0.08f, 0.32f, 28, 30, 34, light);
        drawBox(b, ms, -0.085f, -0.085f, 0.23f, 0.085f, 0.085f, 0.27f, 175, 180, 190, light);
        drawBox(b, ms, -0.11f, -0.10f, 0.32f, 0.11f, 0.10f, 0.41f, 20, 22, 25, light);
        drawBox(b, ms, -0.07f, -0.07f, 0.39f, 0.07f, 0.07f, 0.40f, 20, 75, 145, FULL_BRIGHT);

        int r = isRecording ? 255 : 90;
        int g = isRecording ? 30 : 15;
        int bl = isRecording ? 30 : 15;
        int recLight = isRecording ? FULL_BRIGHT : light;
        drawBox(b, ms, -0.035f, 0.20f, 0.07f, 0.035f, 0.24f, 0.13f, r, g, bl, recLight);
    }

    public static void drawBox(IVertexBuilder b, MatrixStack ms, float x1, float y1, float z1, float x2, float y2, float z2,
                               int r, int g, int bl, int light) {
        addQuad(b, ms, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, 0, 0, 1, r, g, bl, light);
        addQuad(b, ms, x2, y1, z1, x1, y1, z1, x1, y2, z1, x2, y2, z1, 0, 0, -1, r, g, bl, light);
        addQuad(b, ms, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1, 0, 1, 0, r, g, bl, light);
        addQuad(b, ms, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, 0, -1, 0, r, g, bl, light);
        addQuad(b, ms, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, -1, 0, 0, r, g, bl, light);
        addQuad(b, ms, x2, y1, z2, x2, y1, z1, x2, y2, z1, x2, y2, z2, 1, 0, 0, r, g, bl, light);
    }

    private static void addQuad(IVertexBuilder b, MatrixStack ms, float x1, float y1, float z1, float x2, float y2, float z2,
                                float x3, float y3, float z3, float x4, float y4, float z4,
                                float nx, float ny, float nz, int r, int g, int bl, int light) {
        v(b, ms, x1, y1, z1, nx, ny, nz, r, g, bl, light);
        v(b, ms, x2, y2, z2, nx, ny, nz, r, g, bl, light);
        v(b, ms, x3, y3, z3, nx, ny, nz, r, g, bl, light);
        v(b, ms, x4, y4, z4, nx, ny, nz, r, g, bl, light);
    }

    private static void v(IVertexBuilder b, MatrixStack ms, float x, float y, float z, float nx, float ny, float nz,
                          int r, int g, int bl, int light) {
        b.vertex(ms.last().pose(), x, y, z)
                .color(r, g, bl, 255)
                .uv(0.5F, 0.5F)
                .overlayCoords(0, 10)
                .uv2(light)
                .normal(ms.last().normal(), nx, ny, nz)
                .endVertex();
    }
}