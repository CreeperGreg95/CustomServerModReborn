package com.creepergreg.mmcustomservermod.motogp.hud.common;

public class HudAnimationController {

    private static boolean active    = false;
    private static boolean isHiding  = false;
    private static long showTime     = 0L;
    private static long hideTime     = 0L;

    public static void show() {
        active   = true;
        isHiding = false;
        showTime = System.currentTimeMillis();
        hideTime = 0L;
    }

    public static void hide() {
        if (active && !isHiding) {
            isHiding = true;
            hideTime = System.currentTimeMillis();
        }
    }

    public static boolean isVisible() {
        if (!active) return false;
        // La fermeture complète prend 2.4s (badge puis watermark)
        if (isHiding && (System.currentTimeMillis() - hideTime) > 2400L) {
            active   = false;
            isHiding = false;
            return false;
        }
        return true;
    }

    public static boolean isClosing() {
        return isVisible() && isHiding;
    }

    public static float towerProgress() {
        long now = System.currentTimeMillis();
        float t = isHiding ? 1f - (now - hideTime) / 550f : (now - showTime) / 550f;
        return easeInOutCubic(t);
    }

    public static float getWatermarkAlpha() {
        if (!isVisible()) return 0f;
        long now = System.currentTimeMillis();
        if (isHiding) {
            long hideElapsed = now - hideTime;
            // Reste visible pendant tout le repli du badge (0 à 1850ms)
            if (hideElapsed < 1850L) return 0.70f;
            // Disparition en fondu après le badge (1850 à 2350ms)
            float p = (hideElapsed - 1850f) / 500f;
            return Math.max(0f, 0.70f * (1f - easeInCubic(p)));
        }
        // Apparition immédiate lors du show (0 à 400ms)
        float p = (now - showTime) / 400f;
        return Math.min(0.70f, 0.70f * easeOutCubic(p));
    }

    public static float easeOutCubic(float x) {
        float f = Math.max(0f, Math.min(1f, x));
        return (float)(1.0 - Math.pow(1.0 - f, 3));
    }

    public static float easeInCubic(float x) {
        float f = Math.max(0f, Math.min(1f, x));
        return f * f * f;
    }

    public static float easeInOutCubic(float x) {
        float f = Math.max(0f, Math.min(1f, x));
        return f < 0.5f ? 4f * f * f : 1f - (float)Math.pow(-2f * f + 2f, 3) / 2f;
    }
}