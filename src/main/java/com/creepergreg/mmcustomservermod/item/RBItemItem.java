package com.creepergreg.mmcustomservermod.item;

import com.creepergreg.mmcustomservermod.ModItemGroups;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.Rarity;

public class RBItemItem extends Item {
    public RBItemItem() {
        // Dans RBItemItem.java et RBXItem2Item.java
        super(new Item.Properties()
                .tab(ItemGroup.TAB_MISC) // On les met dans Divers
                .stacksTo(64)
                .rarity(Rarity.EPIC));
    }
}