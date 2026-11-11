package com.creepergreg.mmcustomservermod.client;

import com.creepergreg.mmcustomservermod.blockify.BlockifyApiClient;
import com.creepergreg.mmcustomservermod.blockify.BlockifyAudioPlayer;
import com.creepergreg.mmcustomservermod.blockify.BlockifyTrack;
import com.creepergreg.mmcustomservermod.client.gui.BlockifyScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;

@Mod.EventBusSubscriber(modid = "minecraftmodde", value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BlockifyClientCommands {
    private static boolean openNextTick = false;

    private BlockifyClientCommands() {}

    @SubscribeEvent
    public static void onChat(ClientChatEvent event) {
        String raw = event.getMessage();
        if (raw == null) return;
        String trimmed = raw.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (!(lower.equals("/blockify") || lower.startsWith("/blockify "))) return;

        // Ne transmet pas au serveur une action qui doit tourner localement.
        event.setCanceled(true);
        String args = trimmed.substring("/blockify".length()).trim();

        if (args.isEmpty() || args.equalsIgnoreCase("gui")) {
            openNextTick = true;
        } else if (args.equalsIgnoreCase("stop")) {
            BlockifyAudioPlayer.INSTANCE.stop();
            feedback("§c[Blockify] Musique arrêtée.");
        } else if (args.equalsIgnoreCase("play") ||
                args.toLowerCase(Locale.ROOT).startsWith("play ")) {
            String filter = args.length() <= 4 ? "" : args.substring(4).trim();
            play(filter);
        } else {
            feedback("§e[Blockify] Usage : /blockify [gui|stop|play <recherche>]");
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !openNextTick) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            openNextTick = false;
            return;
        }
        // Le chat doit etre ferme avant de passer au GUI.
        if (mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screen.ChatScreen)) return;
        openNextTick = false;
        mc.setScreen(new BlockifyScreen());
    }

    private static void play(String filter) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        String playerName = mc.player.getName().getString();
        feedback("§7[Blockify] Recherche sur le site...");
        BlockifyApiClient.fetchTracks(playerName, "", 0).whenComplete((tracks, error) -> {
            mc.tell(() -> {
                if (mc.player == null) return;
                if (error != null) {
                    feedback("§c[Blockify] Erreur de recherche : " + error.getMessage());
                    return;
                }
                if (tracks == null || tracks.isEmpty()) {
                    feedback("§c[Blockify] Aucune musique trouvée.");
                    return;
                }
                BlockifyTrack target = tracks.get(0);
                if (!filter.isEmpty()) {
                    target = null;
                    for (BlockifyTrack track : tracks) {
                        if (track.title.toLowerCase(Locale.ROOT).contains(filter.toLowerCase(Locale.ROOT))
                                || track.composer.toLowerCase(Locale.ROOT).contains(filter.toLowerCase(Locale.ROOT))) {
                            target = track;
                            break;
                        }
                    }
                }
                if (target == null) {
                    feedback("§c[Blockify] Aucun résultat pour : " + filter);
                    return;
                }
                BlockifyAudioPlayer.INSTANCE.play(target);
                feedback("§a[Blockify] Lecture de : §f" + target.title +
                        " §7(" + target.composer + ")");
            });
        });
    }

    private static void feedback(String message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.sendMessage(new StringTextComponent(message), mc.player.getUUID());
        }
    }
}
