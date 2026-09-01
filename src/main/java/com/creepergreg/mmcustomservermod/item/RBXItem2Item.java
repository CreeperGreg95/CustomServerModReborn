package com.creepergreg.mmcustomservermod.item;

import com.creepergreg.mmcustomservermod.ModItemGroups;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.Rarity;

public class RBXItem2Item extends Item {
    public RBXItem2Item() {
        // Dans RBItemItem.java et RBXItem2Item.java
        super(new Item.Properties()
                .tab(ItemGroup.TAB_MISC) // On les met dans Divers
                .stacksTo(64)
                .rarity(Rarity.EPIC));
    }
}