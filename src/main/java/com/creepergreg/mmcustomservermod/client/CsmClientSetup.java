package com.creepergreg.mmcustomservermod.client;
import com.creepergreg.mmcustomservermod.client.BlockifyHudOverlay;
import com.creepergreg.mmcustomservermod.client.gui.PanneauAutorouteScreen;
import com.creepergreg.mmcustomservermod.client.gui.PanneauRueScreen;
import com.creepergreg.mmcustomservermod.client.renderer.*;
import com.creepergreg.mmcustomservermod.init.*;
import com.creepergreg.mmcustomservermod.motogp.blocks.MotoGPBlocks;
import com.creepergreg.mmcustomservermod.motogp.client.FlagPanelRenderer;
import com.creepergreg.mmcustomservermod.motogp.client.TrackLightRenderer;
import com.creepergreg.mmcustomservermod.motogp.gui.FlagPanelScreen;
import com.creepergreg.mmcustomservermod.motogp.hud.MotoGPHudManager;
import net.minecraft.client.gui.ScreenManager;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderTypeLookup;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
public final class CsmClientSetup {
 public static void register() { FMLJavaModLoadingContext.get().getModEventBus().addListener(CsmClientSetup::setup); }
    private static void setup(final FMLClientSetupEvent event) {
        ClientRegistry.bindTileEntityRenderer(ModTileEntities.PANNEAU_ROUBAIX.get(), PanneauRueRenderer::new);
        ClientRegistry.bindTileEntityRenderer(ModTileEntities.PANNEAU_DIRECTION.get(), PanneauDirectionRenderer::new);
        ClientRegistry.bindTileEntityRenderer(ModTileEntities.SCREEN_TILE.get(), ScreenTileEntityRenderer::new);

        event.enqueueWork(() -> {
            ClientRegistry.bindTileEntityRenderer(ModTileEntities.PANNEAU_AUTOROUTE.get(), PanneauAutorouteRenderer::new);
            ClientRegistry.bindTileEntityRenderer(ModTileEntities.PANNEAU_AGGLO_TE.get(), PanneauAggloRenderer::new);
            ClientRegistry.bindTileEntityRenderer(MotoGPBlocks.TRACK_LIGHT_TILE.get(), TrackLightRenderer::new);

            ScreenManager.register(ContainerInit.PANNEAU_AUTOROUTE_GUI.get(), PanneauAutorouteScreen::new);
            ScreenManager.register(ContainerInit.PANNEAU_GUI.get(), PanneauRueScreen::new);

            ClientRegistry.bindTileEntityRenderer(MotoGPBlocks.FLAG_PANEL_TILE.get(), FlagPanelRenderer::new);
            ClientRegistry.bindTileEntityRenderer(MotoGPBlocks.PIT_LANE_PANEL_TILE.get(), FlagPanelRenderer::new);
            ScreenManager.register(MotoGPBlocks.FLAG_PANEL_CONTAINER.get(), FlagPanelScreen::new);

            RenderTypeLookup.setRenderLayer(BlockInit.PANNEAU_AUTOROUTE.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(BlockInit.FRANCE_LIMIT.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(BlockInit.PANNEAU_RUE.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(BlockInit.SCREEN_BLOCK.get(), RenderType.cutout());

            MinecraftForge.EVENT_BUS.register(new MotoGPHudManager());
            MinecraftForge.EVENT_BUS.register(new BlockifyHudOverlay());
        });
    }

}
