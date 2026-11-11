package com.creepergreg.mmcustomservermod.motogp.client;

import net.minecraft.client.Minecraft;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Properties;

/** Client-only preference; independent from server game rules. */
public final class MotoGPHudScaleSettings {
    private static float scale = 1.0f;
    private static boolean loaded;
    private MotoGPHudScaleSettings() { }

    public static float getScale() {
        if (!loaded) load();
        return scale;
    }

    public static void setScale(float value) {
        if (!loaded) load();
        scale = Math.max(0.55f, Math.min(1.50f, value));
        save();
    }

    private static File path() {
        return new File(new File(Minecraft.getInstance().gameDirectory, "config"), "minecraftmodde_hud.properties");
    }

    private static void load() {
        loaded = true;
        try (FileInputStream in = new FileInputStream(path())) {
            Properties p = new Properties();
            p.load(in);
            scale = Math.max(0.55f, Math.min(1.50f, Float.parseFloat(p.getProperty("hudScale", "1.0"))));
        } catch (Exception ignored) { scale = 1.0f; }
    }

    private static void save() {
        try {
            File f = path();
            File parent = f.getParentFile();
            if (!parent.isDirectory() && !parent.mkdirs()) return;
            Properties p = new Properties();
            p.setProperty("hudScale", Float.toString(scale));
            try (FileOutputStream out = new FileOutputStream(f)) { p.store(out, "MotoGP client HUD scale"); }
        } catch (Exception ignored) { }
    }
}
