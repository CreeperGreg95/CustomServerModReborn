package com.creepergreg.mmcustomservermod.blockify;

import com.creepergreg.mmcustomservermod.client.BlockifyConfig;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;

import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class BlockifyApiClient {
    private static final Gson GSON = new Gson();

    private static HttpURLConnection createConnection(String urlStr) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(15000);
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) BlockifyMinecraft/1.0");
        return conn;
    }

    // Surcharge pour les appels avec 1 seul paramètre
    public static CompletableFuture<List<BlockifyTrack>> fetchTracks(String player) {
        return fetchTracks(player, "", 0);
    }

    public static CompletableFuture<List<BlockifyTrack>> fetchTracks(String player, String filterType, int filterId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String encodedPlayer = URLEncoder.encode(player != null ? player : "", "UTF-8");
                String encodedFilter = URLEncoder.encode(filterType != null ? filterType : "", "UTF-8");

                String requestUrl = BlockifyConfig.API_URL + "?action=blockify_tracks&key=" + BlockifyConfig.API_KEY
                        + "&player=" + encodedPlayer + "&filter_type=" + encodedFilter + "&filter_id=" + filterId;

                HttpURLConnection conn = createConnection(requestUrl);

                if (conn.getResponseCode() == 200) {
                    JsonObject root = GSON.fromJson(new InputStreamReader(conn.getInputStream(), "UTF-8"), JsonObject.class);
                    if (root.has("success") && root.get("success").getAsBoolean() && root.has("tracks")) {
                        Type listType = new TypeToken<List<BlockifyTrack>>(){}.getType();
                        List<BlockifyTrack> list = GSON.fromJson(root.get("tracks"), listType);
                        return list != null ? list : new ArrayList<>();
                    }
                } else {
                    System.err.println("[Blockify] Erreur HTTP : " + conn.getResponseCode());
                }
            } catch (Exception e) {
                System.err.println("[Blockify] Erreur fetchTracks : " + e.getMessage());
                e.printStackTrace();
            }
            return new ArrayList<>();
        });
    }

    public static CompletableFuture<List<BlockifyLyricLine>> fetchLyrics(int audioId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String requestUrl = BlockifyConfig.API_URL + "?action=blockify_lyrics&key=" + BlockifyConfig.API_KEY + "&id=" + audioId;
                HttpURLConnection conn = createConnection(requestUrl);

                if (conn.getResponseCode() == 200) {
                    JsonObject root = GSON.fromJson(new InputStreamReader(conn.getInputStream(), "UTF-8"), JsonObject.class);
                    if (root.has("success") && root.get("success").getAsBoolean() && root.has("lyrics")) {
                        Type listType = new TypeToken<List<BlockifyLyricLine>>(){}.getType();
                        return GSON.fromJson(root.get("lyrics"), listType);
                    }
                }
            } catch (Exception e) {
                System.err.println("[Blockify] Erreur fetchLyrics : " + e.getMessage());
            }
            return new ArrayList<>();
        });
    }

    public static CompletableFuture<JsonArray> fetchAlbums() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String requestUrl = BlockifyConfig.API_URL + "?action=blockify_albums&key=" + BlockifyConfig.API_KEY;
                HttpURLConnection conn = createConnection(requestUrl);
                if (conn.getResponseCode() == 200) {
                    JsonObject root = GSON.fromJson(new InputStreamReader(conn.getInputStream(), "UTF-8"), JsonObject.class);
                    if (root.has("albums")) return root.getAsJsonArray("albums");
                }
            } catch (Exception ignored) {}
            return new JsonArray();
        });
    }

    public static CompletableFuture<JsonArray> fetchPlaylists(String player) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String encodedPlayer = URLEncoder.encode(player != null ? player : "", "UTF-8");
                String requestUrl = BlockifyConfig.API_URL + "?action=blockify_playlists&key=" + BlockifyConfig.API_KEY + "&player=" + encodedPlayer;
                HttpURLConnection conn = createConnection(requestUrl);
                if (conn.getResponseCode() == 200) {
                    JsonObject root = GSON.fromJson(new InputStreamReader(conn.getInputStream(), "UTF-8"), JsonObject.class);
                    if (root.has("playlists")) return root.getAsJsonArray("playlists");
                }
            } catch (Exception ignored) {}
            return new JsonArray();
        });
    }

    public static void recordPlay(int audioId) {
        CompletableFuture.runAsync(() -> {
            try {
                String url = BlockifyConfig.API_URL + "?action=blockify_record_play&key=" + BlockifyConfig.API_KEY + "&id=" + audioId;
                HttpURLConnection conn = createConnection(url);
                conn.getResponseCode();
            } catch (Exception ignored) {}
        });
    }
}