package com.creepergreg.mmcustomservermod.logic;

import com.creepergreg.mmcustomservermod.network.*;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.creepergreg.mmcustomservermod.client.MotoGPConfig;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraftforge.fml.network.PacketDistributor;

public class MotoGPCommand {

    public static void register(CommandDispatcher<CommandSource> dispatcher) {
        dispatcher.register(
                Commands.literal("motogp")
                        .requires(source -> true)
                        // /motogp settings -> Ouvre le GUI
                        .then(Commands.literal("settings")
                                .executes(context -> {
                                    if (context.getSource().getEntity() instanceof ServerPlayerEntity) {
                                        ServerPlayerEntity player = (ServerPlayerEntity) context.getSource().getEntity();
                                        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new PacketOpenMotoGPSettings());
                                    }
                                    return 1;
                                })
                        )

                        // Dans MotoGPCommand.register(...) sous Commands.literal("motogp") :
                        .then(Commands.literal("planning")
                                .executes(context -> {
                                    if (context.getSource().getEntity() instanceof ServerPlayerEntity) {
                                        ServerPlayerEntity player = (ServerPlayerEntity) context.getSource().getEntity();
                                        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new PacketOpenMotoGPPlanning());
                                    }
                                    return 1;
                                })
                        )

                        // /motogp hide -> Déclenche l'animation de sortie fluide
                        .then(Commands.literal("hide")
                                .executes(context -> {
                                    MotoGPConfig hideConfig = new MotoGPConfig();
                                    hideConfig.active = false;
                                    ModNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new PacketApplyMotoGPSettings(hideConfig));
                                    return 1;
                                })
                        )
                        // /motogp {class} {gp} {session}
                        .then(Commands.argument("class", StringArgumentType.word())
                                .then(Commands.argument("gp", StringArgumentType.word())
                                        .then(Commands.argument("session", StringArgumentType.word())
                                                .executes(context -> {
                                                    String className = StringArgumentType.getString(context, "class");
                                                    String gp = StringArgumentType.getString(context, "gp");
                                                    String session = StringArgumentType.getString(context, "session");

                                                    ModNetwork.CHANNEL.send(
                                                            PacketDistributor.ALL.noArg(),
                                                            new PacketTriggerMotoGP(className, gp, session)
                                                    );
                                                    return 1;
                                                })
                                        )
                                )
                        )
        );
    }
}