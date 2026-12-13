package com.creepergreg.mmcustomservermod.logic;

import com.creepergreg.mmcustomservermod.client.BlockifyConfig;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;

public final class MmsHttpClient {
    private static final String USER_AGENT = "Minecraft-Forge-Mod/1.16.5-MMS2";
    private static final int CONNECT_TIMEOUT_MS = 6000;
    private static final int READ_TIMEOUT_MS = 10000;

    private MmsHttpClient() {}

    public static ApiResult get(String action, Map<String, String> queryParams) {
        return execute("GET", action, queryParams, null);
    }

    public static ApiResult post(String action, JsonObject jsonBody) {
        return execute("POST", action, Collections.emptyMap(), jsonBody);
    }

    private static ApiResult execute(String method, String action, Map<String, String> queryParams, JsonObject jsonBody) {
        HttpURLConnection conn = null;
        try {
            StringBuilder urlBuilder = new StringBuilder(BlockifyConfig.API_URL);
            urlBuilder.append(urlBuilder.indexOf("?") >= 0 ? "&" : "?");
            urlBuilder.append("action=").append(URLEncoder.encode(action, StandardCharsets.UTF_8.name()));

            if (queryParams != null) {
                for (Map.Entry<String, String> entry : queryParams.entrySet()) {
                    if (entry.getValue() == null) continue;
                    urlBuilder.append("&")
                            .append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8.name()))
                            .append("=")
                            .append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8.name()));
                }
            }

            URL url = new URL(urlBuilder.toString());
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod(method);
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setRequestProperty("User-Agent", USER_AGENT);
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("X-API-Key", BlockifyConfig.API_KEY);

            if ("POST".equals(method)) {
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                byte[] payload = (jsonBody != null ? jsonBody.toString() : "{}").getBytes(StandardCharsets.UTF_8);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(payload);
                }
            }

            int code = conn.getResponseCode();
            InputStream stream = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            String rawBody = readAll(stream);

            JsonObject json = null;
            if (!rawBody.isEmpty()) {
                try {
                    JsonElement parsed = new JsonParser().parse(rawBody);
                    if (parsed != null && parsed.isJsonObject()) {
                        json = parsed.getAsJsonObject();
                    }
                } catch (Exception ignored) {
                }
            }

            boolean ok = code >= 200 && code < 300
                    && json != null
                    && (!json.has("success") || json.get("success").getAsBoolean());

            if (ok) {
                return new ApiResult(true, code, json, rawBody, "");
            }

            String errMsg = "Erreur HTTP " + code;
            if (json != null && json.has("message") && !json.get("message").isJsonNull()) {
                errMsg = json.get("message").getAsString();
            } else if (json != null && json.has("error") && !json.get("error").isJsonNull()) {
                errMsg = json.get("error").getAsString();
            }
            return new ApiResult(false, code, json, rawBody, errMsg);
        } catch (Exception e) {
            return ApiResult.error(0, "", "Connexion impossible : " + e.getMessage());
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static String readAll(InputStream stream) throws Exception {
        if (stream == null) return "";
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        }
    }

    public static final class ApiResult {
        private final boolean success;
        private final int statusCode;
        private final JsonObject json;
        private final String rawBody;
        private final String errorMessage;

        public ApiResult(boolean success, int statusCode, JsonObject json, String rawBody, String errorMessage) {
            this.success = success;
            this.statusCode = statusCode;
            this.json = json;
            this.rawBody = rawBody;
            this.errorMessage = errorMessage;
        }

        public static ApiResult error(int code, String rawBody, String message) {
            return new ApiResult(false, code, null, rawBody, message);
        }

        public boolean isSuccess() { return success; }
        public int getStatusCode() { return statusCode; }
        public JsonObject getJson() { return json; }
        public String getRawBody() { return rawBody; }
        public String getErrorMessage() { return errorMessage; }

        public String getString(String key, String fallback) {
            if (json == null || !json.has(key) || json.get(key).isJsonNull()) return fallback;
            return json.get(key).getAsString();
        }

        public int getInt(String key, int fallback) {
            if (json == null || !json.has(key) || json.get(key).isJsonNull()) return fallback;
            return json.get(key).getAsInt();
        }

        public long getLong(String key, long fallback) {
            if (json == null || !json.has(key) || json.get(key).isJsonNull()) return fallback;
            return json.get(key).getAsLong();
        }

        public boolean getBoolean(String key, boolean fallback) {
            if (json == null || !json.has(key) || json.get(key).isJsonNull()) return fallback;
            return json.get(key).getAsBoolean();
        }
    }
}