package com.creepergreg.mmcustomservermod.logic;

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
    public static final String API_BASE = "https://minecraftmodde.creepergreg951.eu/api.php";
    public static final String API_KEY = "675ca511307bf1ecd6df4142308cd3fa7132e6a6"; // Remplacez par votre clé secrète

    private static final Gson GSON = new Gson();

    /**
     * Vérifie l'état de la connexion (Action: ping)
     */
    public static CompletableFuture<Boolean> ping() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String urlStr = API_BASE + "?key=" + API_KEY + "&action=ping";
                HttpURLConnection conn = openConnection(urlStr);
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

    /**
     * Récupère la liste des images pour un joueur donné (Action: list)
     */
    public static CompletableFuture<List<ImageData>> fetchImagesForPlayer(String playerName) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String encodedPlayer = URLEncoder.encode(playerName, StandardCharsets.UTF_8.name());
                String urlStr = API_BASE + "?key=" + API_KEY + "&action=list&player=" + encodedPlayer;

                HttpURLConnection conn = openConnection(urlStr);
                if (conn.getResponseCode() == 200) {
                    try (InputStreamReader reader = new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8)) {
                        ApiResponse res = GSON.fromJson(reader, ApiResponse.class);
                        if (res != null && res.isSuccess()) {
                            return res.getImages();
                        }
                    }
                }
            } catch (Exception e) {
                System.err.println("[MMCustomMod] Erreur récupération images : " + e.getMessage());
            }
            return Collections.emptyList();
        });
    }

    private static HttpURLConnection openConnection(String urlStr) throws Exception {
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setRequestProperty("User-Agent", "MMCustomMod/1.0");
        conn.setConnectTimeout(6000);
        conn.setReadTimeout(6000);
        return conn;
    }
}