package com.creepergreg.mmcustomservermod;

import com.creepergreg.mmcustomservermod.client.BlockifyHudOverlay;
import com.creepergreg.mmcustomservermod.motogp.blocks.MotoGPBlocks;
import com.creepergreg.mmcustomservermod.motogp.client.FlagPanelRenderer;
import com.creepergreg.mmcustomservermod.client.gui.PanneauAutorouteScreen;
import com.creepergreg.mmcustomservermod.client.gui.PanneauRueScreen;
import com.creepergreg.mmcustomservermod.client.renderer.*;
import com.creepergreg.mmcustomservermod.init.*;
import com.creepergreg.mmcustomservermod.motogp.client.TrackLightRenderer;
import com.creepergreg.mmcustomservermod.motogp.data.GPData;
import com.creepergreg.mmcustomservermod.motogp.gui.FlagPanelScreen;
import com.creepergreg.mmcustomservermod.motogp.hud.MotoGPHudManager;
import com.creepergreg.mmcustomservermod.motogp.logic.MotoGPCommand;
import com.creepergreg.mmcustomservermod.motogp.logic.RaceStateManager;
import com.creepergreg.mmcustomservermod.motogp.network.ModNetworkMotoGP;
import com.creepergreg.mmcustomservermod.network.ModNetwork;
import com.creepergreg.mmcustomservermod.network.PacketHandler;
import com.creepergreg.mmcustomservermod.tileentity.ScreenPartTileEntity;
import com.creepergreg.mmcustomservermod.tileentity.ScreenTileEntity;
import net.minecraft.client.gui.ScreenManager;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderTypeLookup;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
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

        // Dans le constructeur de votre classe principale du mod :
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        MotoGPBlocks.BLOCKS.register(modEventBus);
        MotoGPBlocks.ITEMS.register(modEventBus);
        MotoGPBlocks.TILE_ENTITIES.register(modEventBus);

        MotoGPBlocks.CONTAINERS.register(modEventBus);

        // Setup commun (Packets)
        bus.addListener(this::setup);
        // Setup client (Overlay, Renderers, GUI)
        bus.addListener(this::clientSetup);

        // Configuration client de Blockify (.minecraft/config/blockify-client.toml)
        // ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, BlockifyConfig.CLIENT_SPEC, "blockify-client.toml");

        // Enregistrement garanti de la commande MotoGP sur le bus Forge
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> {
            MotoGPCommand.register(event.getDispatcher());
        });

        MinecraftForge.EVENT_BUS.register(RaceStateManager.INSTANCE);

        // Enregistrement des commandes globales (Quiz & Blockify)
        MinecraftForge.EVENT_BUS.addListener(this::registerCommands);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerLoggedIn);

        PacketHandler.register();
        ContainerInit.CONTAINERS.register(bus);
        ModTileEntities.TILE_ENTITIES.register(bus);

        MinecraftForge.EVENT_BUS.register(this);
    }

    private void setup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ModNetwork.registerPackets();
            ModNetworkMotoGP.register();   // ← ajouter
        });
    }

    private void onPlayerLoggedIn(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getPlayer() instanceof net.minecraft.entity.player.ServerPlayerEntity) {
            net.minecraft.entity.player.ServerPlayerEntity player = (net.minecraft.entity.player.ServerPlayerEntity) event.getPlayer();
            // Vérifie et livre les émeraudes gagnées sur le site
            com.creepergreg.mmcustomservermod.logic.QuizManager.checkPendingEmeralds(player);
        }
    }

    private void registerCommands(net.minecraftforge.event.RegisterCommandsEvent event) {
        // 1. Commande existante /quiz
        event.getDispatcher().register(
                net.minecraft.command.Commands.literal("quiz")
                        .executes(context -> {
                            if (context.getSource().getEntity() instanceof net.minecraft.entity.player.ServerPlayerEntity) {
                                net.minecraft.entity.player.ServerPlayerEntity player = (net.minecraft.entity.player.ServerPlayerEntity) context.getSource().getEntity();

                                player.sendMessage(new net.minecraft.util.text.StringTextComponent("§e[MMS] Connexion au serveur de quiz..."), player.getUUID());

                                com.creepergreg.mmcustomservermod.logic.QuizManager.requestQuiz(player);
                            }
                            return 1;
                        })
        );

        // 2. Commande Blockify (/blockify play, stop...)
        // Contournement temporaire serveur dédié : BlockifyCommand charge une
        // classe net.minecraft.client.gui.screen.Screen lors de son enregistrement.
        // Ne pas enregistrer /blockify tant que BlockifyCommand n’est pas rendu
        // compatible serveur dédié. /quiz et /gp restent enregistrés.
        // BlockifyCommand.register(event.getDispatcher());
    }

    private void clientSetup(final FMLClientSetupEvent event) {
        // Enregistrement des Renderers
        ClientRegistry.bindTileEntityRenderer(ModTileEntities.PANNEAU_ROUBAIX.get(), PanneauRueRenderer::new);
        ClientRegistry.bindTileEntityRenderer(ModTileEntities.PANNEAU_DIRECTION.get(), PanneauDirectionRenderer::new);
        ClientRegistry.bindTileEntityRenderer(ModTileEntities.SCREEN_TILE.get(), ScreenTileEntityRenderer::new);

        event.enqueueWork(() -> {
            ClientRegistry.bindTileEntityRenderer(ModTileEntities.PANNEAU_AUTOROUTE.get(), PanneauAutorouteRenderer::new);
            ClientRegistry.bindTileEntityRenderer(ModTileEntities.PANNEAU_AGGLO_TE.get(), PanneauAggloRenderer::new);
            ClientRegistry.bindTileEntityRenderer(
                    MotoGPBlocks.TRACK_LIGHT_TILE.get(),
                    TrackLightRenderer::new);

            ScreenManager.register(ContainerInit.PANNEAU_AUTOROUTE_GUI.get(), PanneauAutorouteScreen::new);
            ScreenManager.register(ContainerInit.PANNEAU_GUI.get(), PanneauRueScreen::new);

            ClientRegistry.bindTileEntityRenderer(MotoGPBlocks.FLAG_PANEL_TILE.get(), FlagPanelRenderer::new);
            ScreenManager.register(MotoGPBlocks.FLAG_PANEL_CONTAINER.get(), FlagPanelScreen::new);

            RenderTypeLookup.setRenderLayer(BlockInit.PANNEAU_AUTOROUTE.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(BlockInit.FRANCE_LIMIT.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(BlockInit.PANNEAU_RUE.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(BlockInit.SCREEN_BLOCK.get(), RenderType.cutout());

            // Enregistrement des HUDs
            MinecraftForge.EVENT_BUS.register(new MotoGPHudManager());
            MinecraftForge.EVENT_BUS.register(new BlockifyHudOverlay()); // <-- HUD PAROLES & MUSIQUE
        });
    }

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        if (event.getWorld() instanceof ServerWorld) {
            GPData.get((ServerWorld) event.getWorld());
        }
    }

    @SubscribeEvent
    public void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        net.minecraft.world.World world = event.getWorld();
        net.minecraft.util.math.BlockPos pos = event.getPos();
        net.minecraft.block.BlockState state = world.getBlockState(pos);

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

            if (screen != null && (System.currentTimeMillis() - screen.getLastConfiguredTime() < 1500)) {
                event.setCanceled(true);
            }
        }
    }
}