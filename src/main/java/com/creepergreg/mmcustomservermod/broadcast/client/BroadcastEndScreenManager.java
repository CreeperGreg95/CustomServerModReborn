package com.creepergreg.mmcustomservermod.broadcast.client;

import com.creepergreg.mmcustomservermod.broadcast.BroadcastRegistries;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.NativeImage;
import net.minecraft.util.ResourceLocation;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Local screen-card animation, keyed by the GP linked to each Screen Block. */
public final class BroadcastEndScreenManager {
    private static final int WIDTH = 320;
    private static final int HEIGHT = 180;
    private static final long MESSAGE_DURATION_MS = 120_000L;
    private static final Map<String, ScreenState> STATES = new HashMap<>();

    private static long stopId;
    private static long stopStartedAt;
    private static ScreenState stoppedBroadcast;

    public static void synchronizeStop(long id, long elapsed) {
        if (stopId == id) return;
        stopId = id;
        if (stoppedBroadcast != null) {
            stoppedBroadcast.close();
            stoppedBroadcast = null;
        }
        if (id != 0) {
            stopStartedAt = System.currentTimeMillis() - elapsed;
            clearCircuitCards();
        }
    }

    public static void reset() {
        synchronizeStop(0, 0);
        clearCircuitCards();
    }

    private static void clearCircuitCards() {
        STATES.values().forEach(ScreenState::close);
        STATES.clear();
    }

    private BroadcastEndScreenManager() { }

    private static final class ScreenState {
        final NativeImage image = new NativeImage(WIDTH, HEIGHT, false);
        final DynamicTexture texture = new DynamicTexture(image);
        final ResourceLocation location;
        final long startedAt;
        long lastUpdate = Long.MIN_VALUE;

        ScreenState(String circuit, long startedAt) {
            this.startedAt = startedAt;
            String safe = circuit.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");
            location = Minecraft.getInstance().getTextureManager()
                    .register("broadcast_end_" + safe, texture);
        }

        void close() {
            Minecraft.getInstance().getTextureManager().release(location);
            image.close();
        }
    }

    public static void start(String circuitId, long startedAt) {
        if (!BroadcastRegistries.LIVE_SCREENS_ENABLED) return;
        String key = normalize(circuitId);
        if (key.isEmpty()) return;
        ScreenState old = STATES.remove(key);
        if (old != null) old.close();
        STATES.put(key, new ScreenState(key, startedAt));
    }

    public static void clear(String circuitId) {
        ScreenState state = STATES.remove(normalize(circuitId));
        if (state != null) state.close();
    }

    /** Returns null unless the linked GP has ended its broadcast. */
    public static ResourceLocation getTexture(String circuitId) {
        ScreenState state;
        if (stopId != 0) {
            if (stoppedBroadcast == null) stoppedBroadcast = new ScreenState("stopped", stopStartedAt);
            state = stoppedBroadcast;
        } else {
            state = STATES.get(normalize(circuitId));
        }
        if (state == null) return null;
        long now = System.currentTimeMillis();
        long elapsed = Math.max(0L, now - state.startedAt);
        long frame = elapsed < MESSAGE_DURATION_MS ? 0L : 1L + (elapsed - MESSAGE_DURATION_MS) / 33L;
        if (frame != state.lastUpdate) {
            if (elapsed < MESSAGE_DURATION_MS) drawEndMessage(state.image);
            else drawBouncingDot(state.image, elapsed - MESSAGE_DURATION_MS);
            state.texture.upload();
            state.lastUpdate = frame;
        }
        return state.location;
    }

