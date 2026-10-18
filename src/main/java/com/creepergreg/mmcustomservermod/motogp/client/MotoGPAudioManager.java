package com.creepergreg.mmcustomservermod.motogp.client;

import com.creepergreg.mmcustomservermod.MMCustomMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SimpleSound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MMCustomMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class MotoGPAudioManager {

    public static final ResourceLocation SOUND_NO_LIVE  = new ResourceLocation("minecraftmodde", "mgp_no_live");
    public static final ResourceLocation SOUND_OPENING  = new ResourceLocation("minecraftmodde", "mgp_opening_sequence");

    private static ISound activeTrack = null;
    private static ResourceLocation currentTrackId = null;

    private static float currentVolume = 1.0f;
    private static float targetVolume = 1.0f;
    private static float fadeSpeed = 0.05f;
    private static ResourceLocation nextTrackAfterFade = null;

    // Empêche tout lancement audio avant que le joueur soit stabilisé en jeu
    private static boolean allowBroadcastMusic = false;

    // ── ÉVÉNEMENTS RÉSEAU CLIENT (LOGIN / LOGOUT) ────────────────────────────
    @SubscribeEvent
    public static void onClientLoggedIn(ClientPlayerNetworkEvent.LoggedInEvent event) {
        // À la connexion sur une map / serveur : pas de musique automatique !
        allowBroadcastMusic = false;
        stopActiveTrackInstant();
    }

    @SubscribeEvent
    public static void onClientLoggedOut(ClientPlayerNetworkEvent.LoggedOutEvent event) {
        allowBroadcastMusic = false;
        stopActiveTrackInstant();
    }

    // ── 1. SUPPRESSION RADICALE DE TOUS LES BRUITS PARASITES DU MONDE ─────────
    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        if (currentTrackId != null) {
            ResourceLocation soundLoc = event.getSound() != null ? event.getSound().getLocation() : null;
            if (soundLoc != null) {
                if (!soundLoc.equals(SOUND_NO_LIVE) && !soundLoc.equals(SOUND_OPENING)) {
                    event.setResultSound(null);
                }
            }
        }
    }

    // ── 2. GESTION DES FONDUS ET DÉTECTION DE FIN DU MORCEAU (NON BOUCLÉ) ──────
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;

        // Une fois le monde et le joueur pleinement chargés, on autorise les futures transitions en direct
        if (!allowBroadcastMusic && mc.level != null && mc.player != null && mc.player.tickCount > 40) {
            allowBroadcastMusic = true;
        }

        if (activeTrack != null && !mc.getSoundManager().isActive(activeTrack)) {
            activeTrack = null;
            currentTrackId = null;
        }

        if (currentTrackId != null && activeTrack != null) {
            if (currentVolume > targetVolume) {
                currentVolume = Math.max(0.0f, currentVolume - fadeSpeed);
                if (currentVolume <= 0.0f) {
                    stopActiveTrackInstant();
                    if (nextTrackAfterFade != null) {
                        ResourceLocation toPlay = nextTrackAfterFade;
                        nextTrackAfterFade = null;
                        playTrackInstant(toPlay);
                    }
                }
            } else if (currentVolume < targetVolume) {
                currentVolume = Math.min(1.0f, currentVolume + fadeSpeed);
            }
        }
    }

    public static void playNoLive() {
        // Bloque le lancement si le joueur vient de charger la map ou rejoint en cours de session
        if (!allowBroadcastMusic) return;
        if (currentTrackId != null && currentTrackId.equals(SOUND_NO_LIVE)) return;
        crossFadeTo(SOUND_NO_LIVE, 0.06f);
    }

    public static void playOpeningSequence() {
        if (!allowBroadcastMusic) return;
        if (currentTrackId != null && currentTrackId.equals(SOUND_OPENING)) return;
        crossFadeTo(SOUND_OPENING, 0.05f);
    }

    public static void crossFadeTo(ResourceLocation track, float speed) {
        fadeSpeed = speed;
        if (activeTrack != null) {
            nextTrackAfterFade = track;
            targetVolume = 0.0f;
        } else {
            playTrackInstant(track);
        }
    }

    public static void stopAll(float speed) {
        fadeSpeed = speed;
        nextTrackAfterFade = null;
        targetVolume = 0.0f;
    }

    private static void playTrackInstant(ResourceLocation track) {
        stopActiveTrackInstant();
        Minecraft mc = Minecraft.getInstance();

        mc.getMusicManager().stopPlaying();
        mc.getSoundManager().stop(null, SoundCategory.AMBIENT);
        mc.getSoundManager().stop(null, SoundCategory.WEATHER);
        mc.getSoundManager().stop(null, SoundCategory.NEUTRAL);
        mc.getSoundManager().stop(null, SoundCategory.PLAYERS);
        mc.getSoundManager().stop(null, SoundCategory.HOSTILE);
        mc.getSoundManager().stop(null, SoundCategory.BLOCKS);

        currentTrackId = track;
        currentVolume = 0.05f;
        targetVolume = 1.0f;

        activeTrack = new SimpleSound(
                track,
                SoundCategory.RECORDS,
                1.0F, 1.0F,
                false,
                0,
                ISound.AttenuationType.NONE,
                0.0, 0.0, 0.0,
                true
        );

        mc.getSoundManager().play(activeTrack);
    }

    public static void stopActiveTrackInstant() {
        if (activeTrack != null) {
            try {
                Minecraft.getInstance().getSoundManager().stop(activeTrack);
            } catch (Exception ignored) {}
            activeTrack = null;
        }
        currentTrackId = null;
    }

    public static boolean isPlayingTrack(ResourceLocation track) {
        return currentTrackId != null && currentTrackId.equals(track);
    }

    public static void enableMusicAfterExplicitAction() {
        allowBroadcastMusic = true;
    }
}