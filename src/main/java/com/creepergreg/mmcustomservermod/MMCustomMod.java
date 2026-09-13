package com.creepergreg.mmcustomservermod;

import com.creepergreg.mmcustomservermod.client.gui.PanneauAutorouteScreen;
import com.creepergreg.mmcustomservermod.client.gui.PanneauRueScreen;
import com.creepergreg.mmcustomservermod.client.renderer.*;
import com.creepergreg.mmcustomservermod.init.*;
import com.creepergreg.mmcustomservermod.network.PacketHandler;
import com.creepergreg.mmcustomservermod.tileentity.ScreenPartTileEntity;
import com.creepergreg.mmcustomservermod.tileentity.ScreenTileEntity;
import net.minecraft.client.gui.ScreenManager;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderTypeLookup;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(MMCustomMod.MOD_ID)
public class MMCustomMod {
    // Définition du MOD_ID accessible partout
    public static final String MOD_ID = "minecraftmodde";

    public MMCustomMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();

        SoundInit.SOUNDS.register(bus);
        BlockInit.BLOCKS.register(bus);
        ItemInit.ITEMS.register(bus);

        bus.addListener(this::clientSetup);

        PacketHandler.register();
        ContainerInit.CONTAINERS.register(bus);
        ModTileEntities.TILE_ENTITIES.register(bus);

        MinecraftForge.EVENT_BUS.register(this);
    }

    private void clientSetup(final FMLClientSetupEvent event) {
        // Enregistrement des Renderers
        ClientRegistry.bindTileEntityRenderer(ModTileEntities.PANNEAU_ROUBAIX.get(), PanneauRueRenderer::new);
        ClientRegistry.bindTileEntityRenderer(ModTileEntities.PANNEAU_DIRECTION.get(), PanneauDirectionRenderer::new);
        ClientRegistry.bindTileEntityRenderer(ModTileEntities.SCREEN_TILE.get(), ScreenTileEntityRenderer::new); // <-- AJOUT DU RENDERER D'ÉCRAN

        event.enqueueWork(() -> {
            ClientRegistry.bindTileEntityRenderer(ModTileEntities.PANNEAU_AUTOROUTE.get(), PanneauAutorouteRenderer::new);
            ClientRegistry.bindTileEntityRenderer(ModTileEntities.PANNEAU_AGGLO_TE.get(), PanneauAggloRenderer::new);

            ScreenManager.register(ContainerInit.PANNEAU_AUTOROUTE_GUI.get(), PanneauAutorouteScreen::new);
            ScreenManager.register(ContainerInit.PANNEAU_GUI.get(), PanneauRueScreen::new);

            RenderTypeLookup.setRenderLayer(BlockInit.PANNEAU_AUTOROUTE.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(BlockInit.FRANCE_LIMIT.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(BlockInit.PANNEAU_RUE.get(), RenderType.cutout());

            // Si votre SCREEN_BLOCK a des zones transparentes :
            RenderTypeLookup.setRenderLayer(BlockInit.SCREEN_BLOCK.get(), RenderType.cutout());
        });
    }

    @SubscribeEvent
    public void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        net.minecraft.world.World world = event.getWorld();
        net.minecraft.util.math.BlockPos pos = event.getPos();
        net.minecraft.block.BlockState state = world.getBlockState(pos);

        // Si le joueur clique gauche sur l'écran ou une de ses parties
        if (state.is(BlockInit.SCREEN_BLOCK.get()) || state.is(BlockInit.SCREEN_PART_BLOCK.get())) {
            net.minecraft.tileentity.TileEntity te = world.getBlockEntity(pos);
            ScreenTileEntity screen = null;

            if (te instanceof ScreenTileEntity) {
                screen = (ScreenTileEntity) te;
            } else if (te instanceof ScreenPartTileEntity) {
                net.minecraft.util.math.BlockPos mainPos = ((ScreenPartTileEntity) te).getMainScreenPos();
                if (mainPos != null && world.getBlockEntity(mainPos) instanceof ScreenTileEntity) {
                    screen = (ScreenTileEntity) world.getBlockEntity(mainPos);
                }
            }

            // Si validé il y a moins de 1,5 seconde (1500 ms) : ANNULATION TOTALE DU COUP
            if (screen != null && (System.currentTimeMillis() - screen.getLastConfiguredTime() < 1500)) {
                event.setCanceled(true);
            }
        }
    }
}