package com.creepergreg.mmcustomservermod.broadcast.client;

import net.minecraft.client.renderer.texture.Texture;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.resources.IResourceManager;

/**
 * Permet d'utiliser un Framebuffer OpenGL comme une Texture Minecraft standard
 * dans RenderType.entityCutout(...) (compatible Oculus & Rubidium).
 */
public class FboTexture extends Texture {
    private final Framebuffer fbo;

    public FboTexture(Framebuffer fbo) {
        this.fbo = fbo;
        this.id = fbo.getColorTextureId();
    }

    @Override
    public int getId() {
        this.id = fbo.getColorTextureId();
        return this.id;
    }

    @Override
    public void load(IResourceManager manager) {
        // Rien à charger sur le disque : l'image vient du Framebuffer OpenGL
    }
}