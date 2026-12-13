package com.creepergreg.mmcustomservermod.broadcast.command;

import com.creepergreg.mmcustomservermod.broadcast.item.BroadcastLinkerItem;
import com.creepergreg.mmcustomservermod.broadcast.server.CircuitDirectorManager;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.command.Commands;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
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
        );
    }
}