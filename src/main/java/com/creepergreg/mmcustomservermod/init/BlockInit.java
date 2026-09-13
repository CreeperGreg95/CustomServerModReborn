package com.creepergreg.mmcustomservermod.init;

import com.creepergreg.mmcustomservermod.MMCustomMod;
import com.creepergreg.mmcustomservermod.ModItemGroups;
import com.creepergreg.mmcustomservermod.block.*;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.function.Supplier;

public class BlockInit {

    // À la ligne 21 de BlockInit.java, remplace par :
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "minecraftmodde");

    // 1. Panneau Direction (géré seul car son item est déjà dans ItemInit)
    public static final RegistryObject<Block> PANNEAU_DIRECTION = BLOCKS.register("panneau_direction",
            () -> new PanneauDirectionBlock(AbstractBlock.Properties.of(Material.METAL).strength(1.5F).noOcclusion()));

    // 3. Panneau Countries
    public static final RegistryObject<Block> FRANCE_LIMIT = register("country_france_limit",
            () -> new CountryFranceLimitBlock(AbstractBlock.Properties.of(Material.METAL).strength(1f, 10f).noOcclusion().sound(SoundType.METAL)));

    // 4. Nouveau Panneau Agglomération
    public static final RegistryObject<Block> PANNEAU_AGGLO = register("panneau_agglo", PanneauAggloBlock::new);

    // 5. Autres panneaux et poteaux
    public static final RegistryObject<Block> PANNEAU_RUE = register("panneau_rue",
            () -> new PanneauRueBlock(AbstractBlock.Properties.of(Material.METAL).strength(1.0f, 10.0f).sound(SoundType.METAL).noOcclusion()));

    public static final RegistryObject<Block> HIGHWAY_ANGLE_POTEAU = register("highway_angle_poteau",
            () -> new HighwayAnglePoteauBlock(AbstractBlock.Properties.of(Material.STONE).strength(1.0f, 10.0f).sound(SoundType.STONE).noOcclusion()));

    public static final RegistryObject<Block> HIGHWAY_PIED_POTEAU = register("highway_pied_poteau",
            () -> new HighwayPiedPoteauBlock(AbstractBlock.Properties.of(Material.STONE).strength(1.0f, 10.0f).sound(SoundType.STONE).noOcclusion()));

    public static final RegistryObject<Block> HIGHWAY_POTEAU = register("highway_poteau",
            () -> new HighwayPoteauBlock(AbstractBlock.Properties.of(Material.STONE).strength(1.0f, 10.0f).sound(SoundType.STONE).noOcclusion()));

    public static final RegistryObject<Block> POTEAU_PANNEAU = register("poteau_panneau",
            () -> new PoteauPanneauBlock(AbstractBlock.Properties.of(Material.METAL).strength(1.0f, 10.0f).sound(SoundType.METAL).noOcclusion()));

    public static final RegistryObject<Block> PANNEAU_AUTOROUTE = register("panneau_autoroute",
            () -> new PanneauAutorouteBlock(AbstractBlock.Properties.of(Material.METAL).strength(2.0f, 15.0f).sound(SoundType.METAL).noOcclusion()));

    public static final RegistryObject<Block> PANNEAU_AUTOROUTE_EXTENSION = register("panneau_autoroute_extension",
            () -> new PanneauAutorouteExtensionBlock(AbstractBlock.Properties.of(Material.METAL).strength(2.0f, 15.0f).sound(SoundType.METAL).noOcclusion()));

    private static <T extends Block> RegistryObject<T> register(String name, Supplier<T> block) {
        RegistryObject<T> toReturn = BLOCKS.register(name, block);
        ItemGroup tab = name.contains("france") ? ModItemGroups.COUNTRIES_TAB : ModItemGroups.CITY_TAB;
        ItemInit.ITEMS.register(name, () -> new BlockItem(toReturn.get(), new Item.Properties().tab(tab)));
        return toReturn;
    }

    public static final RegistryObject<Block> SCREEN_PART_BLOCK = BLOCKS.register("screen_part_block",
            () -> new ScreenPartBlock(AbstractBlock.Properties.of(Material.METAL).strength(2.0f).noOcclusion()));

    public static final RegistryObject<Block> SCREEN_BLOCK = BLOCKS.register("screen_block",
            () -> new ScreenBlock(AbstractBlock.Properties.of(Material.METAL).strength(2.0f).noOcclusion()));
}