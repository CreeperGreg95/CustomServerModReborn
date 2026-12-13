package com.creepergreg.mmcustomservermod.motogp.client;

import com.creepergreg.mmcustomservermod.MMCustomMod;
import com.creepergreg.mmcustomservermod.motogp.blocks.MotoGPBlocks;
import com.creepergreg.mmcustomservermod.motogp.hud.results.SessionResultsHud;
import com.creepergreg.mmcustomservermod.motogp.tileentity.TrackLightTileEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderTypeLookup;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.client.renderer.model.ModelResourceLocation;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.EnumMap;
import java.util.Map;

@Mod.EventBusSubscriber(
        modid = MMCustomMod.MOD_ID,
        bus   = Mod.EventBusSubscriber.Bus.MOD,
        value = Dist.CLIENT
)
public class MotoGPClientEvents {

    // ─── Étape 3 : render layer (cutout pour transparence) ───────────────────
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            RenderTypeLookup.setRenderLayer(MotoGPBlocks.TRACK_LIGHT.get(), RenderType.cutout());
        });
    }

    // ─── Étape 4 : Gestion gameplay pendant les résultats (Bus FORGE) ───────
    @Mod.EventBusSubscriber(
            modid = MMCustomMod.MOD_ID,
            bus   = Mod.EventBusSubscriber.Bus.FORGE,
            value = Dist.CLIENT
    )
    public static class ForgeGameplayEvents {

        @SubscribeEvent
        public static void onInputUpdate(InputUpdateEvent event) {
            // Bloque tout mouvement (ZQSD, saut, sneak) pendant l'affichage des résultats
            if (SessionResultsHud.isResultsActive()) {
                event.getMovementInput().forwardImpulse = 0.0f;
                event.getMovementInput().leftImpulse    = 0.0f;
                event.getMovementInput().up             = false;
                event.getMovementInput().down           = false;
                event.getMovementInput().left           = false;
                event.getMovementInput().right          = false;
                event.getMovementInput().jumping        = false;
                event.getMovementInput().shiftKeyDown   = false;
            }
        }

        @SubscribeEvent
        public static void onItemPickup(EntityItemPickupEvent event) {
            // Empêche le joueur de ramasser des items au sol pendant l'écran de fin
            if (SessionResultsHud.isResultsActive()) {
                event.setCanceled(true);
            }
        }
    }
}