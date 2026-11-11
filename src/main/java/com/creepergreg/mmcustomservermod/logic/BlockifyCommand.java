package com.creepergreg.mmcustomservermod.logic;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;

/**
 * Commande serveur : Brigadier / autocompletion uniquement.
 * Ne charge AUCUNE classe Minecraft client.
 * Les actions Blockify sont traitees par BlockifyClientCommands.
 */
public final class BlockifyCommand {
    private BlockifyCommand() {}

    public static void register(CommandDispatcher<CommandSource> dispatcher) {
        dispatcher.register(Commands.literal("blockify").requires(source -> true)
                .executes(ctx -> 1)
                .then(Commands.literal("gui").executes(ctx -> 1))
                .then(Commands.literal("stop").executes(ctx -> 1))
                .then(Commands.literal("play")
                        .executes(ctx -> 1)
                        .then(Commands.argument("query", StringArgumentType.greedyString())
                                .executes(ctx -> 1))));
    }
}
