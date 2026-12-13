package com.creepergreg.mmcustomservermod.motogp.hud.common;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.Style;

public class HudRenderUtils {

    // ── Polices MotoGP ──────────────────────────────────────────────────────────
    public static final ResourceLocation FONT_SESSION = new ResourceLocation("minecraftmodde", "motogpregular");
    public static final ResourceLocation FONT_GP      = new ResourceLocation("minecraftmodde", "motogptextblack");

    // ── Couleurs officielles broadcast ──────────────────────────────────────────
    public static final int COLOR_BG_DARK    = 0xF00A0A0D;
    public static final int COLOR_BG_BEVEL   = 0xF0121216;
    public static final int COLOR_RED_MOTOGP = 0xFFE2001A;
    public static final int COLOR_FINISH     = 0xFF33FF00;
    public static final int COLOR_TEXT_MUTED = 0xFFAAAAAA;

    /**
     * Dessine un rectangle avec biseau diagonal sur le coin inférieur droit.
     */
    public static void drawBeveledRect(MatrixStack ms, int x, int y, int width, int height, int bevel, int color) {
        AbstractGui.fill(ms, x, y, x + width, y + height - bevel, color);
        for (int i = 0; i < bevel; i++) {
            AbstractGui.fill(ms, x, y + height - bevel + i, x + width - (i + 1), y + height - bevel + i + 1, color);
        }
    }

    /**
     * Dessine un triangle gris d'avertissement (pointe vers le haut).
     */
    public static void drawWarningTriangle(MatrixStack ms, int x, int y, int width, int height, int fillColor) {
        int outlineColor = 0xFF0A0A12;
        for (int row = 0; row < height; row++) {
            float ratio = (float) (row + 1) / (float) height;
            int w = Math.max(1, Math.round(width * ratio));
            if (w % 2 == 0 && w < width) w++;
            int rx = x + (width - w) / 2;
            AbstractGui.fill(ms, rx - 1, y + row, rx + w + 1, y + row + 1, outlineColor);
            AbstractGui.fill(ms, rx, y + row, rx + w, y + row + 1, fillColor);
        }
        AbstractGui.fill(ms, x - 1, y + height, x + width + 1, y + height + 1, outlineColor);
    }

    /**
     * Dessine un rond jaune avec un "!" noir au centre pour signaler une Long Lap Penalty.
     */
    public static void drawLlpCircle(MatrixStack ms, FontRenderer font, int x, int y, int diameter, int circleColor, int bangColor) {
        float r = diameter / 2.0f;
        float cx = x + r;
        float cy = y + r;
        for (int py = 0; py < diameter; py++) {
            for (int px = 0; px < diameter; px++) {
                float dx = (px + 0.5f) - r;
                float dy = (py + 0.5f) - r;
                if (dx * dx + dy * dy <= r * r) {
                    AbstractGui.fill(ms, x + px, y + py, x + px + 1, y + py + 1, circleColor);
                }
            }
        }
        StringTextComponent bang = new StringTextComponent("!");
        bang.setStyle(Style.EMPTY.withFont(FONT_GP));
        float scale = diameter <= 9 ? 0.65f : 0.72f;
        int bw = Math.round(font.width(bang) * scale);
        int bh = Math.round(font.lineHeight * scale);
        ms.pushPose();
        ms.translate(x + (diameter - bw) / 2.0f + 0.4f, y + (diameter - bh) / 2.0f + 0.5f, 0);
        ms.scale(scale, scale, 1f);
        font.draw(ms, bang, 0, 0, bangColor);
        ms.popPose();
    }
}