package com.creepergreg.mmcustomservermod.client.gui;

import com.creepergreg.mmcustomservermod.tileentity.ScreenTileEntity;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Bridge client exclusif pour l'ecran de configuration des ScreenBlock/ScreenPartBlock.
 * La classe n'est jamais chargee lors de l'enregistrement des blocs sur serveur dedie.
 */
@OnlyIn(Dist.CLIENT)
public final class ScreenClientAccess {
    private ScreenClientAccess() { }

    public static void open(ScreenTileEntity screen) {
        Minecraft.getInstance().setScreen(new ScreenConfigScreen(screen));
    }
}