    private static void drawEndMessage(NativeImage image) {
        fill(image, 0xFF101216);
        for (int y = 0; y < HEIGHT; y++) {
            int shade = y < 5 || y >= HEIGHT - 5 ? 0xFFE10600 : 0xFF101216;
            for (int x = 0; x < WIDTH; x++) image.setPixelRGBA(x, y, shade);
        }
        String text = "FIN DE LA DIFFUSION";
        int scale = 2;
        int textWidth = (text.length() * 6 - 1) * scale;
        int x = (WIDTH - textWidth) / 2;
        int y = (HEIGHT - 7 * scale) / 2;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            String[] glyph = GLYPHS.get(c);
            if (glyph != null) {
                for (int gy = 0; gy < glyph.length; gy++) {
                    for (int gx = 0; gx < glyph[gy].length(); gx++) {
                        if (glyph[gy].charAt(gx) == '1') {
                            fillRect(image, x + gx * scale, y + gy * scale, scale, scale, 0xFFFFFFFF);
                        }
                    }
                }
            }
            x += 6 * scale;
        }
    }

    private static void drawBouncingDot(NativeImage image, long elapsed) {
        fill(image, 0xFF08090C);
        int radius = 7;
        double spanX = WIDTH - radius * 2.0;
        double spanY = HEIGHT - radius * 2.0;
        double x = radius + triangle((elapsed * 0.075) % (spanX * 2.0), spanX);
        double y = radius + triangle((elapsed * 0.052) % (spanY * 2.0), spanY);
        int color = hsvToRgb((elapsed / 12L) % 360L, 1.0, 1.0);
        int cx = (int) Math.round(x);
        int cy = (int) Math.round(y);
        for (int dy = -radius; dy <= radius; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                if (dx * dx + dy * dy <= radius * radius) {
                    int px = cx + dx;
                    int py = cy + dy;
                    if (px >= 0 && px < WIDTH && py >= 0 && py < HEIGHT) {
                        image.setPixelRGBA(px, py, color);
                    }
                }
            }
        }
    }

    private static double triangle(double value, double span) {
        return value <= span ? value : span * 2.0 - value;
    }

    private static int hsvToRgb(long hue, double saturation, double value) {
        double h = (hue % 360L) / 60.0;
        int sector = (int) Math.floor(h);
        double fraction = h - sector;
        double p = value * (1.0 - saturation);
        double q = value * (1.0 - fraction * saturation);
        double t = value * (1.0 - (1.0 - fraction) * saturation);
        double r, g, b;
        switch (sector) {
            case 0: r=value; g=t; b=p; break;
            case 1: r=q; g=value; b=p; break;
            case 2: r=p; g=value; b=t; break;
            case 3: r=p; g=q; b=value; break;
            case 4: r=t; g=p; b=value; break;
            default: r=value; g=p; b=q; break;
        }
        return 0xFF000000 | ((int)(r*255.0)<<16) | ((int)(g*255.0)<<8) | (int)(b*255.0);
    }

    private static void fill(NativeImage image, int color) {
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) image.setPixelRGBA(x, y, color);
        }
    }

    private static void fillRect(NativeImage image, int x, int y, int width, int height, int color) {
        for (int py = Math.max(0, y); py < Math.min(HEIGHT, y + height); py++) {
            for (int px = Math.max(0, x); px < Math.min(WIDTH, x + width); px++) {
                image.setPixelRGBA(px, py, color);
            }
        }
    }

    private static final Map<Character, String[]> GLYPHS = new HashMap<>();
    static {
        GLYPHS.put('L', new String[]{"10000","10000","10000","10000","10000","10000","11111"});
        GLYPHS.put('A', new String[]{"01110","10001","10001","11111","10001","10001","10001"});
        GLYPHS.put('F', new String[]{"11111","10000","11110","10000","10000","10000","10000"});
        GLYPHS.put('I', new String[]{"11111","00100","00100","00100","00100","00100","11111"});
        GLYPHS.put('N', new String[]{"10001","11001","10101","10011","10001","10001","10001"});
        GLYPHS.put('D', new String[]{"11110","10001","10001","10001","10001","10001","11110"});
        GLYPHS.put('E', new String[]{"11111","10000","11110","10000","10000","10000","11111"});
        GLYPHS.put('U', new String[]{"10001","10001","10001","10001","10001","10001","01110"});
        GLYPHS.put('S', new String[]{"01111","10000","10000","01110","00001","00001","11110"});
        GLYPHS.put('O', new String[]{"01110","10001","10001","10001","10001","10001","01110"});
    }

    private static String normalize(String circuit) {
        return circuit == null ? "" : circuit.replace("#", "").trim().toLowerCase(Locale.ROOT);
    }
}
