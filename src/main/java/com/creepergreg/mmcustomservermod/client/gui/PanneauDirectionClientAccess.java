package com.creepergreg.mmcustomservermod.client.gui;

import com.creepergreg.mmcustomservermod.tileentity.PanneauDirectionTileEntity;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Acces a l'interface du panneau, uniquement cote client.
 * Ne jamais appeler cette classe depuis une initialisation commune ou serveur.
 */
@OnlyIn(Dist.CLIENT)
public final class PanneauDirectionClientAccess {
    private PanneauDirectionClientAccess() {}

    public static void open(PanneauDirectionTileEntity tile) {
        Minecraft.getInstance().setScreen(new PanneauDirectionScreen(tile));
    }
}
