package com.creepergreg.mmcustomservermod.broadcast.client;

import com.creepergreg.mmcustomservermod.broadcast.BroadcastRegistries;
import com.creepergreg.mmcustomservermod.broadcast.item.BroadcastLinkerItem;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.model.ItemCameraTransforms;
import net.minecraft.client.renderer.tileentity.ItemStackTileEntityRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.vector.Vector3f;

public class BroadcastItemRenderer extends ItemStackTileEntityRenderer {

    private static final int FULL_BRIGHT = 0xF000F0;

    @Override
    public void renderByItem(ItemStack stack, ItemCameraTransforms.TransformType transformType,
                             MatrixStack ms, IRenderTypeBuffer buffer, int combinedLight, int combinedOverlay) {
        IVertexBuilder b = buffer.getBuffer(RenderType.entitySolid(SolidColorTexture.get()));

        ms.pushPose();
        ms.translate(0.5D, 0.5D, 0.5D);

        if (transformType == ItemCameraTransforms.TransformType.GUI) {
            ms.mulPose(Vector3f.XP.rotationDegrees(22.0F));
            ms.mulPose(Vector3f.YP.rotationDegrees(-35.0F));
            ms.scale(0.85F, 0.85F, 0.85F);
        } else if (transformType == ItemCameraTransforms.TransformType.GROUND) {
            ms.scale(0.55F, 0.55F, 0.55F);
        } else if (transformType == ItemCameraTransforms.TransformType.FIRST_PERSON_RIGHT_HAND
                || transformType == ItemCameraTransforms.TransformType.FIRST_PERSON_LEFT_HAND) {
            ms.translate(0.0D, -0.05D, 0.0D);
            ms.mulPose(Vector3f.YP.rotationDegrees(-25.0F));
            ms.mulPose(Vector3f.XP.rotationDegrees(-12.0F));
            ms.scale(0.60F, 0.60F, 0.60F);
        } else {
            ms.scale(0.60F, 0.60F, 0.60F);
        }

        if (stack.getItem() == BroadcastRegistries.CAMERA_ITEM.get()) {
            CameraTileEntityRenderer.drawCameraHead(b, ms, combinedLight, true);
        } else if (stack.getItem() == BroadcastRegistries.BROADCAST_LINKER.get()) {
            boolean hasCircuit = !BroadcastLinkerItem.getSelectedCircuit(stack).isEmpty();
            CameraTileEntityRenderer.drawBox(b, ms, -0.26f, -0.18f, -0.04f, 0.26f, 0.18f, 0.04f, 32, 35, 42, combinedLight);

            int sr = hasCircuit ? 25 : 230;
            int sg = hasCircuit ? 200 : 140;
            int sb = hasCircuit ? 160 : 25;
            CameraTileEntityRenderer.drawBox(b, ms, -0.21f, -0.13f, 0.041f, 0.21f, 0.13f, 0.046f, sr, sg, sb, FULL_BRIGHT);

            CameraTileEntityRenderer.drawBox(b, ms, 0.16f, 0.18f, -0.02f, 0.21f, 0.34f, 0.02f, 45, 48, 55, combinedLight);
            CameraTileEntityRenderer.drawBox(b, ms, 0.155f, 0.34f, -0.025f, 0.215f, 0.38f, 0.025f, sr, sg, sb, FULL_BRIGHT);
        }

        ms.popPose();
    }
}