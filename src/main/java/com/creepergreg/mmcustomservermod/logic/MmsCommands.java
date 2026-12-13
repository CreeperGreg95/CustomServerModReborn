package com.creepergreg.mmcustomservermod.logic;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.text.StringTextComponent;

public final class MmsCommands {
    private MmsCommands() {}

    public static void register(CommandDispatcher<CommandSource> dispatcher) {
        dispatcher.register(
                Commands.literal("quiz")
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrException();
                            player.sendMessage(new StringTextComponent("§e[MMS] Connexion au serveur de quiz..."), player.getUUID());
                            QuizManager.requestQuiz(player);
                            return 1;
                        })
        );

        dispatcher.register(
                Commands.literal("bank")
                        .requires(source -> source.getServer() != null && !source.getServer().isSingleplayer())
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrException();
                            EmeraldWalletManager.openOrRefreshBank(player, "", true);
                            return 1;
                        })
                        .then(Commands.literal("deposit")
                                .then(Commands.argument("nb", IntegerArgumentType.integer(1, EmeraldWalletManager.MAX_DEPOSIT))
                                        .executes(ctx -> {
                                            ServerPlayerEntity player = ctx.getSource().getPlayerOrException();
                                            int nb = IntegerArgumentType.getInteger(ctx, "nb");
                                            EmeraldWalletManager.depositEmeralds(player, nb);
                                            return 1;
                                        })))
                        .then(Commands.literal("get")
                                .then(Commands.argument("nb", IntegerArgumentType.integer(1, EmeraldWalletManager.MAX_DEPOSIT))
                                        .executes(ctx -> {
                                            ServerPlayerEntity player = ctx.getSource().getPlayerOrException();
                                            int nb = IntegerArgumentType.getInteger(ctx, "nb");
                                            EmeraldWalletManager.withdrawEmeralds(player, nb);
                                            return 1;
                                        })))
                        .then(Commands.literal("claim")
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayerOrException();
                                    EmeraldWalletManager.checkPendingEmeralds(player, true);
                                    return 1;
                                }))
        );
    }
}