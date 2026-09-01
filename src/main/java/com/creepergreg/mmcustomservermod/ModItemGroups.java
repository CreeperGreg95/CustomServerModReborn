package com.creepergreg.mmcustomservermod;

import com.creepergreg.mmcustomservermod.init.BlockInit;
import com.creepergreg.mmcustomservermod.init.ItemInit;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

public class ModItemGroups {

    // Onglet Countries
    public static final ItemGroup COUNTRIES_TAB = new ItemGroup("tabcountries") {
        @Override
        public ItemStack makeIcon() {
            // On met une carte en icône en attendant que le bloc soit prêt
            return new ItemStack(Items.MAP);
        }

        @Override
        public boolean hasSearchBar() {
            return true;
        }
    };

    // Onglet Roubaix City
    public static final ItemGroup CITY_TAB = new ItemGroup("tab_city") {
        @Override
        public ItemStack makeIcon() {
            // On met l'item RB comme icône
            return new ItemStack(ItemInit.RB_ITEM.get());
        }

        @Override
        public boolean hasSearchBar() {
            return true;
        }
    };
}