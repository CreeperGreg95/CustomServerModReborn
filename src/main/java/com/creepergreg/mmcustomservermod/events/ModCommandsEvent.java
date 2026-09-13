package com.creepergreg.mmcustomservermod.events;

import com.creepergreg.mmcustomservermod.logic.QuizManager;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// ⚠️ BIEN METTRE LE MODID DE VOTRE MOD ICI (ex: "mmcustomservermod")
@Mod.EventBusSubscriber(modid = "mmcustomservermod", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ModCommandsEvent {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSource> dispatcher = event.getDispatcher();

        dispatcher.register(
                Commands.literal("quiz")
                        .executes(context -> {
                            if (context.getSource().getEntity() instanceof ServerPlayerEntity) {
                                ServerPlayerEntity player = (ServerPlayerEntity) context.getSource().getEntity();

                                // Message direct pour confirmer que la commande fonctionne
                                player.sendMessage(new StringTextComponent("§e[MMS] Connexion au serveur de quiz..."), player.getUUID());

                                // Appel de la logique
                                QuizManager.requestQuiz(player);
                            }
                            return 1;
                        })
        );
    }
}