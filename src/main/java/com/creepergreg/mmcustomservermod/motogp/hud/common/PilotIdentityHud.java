package com.creepergreg.mmcustomservermod.motogp.hud.common;

import com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData;
import java.util.Locale;
import java.util.Map;

/** Unique lookup for race numbers and their broadcast colours. */
public final class PilotIdentityHud {
    private PilotIdentityHud() {}

    public static int number(String name, int fallback) {
        String key = clean(name);
        if (key.isEmpty() || ClientRaceData.pilotNumbers == null) return fallback;
        for (Map.Entry<String, Integer> entry : ClientRaceData.pilotNumbers.entrySet()) {
            if (entry.getKey() != null && clean(entry.getKey()).equals(key)
                    && entry.getValue() != null && entry.getValue() > 0) return entry.getValue();
        }
        return fallback;
    }

    private static String clean(String name) {
        if (name == null) return "";
        String s = name.replaceAll("^[0-9]+\\s+", "").trim();
        int pipe = s.indexOf('|');
        if (pipe >= 0) s = s.substring(0, pipe).trim();
        return s.toUpperCase(Locale.ROOT);
    }

    /** Automatic foreground contrast for the race-number badge. */
    public static int numberTextColour(int background) {
        double r = ((background >>> 16) & 255) / 255.0;
        double g = ((background >>> 8) & 255) / 255.0;
        double b = (background & 255) / 255.0;
        r = r <= 0.04045 ? r / 12.92 : Math.pow((r + 0.055) / 1.055, 2.4);
        g = g <= 0.04045 ? g / 12.92 : Math.pow((g + 0.055) / 1.055, 2.4);
        b = b <= 0.04045 ? b / 12.92 : Math.pow((b + 0.055) / 1.055, 2.4);
        double luminance = 0.2126 * r + 0.7152 * g + 0.0722 * b;
        return luminance > 0.179 ? 0xFF000000 : 0xFFFFFFFF;
    }

    private static final java.util.Map<Integer,Integer> CUSTOM_COLOURS = new java.util.HashMap<>();
    public static void setColours(java.util.Map<Integer,Integer> colours) { CUSTOM_COLOURS.clear(); CUSTOM_COLOURS.putAll(colours); }
    public static int colour(int number) {
        if (CUSTOM_COLOURS.containsKey(number)) return CUSTOM_COLOURS.get(number);
        switch (number) {
            case 93: case 63: case 51: return 0xFFD00010;
            case 37: case 33: case 44: return 0xFFE85B00;
            case 89: case 72: case 23: return 0xFF7A288E;
            case 20: case 42: return 0xFF0055B8;
            case 49: case 21: return 0xFFD6E000;
            case 73: case 54: return 0xFF7E9DB9;
            case 5: case 30: return 0xFFFFFFFF;
            case 12: case 41: case 25: return 0xFF0099DD;
            default:
                int[] palette = {0xFFE85B00, 0xFFD00010, 0xFF7A288E, 0xFF0055B8, 0xFFD6E000, 0xFF7E9DB9, 0xFF0099DD};
                return palette[Math.floorMod(number, palette.length)];
        }
    }
}
