package com.creepergreg.mmcustomservermod.client;

import com.creepergreg.mmcustomservermod.blockify.BlockifyAudioPlayer;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class BlockifyHudOverlay {

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;

        BlockifyAudioPlayer player = BlockifyAudioPlayer.INSTANCE;
        if (!player.isPlaying()) return;

        MatrixStack matrix = event.getMatrixStack();

        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();

        // 1. Titre et Artiste en haut à droite (Optionnel : vous pouvez aussi le laisser permanent ou le conditionner)
        if (player.getCurrentTrack() != null) {
            String trackInfo = "♪ " + player.getCurrentTrack().title + " - " + player.getCurrentTrack().composer;
            mc.font.draw(matrix, new StringTextComponent(TextFormatting.GREEN + trackInfo),
                    screenWidth - mc.font.width(trackInfo) - 10, 10, 0x1ED760);
        }

        // 2. Paroles synchronisées (au centre, au-dessus de la hotbar) contrôlées par le bouton [ST]
        if (BlockifyConfig.SHOW_SUBTITLES) { // <-- Utilise la variable du bouton ST
            player.tickLyrics();
            String lyric = player.getActiveLyricText();
            if (!lyric.isEmpty()) {
                int lyricWidth = mc.font.width(lyric);
                mc.font.draw(matrix, new StringTextComponent(TextFormatting.YELLOW + "" + TextFormatting.BOLD + lyric),
                        (screenWidth - lyricWidth) / 2.0f, screenHeight - 68, 0xFFFFFF);
            }
        }
    }
}
