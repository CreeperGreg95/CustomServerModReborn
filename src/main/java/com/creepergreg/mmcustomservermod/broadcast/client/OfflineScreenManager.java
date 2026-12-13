package com.creepergreg.mmcustomservermod.broadcast.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.NativeImage;
import net.minecraft.util.ResourceLocation;

public class OfflineScreenManager {

    private static NativeImage mireImage = null;
    private static DynamicTexture dynamicTexture = null;
    private static ResourceLocation textureLocation = null;
    private static long lastPulseMs = 0L;
    private static boolean pulseState = false;

    private static final int W = 320;
    private static final int H = 180;

    // Palette MotoGP™ officielle
    private static final int COLOR_BG_DARK    = 0xFF121418; // Noir asphalte carbone
    private static final int COLOR_CARBON     = 0xFF181A20; // Trame carbone
    private static final int COLOR_MGP_RED    = 0xFFE10600; // Rouge officiel MotoGP™
    private static final int COLOR_RED_DARK   = 0xFF8A0000;
    private static final int COLOR_WHITE      = 0xFFFFFFFF;
    private static final int COLOR_GRAY_TEXT  = 0xFFA0A6B2;

    public static void init() {
        if (mireImage == null) {
            mireImage = new NativeImage(W, H, false);
            buildBaseMotoGPGraphic();
            dynamicTexture = new DynamicTexture(mireImage);
            textureLocation = Minecraft.getInstance().getTextureManager().register("broadcast_motogp_standby", dynamicTexture);
        }
    }

    private static void buildBaseMotoGPGraphic() {
        // 1. Fond Carbone texturé
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                boolean stripe = ((x + y) / 3) % 2 == 0;
                mireImage.setPixelRGBA(x, y, stripe ? COLOR_CARBON : COLOR_BG_DARK);
            }
        }

        // 2. Bandeau supérieur MotoGP™ Red
        for (int y = 0; y < 14; y++) {
            for (int x = 0; x < W; x++) {
                mireImage.setPixelRGBA(x, y, COLOR_MGP_RED);
            }
        }

        // 3. Double chevron aérodynamique MotoGP™ (accent rouge bas-droit)
        for (int y = H - 24; y < H; y++) {
            int startX = W - 70 + (H - y) * 2;
            for (int x = Math.max(0, startX); x < W; x++) {
                mireImage.setPixelRGBA(x, y, (y > H - 12) ? COLOR_MGP_RED : COLOR_RED_DARK);
            }
        }

        // 4. Liseré technique gris inférieur
        for (int x = 0; x < W - 80; x++) {
            mireImage.setPixelRGBA(x, H - 4, COLOR_GRAY_TEXT);
        }
    }

    public static ResourceLocation getOfflineTexture(String circuitId) {
        if (textureLocation == null) {
            init();
        }

        long now = System.currentTimeMillis();
        // Pulsation du voyant d'attente signal toutes les 600ms
        if (now - lastPulseMs > 600) {
            pulseState = !pulseState;
            lastPulseMs = now;

            // Voyant circulaire animé
            int ledColor = pulseState ? COLOR_MGP_RED : 0xFF353842;
            for (int dy = -3; dy <= 3; dy++) {
                for (int dx = -3; dx <= 3; dx++) {
                    if (dx * dx + dy * dy <= 9) {
                        mireImage.setPixelRGBA(24 + dx, 28 + dy, ledColor);
                    }
                }
            }
            dynamicTexture.upload();
        }

        return textureLocation;
    }
}