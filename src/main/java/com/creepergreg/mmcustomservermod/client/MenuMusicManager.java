package com.creepergreg.mmcustomservermod.client;

import com.creepergreg.mmcustomservermod.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SimpleSound;
import net.minecraft.client.gui.screen.MainMenuScreen;
import net.minecraft.util.SoundCategory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = "minecraftmodde")
public class MenuMusicManager {

    private static ISound menuMusic = null;
    private static boolean wasInMenu = false;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        // On agit seulement en fin de tick pour éviter les doubles appels
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getInstance();
        // Sécurité : on attend que le jeu soit prêt
        if (mc.getSoundManager() == null) return;

        boolean inMenu = mc.level == null && mc.screen != null;

        if (inMenu) {
            // Réprimer le MusicManager vanilla à chaque tick
            // (sinon il relance sa propre musique après son délai interne)
            mc.getMusicManager().stopPlaying();

            // Lancer notre musique si elle n'est pas déjà active
            if (menuMusic == null || !mc.getSoundManager().isActive(menuMusic)) {
                menuMusic = new SimpleSound(
                        ModSounds.MENU_MUSIC.getLocation(),
                        SoundCategory.MUSIC,
                        1.0F,   // volume
                        1.0F,   // pitch
                        true,   // ← boucle infinie
                        0,      // délai de départ (0 = immédiat)
                        ISound.AttenuationType.NONE,
                        0.0D, 0.0D, 0.0D,
                        true    // global (pas de position 3D)
                );
                mc.getSoundManager().play(menuMusic);
            }

        } else if (wasInMenu) {
            // On vient de quitter le menu → on stoppe proprement
            if (menuMusic != null) {
                mc.getSoundManager().stop(menuMusic);
                menuMusic = null;
            }
        }

        wasInMenu = inMenu;
    }
}