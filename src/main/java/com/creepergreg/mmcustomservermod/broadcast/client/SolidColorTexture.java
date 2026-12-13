package com.creepergreg.mmcustomservermod.broadcast.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.NativeImage;
import net.minecraft.util.ResourceLocation;

public class SolidColorTexture {
    private static ResourceLocation whiteTex = null;

    public static ResourceLocation get() {
        if (whiteTex == null) {
            NativeImage img = new NativeImage(1, 1, false);
            img.setPixelRGBA(0, 0, 0xFFFFFFFF);
            DynamicTexture dyn = new DynamicTexture(img);
            whiteTex = Minecraft.getInstance().getTextureManager().register("broadcast_solid_white", dyn);
        }
        return whiteTex;
    }
}