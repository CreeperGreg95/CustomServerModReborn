package com.creepergreg.mmcustomservermod.motogp.hud.common;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.util.ResourceLocation;

public class HudRenderUtils {

    // ── Polices MotoGP ──────────────────────────────────────────────────────────
    public static final ResourceLocation FONT_SESSION = new ResourceLocation("minecraftmodde", "motogpregular");
    public static final ResourceLocation FONT_GP      = new ResourceLocation("minecraftmodde", "motogptextblack");

    // ── Couleurs officielles broadcast ──────────────────────────────────────────
    public static final int COLOR_BG_DARK   = 0xF00A0A0D; // Fond principal noir TV
    public static final int COLOR_BG_BEVEL  = 0xF0121216; // Fond de la bande biseautée
    public static final int COLOR_RED_MOTOGP = 0xFFE2001A; // Rouge officiel
    public static final int COLOR_FINISH    = 0xFF33FF00; // Vert drapeau à damier
    public static final int COLOR_TEXT_MUTED = 0xFFAAAAAA; // Gris hashtag

    /**
     * Dessine un rectangle avec biseau diagonal sur le coin inférieur droit.
     */
    public static void drawBeveledRect(MatrixStack ms, int x, int y, int width, int height, int bevel, int color) {
        // Rectangle supérieur
        AbstractGui.fill(ms, x, y, x + width, y + height - bevel, color);
        // Lignes inférieures décrémentées pour former la coupe en biseau
        for (int i = 0; i < bevel; i++) {
            AbstractGui.fill(ms, x, y + height - bevel + i, x + width - (i + 1), y + height - bevel + i + 1, color);
        }
    }
}