package com.creepergreg.mmcustomservermod.logic;

import com.creepergreg.mmcustomservermod.client.BlockifyConfig;
import com.google.gson.Gson;

import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class ImageApiService {
    private static final Gson GSON = new Gson();

    public static CompletableFuture<Boolean> ping() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String urlStr = BlockifyConfig.API_URL + "?action=ping";
                HttpURLConnection conn = openConnection(urlStr, false);
                if (conn.getResponseCode() == 200) {
                    try (InputStreamReader reader = new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8)) {
                        ApiResponse res = GSON.fromJson(reader, ApiResponse.class);
                        return res != null && res.isSuccess();
                    }
                }
            } catch (Exception e) {
                System.err.println("[MMCustomMod] Erreur Ping API : " + e.getMessage());
            }
            return false;
        });
    }

    public static CompletableFuture<List<ImageData>> fetchImagesForPlayer(String playerName) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String encodedPlayer = URLEncoder.encode(playerName != null ? playerName : "", StandardCharsets.UTF_8.name());
                String urlStr = BlockifyConfig.API_URL + "?action=list&player=" + encodedPlayer;

                HttpURLConnection conn = openConnection(urlStr, true);
                if (conn.getResponseCode() == 200) {
                    try (InputStreamReader reader = new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8)) {
                        return normalizeAndExtract(GSON.fromJson(reader, ApiResponse.class));
                    }
                }
            } catch (Exception e) {
                System.err.println("[MMCustomMod] Erreur récupération images : " + e.getMessage());
            }
            return Collections.emptyList();
        });
    }

    private static List<ImageData> normalizeAndExtract(ApiResponse res) {
        if (res == null || !res.isSuccess()) return Collections.emptyList();
        List<ImageData> list = res.getImages();
        for (ImageData img : list) {
            if (img != null && img.getUrl() != null) {
                img.setUrl(BlockifyConfig.resolveRelativeUrl(img.getUrl()));
            }
        }
        return list;
    }

    private static HttpURLConnection openConnection(String urlStr, boolean withModKey) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("GET");
        conn.setRequestProperty("User-Agent", "MMCustomMod/2.0");
        if (withModKey) {
            conn.setRequestProperty("X-API-Key", BlockifyConfig.API_KEY);
        }
        conn.setConnectTimeout(6000);
        conn.setReadTimeout(6000);
        return conn;
    }
}