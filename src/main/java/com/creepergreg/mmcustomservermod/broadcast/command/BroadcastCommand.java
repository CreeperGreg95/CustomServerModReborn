package com.creepergreg.mmcustomservermod.broadcast.command;

import com.creepergreg.mmcustomservermod.broadcast.item.BroadcastLinkerItem;
import com.creepergreg.mmcustomservermod.broadcast.server.CircuitDirectorManager;
import com.creepergreg.mmcustomservermod.broadcast.tileentity.CameraTileEntity;
import com.creepergreg.mmcustomservermod.tileentity.ScreenPartTileEntity;
import com.creepergreg.mmcustomservermod.tileentity.ScreenTileEntity;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.command.Commands;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "minecraftmodde")
public class BroadcastCommand {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("broadcast")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("link")
                                .then(Commands.argument("circuitId", StringArgumentType.word())
                                        .executes(ctx -> {
                                            ServerPlayerEntity player = ctx.getSource().getPlayerOrException();
                                            String circuitId = StringArgumentType.getString(ctx, "circuitId");
                                            ItemStack held = player.getMainHandItem();

                                            if (!(held.getItem() instanceof BroadcastLinkerItem)) {
                                                ctx.getSource().sendFailure(new StringTextComponent("Tenez le Broadcast Linker en main principale !"));
                                                return 0;
                                            }

                                            BroadcastLinkerItem.setSelectedCircuit(held, circuitId);
                                            ctx.getSource().sendSuccess(
                                                    new StringTextComponent("Linker configuré sur le GP : " + circuitId).withStyle(TextFormatting.GREEN),
                                                    false
                                            );
                                            return 1;
                                        })
                                )
                        )
                        .then(Commands.literal("target")
                                .then(Commands.literal("all").executes(ctx -> {
                                    CircuitDirectorManager.trackAllLiving = true;
                                    ctx.getSource().sendSuccess(new StringTextComponent("Caméras : suivi de TOUTES les entités (joueurs + monstres)").withStyle(TextFormatting.AQUA), false);
                                    return 1;
                                }))
                                .then(Commands.literal("players").executes(ctx -> {
                                    CircuitDirectorManager.trackAllLiving = false;
                                    ctx.getSource().sendSuccess(new StringTextComponent("Caméras : suivi des PILOTES uniquement").withStyle(TextFormatting.GREEN), false);
                                    return 1;
                                }))
                        )
                        .then(Commands.literal("inspect").executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrException();
                            TileEntity target = getLookedAtTile(player);
                            if (target instanceof ScreenTileEntity) {
                                ScreenTileEntity screen = (ScreenTileEntity) target;
                                String link = screen.isBroadcastMode()
                                        ? "lié au GP « " + screen.getBroadcastCircuitId() + " »"
                                        : "non lié (mode image)";
                                ctx.getSource().sendSuccess(new StringTextComponent(
                                        "Écran en " + formatPos(screen.getBlockPos()) + " : " + link
                                ).withStyle(TextFormatting.AQUA), false);
                                return 1;
                            }
                            if (target instanceof CameraTileEntity) {
                                CameraTileEntity camera = (CameraTileEntity) target;
                                String link = camera.getCircuitId().isEmpty()
                                        ? "non liée à un GP"
                                        : "liée au GP « " + camera.getCircuitId() + " »";
                                ctx.getSource().sendSuccess(new StringTextComponent(
                                        "Caméra " + camera.getCameraId() + " en " + formatPos(camera.getBlockPos()) + " : " + link
                                ).withStyle(TextFormatting.AQUA), false);
                                return 1;
                            }
                            ctx.getSource().sendFailure(new StringTextComponent("Regardez un écran ou une caméra de diffusion."));
                            return 0;
                        }))
                        .then(Commands.literal("unlink").executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrException();
                            TileEntity target = getLookedAtTile(player);
                            if (target instanceof ScreenTileEntity) {
                                ((ScreenTileEntity) target).setBroadcastLink(false, "");
                                ctx.getSource().sendSuccess(new StringTextComponent("Écran délié : retour au mode image.").withStyle(TextFormatting.YELLOW), false);
                                return 1;
                            }
                            if (target instanceof CameraTileEntity) {
                                ((CameraTileEntity) target).setCircuitId("");
                                ctx.getSource().sendSuccess(new StringTextComponent("Caméra déliée du Grand Prix.").withStyle(TextFormatting.YELLOW), false);
                                return 1;
                            }
                            ctx.getSource().sendFailure(new StringTextComponent("Regardez un écran ou une caméra de diffusion."));
                            return 0;
                        }))
        );
    }

    private static TileEntity getLookedAtTile(ServerPlayerEntity player) {
        RayTraceResult hit = player.pick(6.0D, 0.0F, false);
        if (hit.getType() != RayTraceResult.Type.BLOCK) return null;
        BlockPos pos = ((BlockRayTraceResult) hit).getBlockPos();
        TileEntity tile = player.level.getBlockEntity(pos);
        if (tile instanceof ScreenPartTileEntity) {
            BlockPos mainPos = ((ScreenPartTileEntity) tile).getMainScreenPos();
            if (mainPos != null) tile = player.level.getBlockEntity(mainPos);
        }
        return tile;
    }

    private static String formatPos(BlockPos pos) {
        return pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
    }
}
