package com.creepergreg.mmcustomservermod.init;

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
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "minecraftmodde");

    public static final RegistryObject<Block> PANNEAU_DIRECTION = BLOCKS.register("panneau_direction",
            () -> new PanneauDirectionBlock(AbstractBlock.Properties.of(Material.METAL).strength(1.5F).noOcclusion()));

    // Panneaux Roubaix
    public static final RegistryObject<Block> ROUBAIX_OPEN = register("roubaix_city_open",
            () -> new RoubaixCityOpenBlock(AbstractBlock.Properties.of(Material.METAL).strength(1f, 10f).noOcclusion().sound(SoundType.METAL)));

    public static final RegistryObject<Block> ROUBAIX_CLOSED = register("roubaix_city_closed",
            () -> new RoubaixCityClosedBlock(AbstractBlock.Properties.of(Material.METAL).strength(1f, 10f).noOcclusion().sound(SoundType.METAL)));

    // Panneau Countries
    public static final RegistryObject<Block> FRANCE_LIMIT = register("country_france_limit",
            () -> new CountryFranceLimitBlock(AbstractBlock.Properties.of(Material.METAL).strength(1f, 10f).noOcclusion().sound(SoundType.METAL)));

    // AJUSTE TA MÉTHODE REGISTER POUR L'ONGLET
    private static <T extends Block> RegistryObject<T> register(String name, Supplier<T> block) {
        RegistryObject<T> toReturn = BLOCKS.register(name, block);

        // On met tout dans l'onglet Roubaix par défaut, sauf la limite France
        ItemGroup tab = name.contains("france") ? ModItemGroups.COUNTRIES_TAB : ModItemGroups.CITY_TAB;

        ItemInit.ITEMS.register(name, () -> new BlockItem(toReturn.get(), new Item.Properties().tab(tab)));
        return toReturn;
    }

    public static final RegistryObject<Block> PANNEAU_RUE = register("panneau_rue",
            () -> new PanneauRueBlock(AbstractBlock.Properties.of(Material.METAL)
                    .strength(1.0f, 10.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    public static final RegistryObject<Block> HIGHWAY_ANGLE_POTEAU = register("highway_angle_poteau",
            () -> new HighwayAnglePoteauBlock(AbstractBlock.Properties.of(Material.STONE)
                    .strength(1.0f, 10.0f)
                    .sound(SoundType.STONE)
                    .noOcclusion()));

    public static final RegistryObject<Block> HIGHWAY_PIED_POTEAU = register("highway_pied_poteau",
            () -> new HighwayPiedPoteauBlock(AbstractBlock.Properties.of(Material.STONE)
                    .strength(1.0f, 10.0f)
                    .sound(SoundType.STONE)
                    .noOcclusion()));

    public static final RegistryObject<Block> HIGHWAY_POTEAU = register("highway_poteau",
            () -> new HighwayPoteauBlock(AbstractBlock.Properties.of(Material.STONE)
                    .strength(1.0f, 10.0f)
                    .sound(SoundType.STONE)
                    .noOcclusion()));

    public static final RegistryObject<Block> POTEAU_PANNEAU = register("poteau_panneau",
            () -> new PoteauPanneauBlock(AbstractBlock.Properties.of(Material.METAL)
                    .strength(1.0f, 10.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /*public static final RegistryObject<Block> SEMI_POTEAU_PANNEAU = register("semipoteau_panneau",
            () -> new SemiPoteauPanneauBlock(AbstractBlock.Properties.of(Material.METAL)
                    .strength(1.0f, 10.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion())); */

    public static final RegistryObject<Block> PANNEAU_AUTOROUTE = register("panneau_autoroute",
            () -> new PanneauAutorouteBlock(AbstractBlock.Properties.of(Material.METAL)
                    .strength(2.0f, 15.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    public static final RegistryObject<Block> PANNEAU_AUTOROUTE_EXTENSION = register("panneau_autoroute_extension",
            () -> new PanneauAutorouteExtensionBlock(AbstractBlock.Properties.of(Material.METAL)
                    .strength(2.0f, 15.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
}