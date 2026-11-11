package com.creepergreg.mmcustomservermod.motogp.client;

import net.minecraft.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Referenced only inside a Dist.CLIENT callback by MotoGPBlocks. */
@OnlyIn(Dist.CLIENT)
public final class TrackLightItemClientBridge {
    private TrackLightItemClientBridge() {}

    public static void configure(Item.Properties properties) {
        properties.setISTER(TrackLightItemRenderer.PROVIDER);
    }
}
