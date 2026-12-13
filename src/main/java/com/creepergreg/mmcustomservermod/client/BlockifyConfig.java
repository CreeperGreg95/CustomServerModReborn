package com.creepergreg.mmcustomservermod.client;

public final class BlockifyConfig {
    public static final String API_URL = "https://minecraftmodde.creepergreg951.eu/api.php";
    public static final String API_KEY = "675ca511307bf1ecd6df4142308cd3fa7132e6a6";

    public static volatile boolean SHOW_SUBTITLES = true;
    public static volatile int VOLUME_PERCENT = 100;

    private BlockifyConfig() {}

    public static String getSiteBaseUrl() {
        String url = API_URL.trim();
        int q = url.indexOf('?');
        if (q >= 0) url = url.substring(0, q);
        int slash = url.lastIndexOf('/');
        if (slash >= 0) {
            return url.substring(0, slash + 1);
        }
        return url + "/";
    }

    public static String resolveRelativeUrl(String pathOrUrl) {
        if (pathOrUrl == null || pathOrUrl.trim().isEmpty()) return "";
        String trimmed = pathOrUrl.trim();
        if (trimmed.startsWith("http://")) {
            return "https://" + trimmed.substring(7);
        }
        if (trimmed.startsWith("https://")) {
            return trimmed;
        }
        String base = getSiteBaseUrl();
        while (trimmed.startsWith("/")) {
            trimmed = trimmed.substring(1);
        }
        return base + trimmed;
    }
}