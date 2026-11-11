package com.creepergreg.mmcustomservermod.motogp.client;

import net.minecraft.client.Minecraft;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Properties;

/** Preference locale (client) : volume specifique des sons MotoGP, 0..1. */
public final class MotoGPSoundVolumeSettings {
    private static float volume = 0.25f;
    private static boolean loaded;

    private MotoGPSoundVolumeSettings() { }

    public static float getVolume() {
        if (!loaded) load();
        return volume;
    }

    public static void setVolume(float value) {
        if (!loaded) load();
        volume = Math.max(0f, Math.min(1f, value));
        save();
    }

    private static File configFile() {
        return new File(new File(Minecraft.getInstance().gameDirectory, "config"),
                "minecraftmodde_motogp_sound.properties");
    }

    private static void load() {
        loaded = true;
        try (FileInputStream in = new FileInputStream(configFile())) {
            Properties p = new Properties();
            p.load(in);
            volume = Math.max(0f, Math.min(1f, Float.parseFloat(p.getProperty("mgpVolume", "0.25"))));
        } catch (Exception ignored) {
            volume = 0.25f;
        }
    }

    private static void save() {
        try {
            File f = configFile();
            File parent = f.getParentFile();
            if (!parent.isDirectory() && !parent.mkdirs()) return;
            Properties p = new Properties();
            p.setProperty("mgpVolume", Float.toString(volume));
            try (FileOutputStream out = new FileOutputStream(f)) {
                p.store(out, "CustomServerMod MotoGP sound volume");
            }
        } catch (Exception ignored) { }
    }
}
