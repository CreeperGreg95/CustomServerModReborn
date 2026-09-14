package com.creepergreg.mmcustomservermod.item;

import com.creepergreg.mmcustomservermod.ModItemGroups;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Rarity;
import net.minecraft.util.NonNullList;

public class RBXItem2Item extends Item {
    public RBXItem2Item() {
        // Dans RBItemItem.java et RBXItem2Item.java
        super(new Item.Properties()
                .stacksTo(64)
                .rarity(Rarity.EPIC));
    }

    @Override
    public void fillItemCategory(ItemGroup group, NonNullList<ItemStack> items) {
        // Laisser vide : l'item ne sera jamais ajouté à aucun onglet créatif
    }
}