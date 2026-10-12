package com.creepergreg.mmcustomservermod.motogp.hud;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;

public interface IHudComponent {
    /**
     * Rendu graphique du composant
     */
    void render(MatrixStack ms, Minecraft mc, FontRenderer font, float partialTicks);

    /**
     * Détermine si le composant doit être affiché à l'écran
     */
    boolean isVisible();
}