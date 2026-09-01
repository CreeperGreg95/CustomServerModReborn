package com.creepergreg.mmcustomservermod.init;

import com.creepergreg.mmcustomservermod.tileentity.PanneauAutorouteTileEntity;
import com.creepergreg.mmcustomservermod.tileentity.PanneauDirectionTileEntity;
import com.creepergreg.mmcustomservermod.tileentity.PanneauRueTileEntity;
import net.minecraft.tileentity.TileEntityType;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public class ModTileEntities {
    public static final DeferredRegister<TileEntityType<?>> TILE_ENTITIES = DeferredRegister.create(ForgeRegistries.TILE_ENTITIES, "minecraftmodde");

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
}