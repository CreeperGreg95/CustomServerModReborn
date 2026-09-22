package com.creepergreg.mmcustomservermod.logic;

import com.creepergreg.mmcustomservermod.blockify.BlockifyApiClient;
import com.creepergreg.mmcustomservermod.blockify.BlockifyAudioPlayer;
import com.creepergreg.mmcustomservermod.blockify.BlockifyTrack;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;

public class BlockifyCommand {

    public static void register(CommandDispatcher<CommandSource> dispatcher) {
        dispatcher.register(Commands.literal("blockify")
                .executes(ctx -> {
                    // Ouvre le GUI si tapé sans argument
                    openGui();
                    return 1;
                })
                .then(Commands.literal("gui").executes(ctx -> {
                    openGui();
                    return 1;
                }))
                .then(Commands.literal("stop").executes(ctx -> {
                    BlockifyAudioPlayer.INSTANCE.stop();
                    ctx.getSource().sendSuccess(new StringTextComponent(TextFormatting.RED + "[Blockify] Musique arrêtée."), false);
                    return 1;
                }))
                // /blockify play [recherche optionnelle]
                .then(Commands.literal("play")
                        .executes(ctx -> {
                            playSong(ctx.getSource(), "");
                            return 1;
                        })
                        .then(Commands.argument("query", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    String query = StringArgumentType.getString(ctx, "query");
                                    playSong(ctx.getSource(), query);
                                    return 1;
                                })
                        )
                )
        );
    }

    private static void openGui() {
        net.minecraft.client.Minecraft.getInstance().tell(() -> {
            net.minecraft.client.Minecraft.getInstance().setScreen(new com.creepergreg.mmcustomservermod.client.gui.BlockifyScreen());
        });
    }

    private static void playSong(CommandSource source, String filter) {
        String player = source.getTextName();
        source.sendSuccess(new StringTextComponent(TextFormatting.GRAY + "[Blockify] Recherche sur le site..."), false);

        BlockifyApiClient.fetchTracks(player, "", 0).thenAccept(tracks -> {
            if (tracks.isEmpty()) {
                source.sendFailure(new StringTextComponent("[Blockify] Aucune musique trouvée sur le site."));
                return;
            }

            BlockifyTrack target = tracks.get(0);
            if (!filter.isEmpty()) {
                boolean found = false;
                for (BlockifyTrack t : tracks) {
                    if (t.title.toLowerCase().contains(filter.toLowerCase()) || t.composer.toLowerCase().contains(filter.toLowerCase())) {
                        target = t;
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    source.sendFailure(new StringTextComponent("[Blockify] Aucun résultat pour : " + filter));
                    return;
                }
            }

            BlockifyAudioPlayer.INSTANCE.play(target);
            source.sendSuccess(new StringTextComponent(TextFormatting.GREEN + "[Blockify] Lecture de : " + TextFormatting.WHITE + target.title + TextFormatting.GRAY + " (" + target.composer + ")"), false);
        });
    }
}