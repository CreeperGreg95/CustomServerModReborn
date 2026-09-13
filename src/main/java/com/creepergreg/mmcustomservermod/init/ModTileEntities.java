package com.creepergreg.mmcustomservermod.init;

import com.creepergreg.mmcustomservermod.MMCustomMod;
import com.creepergreg.mmcustomservermod.tileentity.*;
import net.minecraft.tileentity.TileEntityType;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public class ModTileEntities {
    public static final DeferredRegister<TileEntityType<?>> TILE_ENTITIES = DeferredRegister.create(ForgeRegistries.TILE_ENTITIES, MMCustomMod.MOD_ID);

    public static final RegistryObject<TileEntityType<PanneauRueTileEntity>> PANNEAU_ROUBAIX = TILE_ENTITIES.register("panneau_roubaix",
            () -> TileEntityType.Builder.of(PanneauRueTileEntity::new, BlockInit.PANNEAU_RUE.get()).build(null));

    public static final RegistryObject<TileEntityType<PanneauDirectionTileEntity>> PANNEAU_DIRECTION = TILE_ENTITIES.register("panneau_direction",
            () -> TileEntityType.Builder.of(PanneauDirectionTileEntity::new, BlockInit.PANNEAU_DIRECTION.get()).build(null));

    public static final RegistryObject<TileEntityType<PanneauAutorouteTileEntity>> PANNEAU_AUTOROUTE =
            TILE_ENTITIES.register("panneau_autoroute",
                    () -> TileEntityType.Builder.of(
                            PanneauAutorouteTileEntity::new,
                            BlockInit.PANNEAU_AUTOROUTE.get()
                    ).build(null));

    public static final RegistryObject<TileEntityType<PanneauAggloTileEntity>> PANNEAU_AGGLO_TE = TILE_ENTITIES.register("panneau_agglo_te",
            () -> TileEntityType.Builder.of(PanneauAggloTileEntity::new, BlockInit.PANNEAU_AGGLO.get()).build(null));

    public static final RegistryObject<TileEntityType<ScreenPartTileEntity>> SCREEN_PART_TILE = TILE_ENTITIES.register("screen_part_tile",
            () -> TileEntityType.Builder.of(ScreenPartTileEntity::new, BlockInit.SCREEN_PART_BLOCK.get()).build(null));

    // <-- AJOUT DE LA TILE ENTITY DE L'ÉCRAN
    public static final RegistryObject<TileEntityType<ScreenTileEntity>> SCREEN_TILE = TILE_ENTITIES.register("screen_tile",
            () -> TileEntityType.Builder.of(ScreenTileEntity::new, BlockInit.SCREEN_BLOCK.get()).build(null));
}