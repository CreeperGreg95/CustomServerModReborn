package com.creepergreg.mmcustomservermod.motogp.client;

import net.minecraft.client.audio.AudioStreamManager;
import net.minecraft.client.audio.IAudioStream;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.Sound;
import net.minecraft.client.audio.SoundEventAccessor;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/** Only on the physical client. Does not modify Blockify, ambient or vanilla sounds. */
@Mod.EventBusSubscriber(modid = "minecraftmodde", value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MotoGPSoundVolumeHandler {
    private MotoGPSoundVolumeHandler() { }

    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        ISound original = event.getResultSound();
        if (original == null || original instanceof VolumeAdjustedSound || original instanceof MotoGPAudioManager.ManagedMusic) return;
        if (!isMotoGPSound(event.getName(), original)) return;
        event.setResultSound(new VolumeAdjustedSound(original));
    }

    private static boolean isMotoGPSound(String eventName, ISound sound) {
        if (matches(eventName)) return true;
        ResourceLocation eventId = sound.getLocation();
        if (eventId != null && matches(eventId.getPath())) return true;
        // When sounds.json uses a different event name from the .ogg filename.
        Sound resolved = sound.getSound();
        return resolved != null && resolved.getLocation() != null
                && matches(resolved.getLocation().getPath());
    }

    private static boolean matches(String value) {
        if (value == null) return false;
        String path = value.toLowerCase(Locale.ROOT);
        int colon = path.indexOf(':');
        if (colon >= 0) path = path.substring(colon + 1);
        int slash = path.lastIndexOf('/');
        String filename = path.substring(slash + 1);
        return filename.startsWith("mgp") || filename.startsWith("-mgp");
    }

    /** Delegates every sound property, changing only its volume. */
    private static final class VolumeAdjustedSound implements ISound {
        private final ISound sound;

        private VolumeAdjustedSound(ISound sound) { this.sound = sound; }

        @Override public ResourceLocation getLocation() { return sound.getLocation(); }
        @Override public SoundEventAccessor resolve(SoundHandler handler) { return sound.resolve(handler); }
        @Override public Sound getSound() { return sound.getSound(); }
        @Override public SoundCategory getSource() { return sound.getSource(); }
        @Override public boolean isLooping() { return sound.isLooping(); }
        @Override public boolean isRelative() { return sound.isRelative(); }
        @Override public int getDelay() { return sound.getDelay(); }
        @Override public float getVolume() { return sound.getVolume() * MotoGPSoundVolumeSettings.getVolume(); }
        @Override public float getPitch() { return sound.getPitch(); }
        @Override public double getX() { return sound.getX(); }
        @Override public double getY() { return sound.getY(); }
        @Override public double getZ() { return sound.getZ(); }
        @Override public AttenuationType getAttenuation() { return sound.getAttenuation(); }
        @Override public boolean canPlaySound() { return sound.canPlaySound(); }
        @Override public boolean canStartSilent() { return sound.canStartSilent(); }
        @Override public CompletableFuture<IAudioStream> getStream(AudioStreamManager buffers, Sound resolved, boolean looping) {
            return sound.getStream(buffers, resolved, looping);
        }
    }
}
