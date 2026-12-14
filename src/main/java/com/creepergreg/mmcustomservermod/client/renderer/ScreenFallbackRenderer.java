package com.creepergreg.mmcustomservermod.client.renderer;

import com.creepergreg.mmcustomservermod.broadcast.client.CameraRenderManager;
import com.creepergreg.mmcustomservermod.tileentity.ScreenTileEntity;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "minecraftmodde", value = Dist.CLIENT)
public class ScreenFallbackRenderer {

    public static long currentFrame = 0L;
    private static final double MAX_DISTANCE_SQR = 400.0D * 400.0D; // 400 blocs

    @SubscribeEvent
    public static void onRenderWorldLast(RenderWorldLastEvent event) {
        if (CameraRenderManager.isRenderingCamera) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        Vector3d camPos = mc.gameRenderer.getMainCamera().getPosition();
        MatrixStack matrixStack = event.getMatrixStack();
        IRenderTypeBuffer.Impl buffer = mc.renderBuffers().bufferSource();

        boolean renderedAny = false;

        for (ScreenTileEntity te : ScreenTileEntity.CLIENT_SCREENS) {
            if (te == null || te.isRemoved() || te.getLevel() != mc.level) continue;

            // Si Rubidium/Minecraft l'a déjà affiché cette frame, on ne fait rien
            if (te.lastRenderedFrame == currentFrame) continue;

            BlockPos pos = te.getBlockPos();
            if (camPos.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > MAX_DISTANCE_SQR) {
                continue;
            }

            // Vérifie que le chunk de l'écran est bien chargé sur le client
            if (!mc.level.hasChunkAt(pos) || !ScreenTileEntityRenderer.isInViewerRange(te)) continue;

            int light = WorldRenderer.getLightColor(mc.level, pos);

            matrixStack.pushPose();
            matrixStack.translate(pos.getX() - camPos.x, pos.getY() - camPos.y, pos.getZ() - camPos.z);
            ScreenTileEntityRenderer.renderScreenGeometry(te, matrixStack, buffer, light);
            matrixStack.popPose();

            renderedAny = true;
        }

        if (renderedAny) {
            buffer.endBatch();
        }

        currentFrame++;
    }
}
