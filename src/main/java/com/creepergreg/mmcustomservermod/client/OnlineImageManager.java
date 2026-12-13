package com.creepergreg.mmcustomservermod.client;

import com.creepergreg.mmcustomservermod.MMCustomMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.NativeImage;
import net.minecraft.util.ResourceLocation;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public class OnlineImageManager {
    private static final Map<String, ResourceLocation> TEXTURE_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> PENDING_DOWNLOADS = new ConcurrentHashMap<>();

    public static ResourceLocation getOrLoadTexture(String imageUrlOrPath) {
        if (imageUrlOrPath == null || imageUrlOrPath.trim().isEmpty()) return null;

        String fullImageUrl = BlockifyConfig.resolveRelativeUrl(imageUrlOrPath);
        String allowedBase = BlockifyConfig.getSiteBaseUrl();
        if (!fullImageUrl.startsWith(allowedBase)) {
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
            conn.setRequestProperty("User-Agent", "MMCustomMod/2.0");
            conn.setRequestProperty("X-API-Key", BlockifyConfig.API_KEY);
            if (Minecraft.getInstance().player != null) {
                conn.setRequestProperty("X-Player", Minecraft.getInstance().player.getGameProfile().getName());
            }
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.connect();

            if (conn.getResponseCode() == 200) {
                byte[] rawBytes;
                try (InputStream in = conn.getInputStream();
                     ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                    byte[] buf = new byte[8192];
                    int len;
                    while ((len = in.read(buf)) != -1) {
                        baos.write(buf, 0, len);
                    }
                    rawBytes = baos.toByteArray();
                }

                try (ByteArrayInputStream bais = new ByteArrayInputStream(rawBytes)) {
                    return NativeImage.read(bais);
                } catch (Exception pngFailed) {
                    try (ByteArrayInputStream imgIn = new ByteArrayInputStream(rawBytes)) {
                        BufferedImage buffered = ImageIO.read(imgIn);
                        if (buffered != null) {
                            ByteArrayOutputStream pngOut = new ByteArrayOutputStream();
                            ImageIO.write(buffered, "PNG", pngOut);
                            try (ByteArrayInputStream pngIn = new ByteArrayInputStream(pngOut.toByteArray())) {
                                return NativeImage.read(pngIn);
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[MMCustomMod] Erreur téléchargement image : " + e.getMessage());
        }
        return null;
    }
}