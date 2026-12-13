package com.creepergreg.mmcustomservermod.broadcast.client;

import com.creepergreg.mmcustomservermod.broadcast.BroadcastRegistries;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

public class BroadcastClientSetup {

    public static void init() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(BroadcastClientSetup::onClientSetup);
    }

    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            CameraRenderManager.detectGpuProfile();
            ClientRegistry.bindTileEntityRenderer(
                    BroadcastRegistries.CAMERA_TILE.get(),
                    CameraTileEntityRenderer::new
            );
        });
    }
}