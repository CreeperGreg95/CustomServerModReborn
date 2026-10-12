package com.creepergreg.mmcustomservermod.motogp.client;

import com.creepergreg.mmcustomservermod.motogp.tileentity.TrackLightTileEntity;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.model.ItemCameraTransforms;
import net.minecraft.client.renderer.tileentity.ItemStackTileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.item.ItemStack;

import java.util.concurrent.Callable;
import java.util.function.Supplier;

public class TrackLightItemRenderer extends ItemStackTileEntityRenderer {

    public static final Supplier<Callable<ItemStackTileEntityRenderer>> PROVIDER = () -> TrackLightItemRenderer::new;

    private TrackLightTileEntity dummyTe;

    @Override
    public void renderByItem(ItemStack stack, ItemCameraTransforms.TransformType transformType,
                             MatrixStack ms, IRenderTypeBuffer buffer,
                             int combinedLight, int combinedOverlay) {

        if (this.dummyTe == null) {
            this.dummyTe = new TrackLightTileEntity();
        }

        TileEntityRendererDispatcher.instance.renderItem(
                this.dummyTe, ms, buffer, combinedLight, combinedOverlay
        );
    }
}