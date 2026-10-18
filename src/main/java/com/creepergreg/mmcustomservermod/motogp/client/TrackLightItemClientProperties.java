package com.creepergreg.mmcustomservermod.motogp.client;

import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Fournit les proprietes de rendu de l'item Track Light sur le client seulement. */
@OnlyIn(Dist.CLIENT)
public final class TrackLightItemClientProperties {
    private TrackLightItemClientProperties() {}

    public static Item.Properties create() {
        return new Item.Properties()
                .tab(ItemGroup.TAB_DECORATIONS)
                .setISTER(TrackLightItemRenderer.PROVIDER);
    }
}
