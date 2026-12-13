package com.creepergreg.mmcustomservermod;

import com.creepergreg.mmcustomservermod.broadcast.BroadcastRegistries;
import com.creepergreg.mmcustomservermod.broadcast.client.BroadcastClientSetup;
import com.creepergreg.mmcustomservermod.broadcast.network.BroadcastNetwork;
import com.creepergreg.mmcustomservermod.init.*;
import com.creepergreg.mmcustomservermod.logic.BlockifyCommand;
import com.creepergreg.mmcustomservermod.logic.EmeraldWalletManager;
import com.creepergreg.mmcustomservermod.logic.MmsCommands;
import com.creepergreg.mmcustomservermod.logic.ServiceStatusReporter;
import com.creepergreg.mmcustomservermod.motogp.blocks.MotoGPBlocks;
import com.creepergreg.mmcustomservermod.motogp.data.GPData;
import com.creepergreg.mmcustomservermod.motogp.logic.MotoGPCommand;
import com.creepergreg.mmcustomservermod.motogp.logic.RaceStateManager;
import com.creepergreg.mmcustomservermod.motogp.network.ModNetworkMotoGP;
import com.creepergreg.mmcustomservermod.network.ModNetwork;
import com.creepergreg.mmcustomservermod.network.PacketHandler;
import com.creepergreg.mmcustomservermod.tileentity.ScreenPartTileEntity;
import com.creepergreg.mmcustomservermod.tileentity.ScreenTileEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.server.FMLServerStartedEvent;
import net.minecraftforge.fml.event.server.FMLServerStoppingEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(MMCustomMod.MOD_ID)
public class MMCustomMod {
    public static final String MOD_ID = "minecraftmodde";

    public MMCustomMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();

        SoundInit.SOUNDS.register(bus);
        BlockInit.BLOCKS.register(bus);
        ItemInit.ITEMS.register(bus);

        MotoGPBlocks.BLOCKS.register(bus);
        MotoGPBlocks.ITEMS.register(bus);
        MotoGPBlocks.TILE_ENTITIES.register(bus);
        MotoGPBlocks.CONTAINERS.register(bus);

        BroadcastRegistries.register(bus);
        BroadcastNetwork.register();
        DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> BroadcastClientSetup::init);

        bus.addListener(this::setup);
        DistExecutor.safeRunWhenOn(Dist.CLIENT, () -> com.creepergreg.mmcustomservermod.client.CsmClientSetup::register);

        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> {
            MotoGPCommand.register(event.getDispatcher());
        });

        MinecraftForge.EVENT_BUS.register(RaceStateManager.INSTANCE);
        MinecraftForge.EVENT_BUS.addListener(this::registerCommands);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerLoggedIn);
        MinecraftForge.EVENT_BUS.addListener(this::onServerStarted);
        MinecraftForge.EVENT_BUS.addListener(this::onServerStopping);
        MinecraftForge.EVENT_BUS.addListener(this::onServerStopped);

        ModNetwork.registerPackets();
        PacketHandler.register();
        ContainerInit.CONTAINERS.register(bus);
        ModTileEntities.TILE_ENTITIES.register(bus);

        MinecraftForge.EVENT_BUS.register(this);
    }

    private void setup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ModNetwork.registerPackets();
            ModNetworkMotoGP.register();
        });
    }

    private void onServerStarted(FMLServerStartedEvent event) {
        ServiceStatusReporter.reportAsync("operational", "Serveur Minecraft en ligne");
    }

    private void onServerStopping(FMLServerStoppingEvent event) {
        ServiceStatusReporter.reportBlocking("outage", "Serveur Minecraft arrêté");
    }

    private void onServerStopped(net.minecraftforge.fml.event.server.FMLServerStoppedEvent event) {
        com.creepergreg.mmcustomservermod.motogp.logic.GPManager.clearAfterServerStop();
        RaceStateManager.INSTANCE.clearAfterServerStop();
        com.creepergreg.mmcustomservermod.motogp.logic.BroadcastPresentation.reset();
    }

    private void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getPlayer() instanceof ServerPlayerEntity) {
            ServerPlayerEntity player = (ServerPlayerEntity) event.getPlayer();
            EmeraldWalletManager.refundOfflineIfAny(player);
            EmeraldWalletManager.checkPendingEmeralds(player, false);
        }
    }

    private void registerCommands(RegisterCommandsEvent event) {
        MmsCommands.register(event.getDispatcher());
        BlockifyCommand.register(event.getDispatcher());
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
