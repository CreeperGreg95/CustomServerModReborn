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
            return new ItemStack(Items.MAP);
        }

        @Override
        public boolean hasSearchBar() {
            return true;
        }
    };

    // Onglet City
    public static final ItemGroup CITY_TAB = new ItemGroup("tab_city") {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(ItemInit.PANNEAU_MODIFIER.get());
        }

        @Override
        public boolean hasSearchBar() {
            return true;
        }
    };

    // Onglet Highways
    public static final ItemGroup HIGHWAY_TAB = new ItemGroup("highway_tab") {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(BlockInit.HIGHWAY_POTEAU.get());
        }

        @Override
        public boolean hasSearchBar() {
            return true;
        }
    };

    // Onglet Musics
    public static final ItemGroup MUSICS_TAB = new ItemGroup("musics_tab") {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(ItemInit.FORGIVEME.get());
        }

        @Override
        public boolean hasSearchBar() {
            return true;
        }
    };
}