package com.creepergreg.mmcustomservermod.motogp.blocks;

import com.creepergreg.mmcustomservermod.motogp.gui.FlagPanelContainer;
import com.creepergreg.mmcustomservermod.motogp.tileentity.FlagPanelTileEntity;
import com.creepergreg.mmcustomservermod.motogp.tileentity.SectorGateTileEntity;
import com.creepergreg.mmcustomservermod.motogp.tileentity.TrackLightTileEntity;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.inventory.container.ContainerType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntityType;
import net.minecraftforge.common.extensions.IForgeContainerType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public class MotoGPBlocks {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "minecraftmodde");
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "minecraftmodde");
    public static final DeferredRegister<TileEntityType<?>> TILE_ENTITIES = DeferredRegister.create(ForgeRegistries.TILE_ENTITIES, "minecraftmodde");

    public static final RegistryObject<Block> PIT_LANE_GATE=BLOCKS.register("pit_lane_gate",()->new PitLaneGateBlock(AbstractBlock.Properties.of(Material.METAL).strength(1.5F).noCollission().noOcclusion()));
    public static final RegistryObject<Item> PIT_LANE_GATE_ITEM=ITEMS.register("pit_lane_gate",()->new BlockItem(PIT_LANE_GATE.get(),new Item.Properties().tab(net.minecraft.item.ItemGroup.TAB_DECORATIONS)));
    public static final RegistryObject<Block> PIT_LANE_PANEL=BLOCKS.register("pit_lane_panel",()->new PitLanePanelBlock(AbstractBlock.Properties.of(Material.METAL).strength(1.5F)));
    public static final RegistryObject<Item> PIT_LANE_PANEL_ITEM=ITEMS.register("pit_lane_panel",()->new BlockItem(PIT_LANE_PANEL.get(),new Item.Properties().tab(net.minecraft.item.ItemGroup.TAB_DECORATIONS)));
    public static final RegistryObject<TileEntityType<com.creepergreg.mmcustomservermod.motogp.tileentity.PitLanePanelTileEntity>> PIT_LANE_PANEL_TILE=TILE_ENTITIES.register("pit_lane_panel_tile",()->TileEntityType.Builder.of(com.creepergreg.mmcustomservermod.motogp.tileentity.PitLanePanelTileEntity::new,PIT_LANE_PANEL.get()).build(null));

    public static final RegistryObject<Block> LONG_LAP_GATE = BLOCKS.register("long_lap_gate",
            () -> new LongLapGateBlock(AbstractBlock.Properties.of(Material.PORTAL)
                    .strength(-1.0f, 3600000.0f).noCollission().noOcclusion()));
    public static final RegistryObject<Item> LONG_LAP_GATE_ITEM = ITEMS.register("long_lap_gate",
            () -> new BlockItem(LONG_LAP_GATE.get(), new Item.Properties().tab(net.minecraft.item.ItemGroup.TAB_DECORATIONS)));

    public static final RegistryObject<Block> SECTOR_GATE = BLOCKS.register("sector_gate",
            () -> new SectorGateBlock(AbstractBlock.Properties.of(Material.PORTAL).strength(-1.0f, 3600000.0f).noCollission().noOcclusion()));

    public static final RegistryObject<Item> SECTOR_GATE_ITEM = ITEMS.register("sector_gate",
            () -> new BlockItem(SECTOR_GATE.get(), new Item.Properties().tab(net.minecraft.item.ItemGroup.TAB_DECORATIONS)));

    public static final RegistryObject<Block> TRACK_LIMIT = BLOCKS.register("track_limit",
            () -> new TrackLimitBlock(AbstractBlock.Properties.of(Material.STONE).strength(1.5f)));

    public static final RegistryObject<Item> TRACK_LIMIT_ITEM = ITEMS.register("track_limit",
            () -> new BlockItem(TRACK_LIMIT.get(), new Item.Properties().tab(net.minecraft.item.ItemGroup.TAB_DECORATIONS)));

    public static final RegistryObject<TileEntityType<SectorGateTileEntity>> SECTOR_GATE_TILE = TILE_ENTITIES.register("sector_gate_tile",
            () -> TileEntityType.Builder.of(SectorGateTileEntity::new, SECTOR_GATE.get()).build(null));

    public static final RegistryObject<Block> FINISH_LINE = BLOCKS.register("finish_line",
            () -> new FinishLineBlock(AbstractBlock.Properties.of(Material.STONE).strength(1.5f)));

    public static final RegistryObject<Item> FINISH_LINE_ITEM = ITEMS.register("finish_line",
            () -> new BlockItem(FINISH_LINE.get(), new Item.Properties().tab(net.minecraft.item.ItemGroup.TAB_DECORATIONS)));

    public static final RegistryObject<Block> TRACK_LIGHT = BLOCKS.register("track_light",
            () -> new TrackLightBlock(AbstractBlock.Properties.of(Material.METAL)
                    .strength(1.5f)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> 15)));

    public static final RegistryObject<Item> TRACK_LIGHT_ITEM = ITEMS.register("track_light",
            () -> new BlockItem(TRACK_LIGHT.get(), createTrackLightItemProperties()));

    /**
     * Do not resolve the client-only ISTER (and its superclass) on a dedicated server.
     * The client bridge is only loaded if the physical distribution is CLIENT.
     */
    private static Item.Properties createTrackLightItemProperties() {
        Item.Properties properties = new Item.Properties()
                .tab(net.minecraft.item.ItemGroup.TAB_DECORATIONS);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.creepergreg.mmcustomservermod.motogp.client.TrackLightItemClientBridge.configure(properties));
        return properties;
    }

    public static final RegistryObject<TileEntityType<TrackLightTileEntity>> TRACK_LIGHT_TILE = TILE_ENTITIES.register("track_light_tile",
            () -> TileEntityType.Builder.of(TrackLightTileEntity::new, TRACK_LIGHT.get()).build(null));

    public static final DeferredRegister<ContainerType<?>> CONTAINERS =
            DeferredRegister.create(ForgeRegistries.CONTAINERS, "minecraftmodde");

    public static final RegistryObject<Block> FLAG_PANEL = BLOCKS.register("flag_panel",
            () -> new FlagPanelBlock(AbstractBlock.Properties.of(Material.METAL)
                    .strength(1.5f).requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> FLAG_PANEL_ITEM = ITEMS.register("flag_panel",
            () -> new BlockItem(FLAG_PANEL.get(),
                    new Item.Properties().tab(net.minecraft.item.ItemGroup.TAB_DECORATIONS)));

    public static final RegistryObject<TileEntityType<FlagPanelTileEntity>> FLAG_PANEL_TILE =
            TILE_ENTITIES.register("flag_panel_tile",
                    () -> TileEntityType.Builder.of(FlagPanelTileEntity::new, FLAG_PANEL.get()).build(null));

    public static final RegistryObject<ContainerType<FlagPanelContainer>> FLAG_PANEL_CONTAINER =
            CONTAINERS.register("flag_panel_container",
                    () -> IForgeContainerType.create(FlagPanelContainer::new));
}