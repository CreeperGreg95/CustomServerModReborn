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

    // ==========================================
    // 🌍 COUNTRY TAB
    // ==========================================
    public static final RegistryObject<CountryFranceLimitBlock> FRANCE_LIMIT = register("country_france_limit",
            () -> new CountryFranceLimitBlock(AbstractBlock.Properties.of(Material.METAL).strength(1f, 10f).noOcclusion().sound(SoundType.METAL)),
            ModItemGroups.COUNTRIES_TAB);

    // ==========================================
    // 🛣️ HIGHWAYS TAB
    // ==========================================
    public static final RegistryObject<HighwayPoteauBlock> HIGHWAY_POTEAU = register("highway_poteau",
            () -> new HighwayPoteauBlock(AbstractBlock.Properties.of(Material.STONE).strength(1.0f, 10.0f).sound(SoundType.STONE).noOcclusion()),
            ModItemGroups.HIGHWAY_TAB);

    public static final RegistryObject<HighwayPiedPoteauBlock> HIGHWAY_PIED_POTEAU = register("highway_pied_poteau",
            () -> new HighwayPiedPoteauBlock(AbstractBlock.Properties.of(Material.STONE).strength(1.0f, 10.0f).sound(SoundType.STONE).noOcclusion()),
            ModItemGroups.HIGHWAY_TAB);

    public static final RegistryObject<HighwayAnglePoteauBlock> HIGHWAY_ANGLE_POTEAU = register("highway_angle_poteau",
            () -> new HighwayAnglePoteauBlock(AbstractBlock.Properties.of(Material.STONE).strength(1.0f, 10.0f).sound(SoundType.STONE).noOcclusion()),
            ModItemGroups.HIGHWAY_TAB);

    public static final RegistryObject<PanneauAutorouteBlock> PANNEAU_AUTOROUTE = register("panneau_autoroute",
            () -> new PanneauAutorouteBlock(AbstractBlock.Properties.of(Material.METAL).strength(2.0f, 15.0f).sound(SoundType.METAL).noOcclusion()),
            ModItemGroups.HIGHWAY_TAB);

    // ==========================================
    // 🏙️ CITY TAB
    // ==========================================
    public static final RegistryObject<PanneauAggloBlock> PANNEAU_AGGLO = register("panneau_agglo",
            PanneauAggloBlock::new,
            ModItemGroups.CITY_TAB);

    public static final RegistryObject<PanneauRueBlock> PANNEAU_RUE = register("panneau_rue",
            () -> new PanneauRueBlock(AbstractBlock.Properties.of(Material.METAL).strength(1.0f, 10.0f).sound(SoundType.METAL).noOcclusion()),
            ModItemGroups.CITY_TAB);

    public static final RegistryObject<PoteauPanneauBlock> POTEAU_PANNEAU = register("poteau_panneau",
            () -> new PoteauPanneauBlock(AbstractBlock.Properties.of(Material.METAL).strength(1.0f, 10.0f).sound(SoundType.METAL).noOcclusion()),
            ModItemGroups.CITY_TAB);

    public static final RegistryObject<PanneauDirectionBlock> PANNEAU_DIRECTION = register("panneau_direction",
            () -> new PanneauDirectionBlock(AbstractBlock.Properties.of(Material.METAL).strength(1.5F).noOcclusion()),
            ModItemGroups.CITY_TAB);

    public static final RegistryObject<ScreenBlock> SCREEN_BLOCK = register("screen_block",
            () -> new ScreenBlock(AbstractBlock.Properties.of(Material.METAL).strength(2.0f).noOcclusion()),
            ModItemGroups.CITY_TAB);

    public static final RegistryObject<SemiPoteauPanneauBlock> SEMI_POTEAU_PANNEAU = register("semi_poteau_panneau",
            () -> new SemiPoteauPanneauBlock(AbstractBlock.Properties.of(Material.METAL).strength(1.0f, 10.0f).sound(SoundType.METAL).noOcclusion()),
            ModItemGroups.CITY_TAB);

    // ==========================================
    // ⚙️ BLOCS TECHNIQUES
    // ==========================================
    public static final RegistryObject<ScreenPartBlock> SCREEN_PART_BLOCK = BLOCKS.register("screen_part_block",
            () -> new ScreenPartBlock(AbstractBlock.Properties.of(Material.METAL).strength(2.0f).noOcclusion()));

    public static final RegistryObject<PanneauAutorouteExtensionBlock> PANNEAU_AUTOROUTE_EXTENSION = BLOCKS.register("panneau_autoroute_extension",
            () -> new PanneauAutorouteExtensionBlock(AbstractBlock.Properties.of(Material.METAL).strength(2.0f, 15.0f).sound(SoundType.METAL).noOcclusion()));

    // Helper générique préservant le type exact T
    private static <T extends Block> RegistryObject<T> register(String name, Supplier<T> block, ItemGroup tab) {
        RegistryObject<T> toReturn = BLOCKS.register(name, block);
        ItemInit.ITEMS.register(name, () -> new BlockItem(toReturn.get(), new Item.Properties().tab(tab)));
        return toReturn;
    }
}