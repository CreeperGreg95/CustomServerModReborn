package com.creepergreg.mmcustomservermod.blockify;

import com.creepergreg.mmcustomservermod.client.BlockifyConfig;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.lang.reflect.Type;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class BlockifyApiClient {
    private static final Gson GSON = new Gson();
    private static final String USER_AGENT = "BlockifyMinecraft/2.0 (Forge 1.16.5)";

    public static CompletableFuture<List<BlockifyTrack>> fetchTracks(String player) {
        return fetchTracks(player, "", 0);
    }

    public static CompletableFuture<List<BlockifyTrack>> fetchTracks(String player, String filterType, int filterId) {
        return CompletableFuture.supplyAsync(() -> {
            String ft = filterType != null ? filterType : "";
            Map<String, String> params = new HashMap<>();
            if (player != null && !player.isEmpty()) params.put("player", player);
            if (!ft.isEmpty()) params.put("filter_type", ft);
            if (filterId > 0) params.put("filter_id", String.valueOf(filterId));

            DirectHttpResult res = sendRequest("GET", "blockify_tracks", params, null);
            return res.success ? parseTracks(res.json) : new ArrayList<>();
        });
    }

    private static List<BlockifyTrack> parseTracks(JsonObject root) {
        if (root == null || !root.has("tracks") || !root.get("tracks").isJsonArray()) {
            return new ArrayList<>();
        }
        Type listType = new TypeToken<List<BlockifyTrack>>() {}.getType();
        List<BlockifyTrack> list = GSON.fromJson(root.get("tracks"), listType);
        if (list == null) return new ArrayList<>();
        for (BlockifyTrack track : list) {
            if (track != null && track.url != null) {
                track.url = BlockifyConfig.resolveRelativeUrl(track.url);
            }
        }
        return list;
    }

    public static CompletableFuture<List<BlockifyLyricLine>> fetchLyrics(int audioId) {
        return CompletableFuture.supplyAsync(() -> {
            Map<String, String> params = Collections.singletonMap("id", String.valueOf(audioId));
            DirectHttpResult res = sendRequest("GET", "blockify_lyrics", params, null);
            if (res.success && res.json != null && res.json.has("lyrics") && res.json.get("lyrics").isJsonArray()) {
                Type listType = new TypeToken<List<BlockifyLyricLine>>() {}.getType();
                List<BlockifyLyricLine> list = GSON.fromJson(res.json.get("lyrics"), listType);
                return list != null ? list : new ArrayList<>();
            }
            return new ArrayList<>();
        });
    }

    public static CompletableFuture<JsonArray> fetchAlbums() {
        return CompletableFuture.supplyAsync(() -> {
            DirectHttpResult res = sendRequest("GET", "blockify_albums", null, null);
            return res.success ? extractArray(res.json, "albums") : new JsonArray();
        });
    }

    public static CompletableFuture<JsonArray> fetchPlaylists(String player) {
        return CompletableFuture.supplyAsync(() -> {
            Map<String, String> params = (player != null && !player.isEmpty())
                    ? Collections.singletonMap("player", player)
                    : null;
            DirectHttpResult res = sendRequest("GET", "blockify_playlists", params, null);
            return res.success ? extractArray(res.json, "playlists") : new JsonArray();
        });
    }

    public static CompletableFuture<StartPlayResult> startPlay(int audioId, String playerName) {
        if (playerName == null || playerName.isEmpty()) {
            return CompletableFuture.completedFuture(new StartPlayResult(false, "", 0, "Joueur manquant"));
        }
        return CompletableFuture.supplyAsync(() -> {
            JsonObject body = new JsonObject();
            body.addProperty("id", audioId);
            body.addProperty("player", playerName);

            DirectHttpResult res = sendRequest("POST", "blockify_start_play", null, body);
            if (res.success && res.json != null) {
                String token = res.json.has("listen_token") ? res.json.get("listen_token").getAsString() : "";
                int minSec = res.json.has("min_listen_seconds") ? res.json.get("min_listen_seconds").getAsInt() : 30;
                return new StartPlayResult(!token.isEmpty(), token, minSec, "");
            }
            return new StartPlayResult(false, "", 0, res.errorMessage);
        });
    }

    public static CompletableFuture<RecordPlayResult> recordPlay(String listenToken, String playerName) {
        if (listenToken == null || listenToken.isEmpty() || playerName == null || playerName.isEmpty()) {
            return CompletableFuture.completedFuture(new RecordPlayResult(false, 0, 0, "Paramètres manquants"));
        }
        return CompletableFuture.supplyAsync(() -> {
            JsonObject body = new JsonObject();
            body.addProperty("listen_token", listenToken);
            body.addProperty("player", playerName);

            DirectHttpResult res = sendRequest("POST", "blockify_record_play", null, body);
            if (res.success && res.json != null) {
                int emeralds = res.json.has("reward_emeralds") && !res.json.get("reward_emeralds").isJsonNull()
                        ? res.json.get("reward_emeralds").getAsInt()
                        : (res.json.has("emeralds_earned") ? res.json.get("emeralds_earned").getAsInt() : 0);
                int xp = res.json.has("xp_earned") && !res.json.get("xp_earned").isJsonNull()
                        ? res.json.get("xp_earned").getAsInt()
                        : (res.json.has("reward_xp") ? res.json.get("reward_xp").getAsInt() : 0);
                return new RecordPlayResult(true, emeralds, xp, "");
            }
            return new RecordPlayResult(false, 0, 0, res.errorMessage);
        });
    }

    public static CompletableFuture<ApiActionResult> claimMusic(String playerName) {
        if (playerName == null || playerName.isEmpty()) {
            return CompletableFuture.completedFuture(new ApiActionResult(false, "Joueur introuvable.", null));
        }
        return CompletableFuture.supplyAsync(() -> {
            JsonObject body = new JsonObject();
            body.addProperty("player", playerName);

            DirectHttpResult res = sendRequest("POST", "claim_music", null, body);
            if (res.success && res.json != null) {
                int claimed = res.json.has("claimed") && !res.json.get("claimed").isJsonNull()
                        ? res.json.get("claimed").getAsInt()
                        : 0;
                return new ApiActionResult(true, "+" + claimed + " émeraude(s) transférée(s) vers votre portefeuille web !", res.json);
            }
            return new ApiActionResult(false, res.errorMessage, res.json);
        });
    }

    private static DirectHttpResult sendRequest(String method, String action, Map<String, String> params, JsonObject body) {
        HttpURLConnection conn = null;
        try {
            StringBuilder urlBuilder = new StringBuilder(BlockifyConfig.API_URL);
            urlBuilder.append(urlBuilder.indexOf("?") >= 0 ? "&" : "?");
            urlBuilder.append("action=").append(URLEncoder.encode(action, StandardCharsets.UTF_8.name()));
            if (params != null) {
                for (Map.Entry<String, String> e : params.entrySet()) {
                    if (e.getValue() == null) continue;
                    urlBuilder.append("&")
                            .append(URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8.name()))
                            .append("=")
                            .append(URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8.name()));
                }
            }

            conn = (HttpURLConnection) new URL(urlBuilder.toString()).openConnection();
            conn.setRequestMethod(method);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(15000);
            conn.setRequestProperty("User-Agent", USER_AGENT);
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("X-API-Key", BlockifyConfig.API_KEY);

            if ("POST".equals(method)) {
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                byte[] bytes = (body != null ? body.toString() : "{}").getBytes(StandardCharsets.UTF_8);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(bytes);
                }
            }

            int code = conn.getResponseCode();
            InputStream stream = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            String raw = readAll(stream);
            JsonObject json = parseJsonObject(raw);

            boolean ok = code >= 200 && code < 300
                    && json != null
                    && (!json.has("success") || json.get("success").getAsBoolean());

            String err = "";
            if (!ok) {
                if (json != null && json.has("message") && !json.get("message").isJsonNull()) {
                    err = json.get("message").getAsString();
                } else if (json != null && json.has("error") && !json.get("error").isJsonNull()) {
                    err = json.get("error").getAsString();
                } else {
                    err = "Erreur HTTP " + code;
                }
            }
            return new DirectHttpResult(ok, code, json, err);
        } catch (Exception e) {
            return new DirectHttpResult(false, 0, null, "Erreur réseau : " + e.getMessage());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String readAll(InputStream stream) throws Exception {
        if (stream == null) return "";
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            return sb.toString();
        }
    }

    private static JsonObject parseJsonObject(String raw) {
        if (raw == null || raw.isEmpty()) return null;
        try {
            JsonElement el = new JsonParser().parse(raw);
            return (el != null && el.isJsonObject()) ? el.getAsJsonObject() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static JsonArray extractArray(JsonObject root, String key) {
        if (root != null && root.has(key) && root.get(key).isJsonArray()) {
            return root.getAsJsonArray(key);
        }
        return new JsonArray();
    }

    private static final class DirectHttpResult {
        final boolean success;
        final int statusCode;
        final JsonObject json;
        final String errorMessage;

        DirectHttpResult(boolean success, int statusCode, JsonObject json, String errorMessage) {
            this.success = success;
            this.statusCode = statusCode;
            this.json = json;
            this.errorMessage = errorMessage;
        }
    }

    public static final class ApiActionResult {
        public final boolean success;
        public final String message;
        public final JsonObject json;

        public ApiActionResult(boolean success, String message, JsonObject json) {
            this.success = success;
            this.message = message;
            this.json = json;
        }
    }

    public static final class StartPlayResult {
        public final boolean success;
        public final String listenToken;
        public final int minListenSeconds;
        public final String message;

        public StartPlayResult(boolean success, String listenToken, int minListenSeconds, String message) {
            this.success = success;
            this.listenToken = listenToken;
            this.minListenSeconds = minListenSeconds;
            this.message = message;
        }
    }

    public static final class RecordPlayResult {
        public final boolean success;
        public final int rewardEmeralds;
        public final int xpEarned;
        public final String message;

        public RecordPlayResult(boolean success, int rewardEmeralds, int xpEarned, String message) {
            this.success = success;
            this.rewardEmeralds = rewardEmeralds;
            this.xpEarned = xpEarned;
            this.message = message;
        }
    }
}