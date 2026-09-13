package com.creepergreg.mmcustomservermod.client;

import com.creepergreg.mmcustomservermod.MMCustomMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.NativeImage;
import net.minecraft.util.ResourceLocation;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public class OnlineImageManager {
    private static final String ALLOWED_DOMAIN = "https://minecraftmodde.creepergreg951.eu/";

    private static final Map<String, ResourceLocation> TEXTURE_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> PENDING_DOWNLOADS = new ConcurrentHashMap<>();

    public static ResourceLocation getOrLoadTexture(String fullImageUrl) {
        if (fullImageUrl == null || fullImageUrl.trim().isEmpty()) return null;

        if (!fullImageUrl.startsWith(ALLOWED_DOMAIN)) {
            return null;
        }

        if (TEXTURE_CACHE.containsKey(fullImageUrl)) {
            return TEXTURE_CACHE.get(fullImageUrl);
        }

        if (PENDING_DOWNLOADS.putIfAbsent(fullImageUrl, true) == null) {
            CompletableFuture.supplyAsync(() -> downloadImage(fullImageUrl))
                    .thenAcceptAsync(nativeImage -> {
                        if (nativeImage != null) {
                            DynamicTexture dynamicTexture = new DynamicTexture(nativeImage);
                            String textureKey = "web_img_" + Math.abs(fullImageUrl.hashCode());
                            ResourceLocation resLoc = new ResourceLocation(MMCustomMod.MOD_ID, textureKey);

                            Minecraft.getInstance().getTextureManager().register(resLoc, dynamicTexture);
                            TEXTURE_CACHE.put(fullImageUrl, resLoc);
                        }
                        PENDING_DOWNLOADS.remove(fullImageUrl);
                    }, Minecraft.getInstance());
        }

        return null;
    }

    private static NativeImage downloadImage(String urlString) {
        try {
            URL url = new URL(urlString);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestProperty("User-Agent", "MMCustomMod/1.0");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.connect();

            if (conn.getResponseCode() == 200) {
                try (InputStream in = conn.getInputStream()) {
                    return NativeImage.read(in);
                }
            }
        } catch (Exception e) {
            System.err.println("[MMCustomMod] Erreur téléchargement image : " + e.getMessage());
        }
        return null;
    }
}