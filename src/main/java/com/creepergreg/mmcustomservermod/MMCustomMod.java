package com.creepergreg.mmcustomservermod;

import com.creepergreg.mmcustomservermod.client.gui.PanneauAutorouteScreen;
import com.creepergreg.mmcustomservermod.client.gui.PanneauRueScreen;
import com.creepergreg.mmcustomservermod.client.renderer.PanneauAutorouteRenderer;
import com.creepergreg.mmcustomservermod.client.renderer.PanneauDirectionRenderer;
import com.creepergreg.mmcustomservermod.client.renderer.PanneauRueRenderer;
import com.creepergreg.mmcustomservermod.init.*;
import com.creepergreg.mmcustomservermod.network.PacketHandler;
import net.minecraft.client.gui.ScreenManager;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderTypeLookup;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod("minecraftmodde")
public class MMCustomMod {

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
        // Renderer immédiat (pas besoin de enqueueWork)
        ClientRegistry.bindTileEntityRenderer(
                ModTileEntities.PANNEAU_ROUBAIX.get(),
                PanneauRueRenderer::new
        );
        ClientRegistry.bindTileEntityRenderer(ModTileEntities.PANNEAU_DIRECTION.get(), PanneauDirectionRenderer::new);

        event.enqueueWork(() -> {
            ClientRegistry.bindTileEntityRenderer(ModTileEntities.PANNEAU_AUTOROUTE.get(), PanneauAutorouteRenderer::new);

            ScreenManager.register(ContainerInit.PANNEAU_AUTOROUTE_GUI.get(), PanneauAutorouteScreen::new);
            ScreenManager.register(ContainerInit.PANNEAU_GUI.get(), PanneauRueScreen::new);
            // NOUVEAU
            RenderTypeLookup.setRenderLayer(BlockInit.PANNEAU_AUTOROUTE.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(BlockInit.ROUBAIX_OPEN.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(BlockInit.ROUBAIX_CLOSED.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(BlockInit.FRANCE_LIMIT.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(BlockInit.PANNEAU_RUE.get(), RenderType.cutout());
        });
    }
}