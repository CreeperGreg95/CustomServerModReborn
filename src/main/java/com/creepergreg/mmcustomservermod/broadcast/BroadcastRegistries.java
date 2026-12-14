package com.creepergreg.mmcustomservermod.broadcast;

import com.creepergreg.mmcustomservermod.broadcast.block.CameraBlock;
import com.creepergreg.mmcustomservermod.broadcast.item.BroadcastLinkerItem;
import com.creepergreg.mmcustomservermod.broadcast.tileentity.CameraTileEntity;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.tileentity.TileEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public class BroadcastRegistries {
    public static final boolean LIVE_SCREENS_ENABLED = false;

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, "minecraftmodde");
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, "minecraftmodde");
    public static final DeferredRegister<TileEntityType<?>> TILE_ENTITIES =
            DeferredRegister.create(ForgeRegistries.TILE_ENTITIES, "minecraftmodde");

    // Bloc Caméra de circuit
    public static final RegistryObject<Block> CAMERA_BLOCK = BLOCKS.register("broadcast_camera",
            () -> new CameraBlock(AbstractBlock.Properties.of(Material.METAL)
                    .strength(2.0F)
                    .noOcclusion()));

    public static final RegistryObject<Item> CAMERA_ITEM = ITEMS.register("broadcast_camera",
            () -> new BlockItem(CAMERA_BLOCK.get(), itemProperties(false))); // Remplacez TAB_REDSTONE par votre ModItemGroups si souhaité

    // Outil de liaison Circuit/GP <-> Caméras & Écrans
    public static final RegistryObject<Item> BROADCAST_LINKER = ITEMS.register("broadcast_linker",
            () -> new BroadcastLinkerItem(itemProperties(true)));

    // TileEntity de la Caméra
    public static final RegistryObject<TileEntityType<CameraTileEntity>> CAMERA_TILE = TILE_ENTITIES.register("broadcast_camera",
            () -> TileEntityType.Builder.of(CameraTileEntity::new, CAMERA_BLOCK.get()).build(null));

    private static Item.Properties itemProperties(boolean single) {
        Item.Properties properties = new Item.Properties().tab(ItemGroup.TAB_REDSTONE);
        if (single) properties.stacksTo(1);
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> com.creepergreg.mmcustomservermod.broadcast.client.BroadcastItemClientBridge.configure(properties));
        return properties;
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        TILE_ENTITIES.register(modEventBus);
    }
}