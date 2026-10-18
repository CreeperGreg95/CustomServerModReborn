package com.creepergreg.mmcustomservermod.motogp.hud.banner;

import com.creepergreg.mmcustomservermod.motogp.hud.IHudComponent;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudAnimationController;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudRenderUtils;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Standalone top-center TV overlay; animated beveled right edge, FIFO for simultaneous sanctions. */
public final class RaceDirectionBannerHud implements IHudComponent {
    private static final Deque<Notice> QUEUE = new ArrayDeque<>();
    private static Notice active;
    private static long started;
    private static final long OPEN_MS = 350, CLOSE_MS = 320;
    private static final class Notice {
        final String authority, message;
        final long durationMs;
        Notice(String authority, String message, int ticks) {
            this.authority = authority; this.message = message; this.durationMs = ticks * 50L;
        }
    }

    /** Called from client main thread by packet handler. */
    public static void enqueue(String authority, String message, int durationTicks) {
        if (QUEUE.size() >= 12) QUEUE.removeFirst();
        QUEUE.addLast(new Notice(authority, message, durationTicks));
    }

    private static void advance() {
        long now = System.currentTimeMillis();
        if (active != null && now - started >= active.durationMs + OPEN_MS + CLOSE_MS) active = null;
        if (active == null && !QUEUE.isEmpty()) { active = QUEUE.removeFirst(); started = now; }
    }

    @Override public boolean isVisible() { advance(); return active != null; }

    @Override public void render(MatrixStack ms, Minecraft mc, FontRenderer font, float partialTicks) {
        advance();
        if (active == null) return;
        long age = System.currentTimeMillis() - started;
        float open = HudAnimationController.easeOutCubic(Math.min(1f, age / (float) OPEN_MS));
        long closingStart = OPEN_MS + active.durationMs;
        float close = age > closingStart ? 1f - HudAnimationController.easeInCubic(Math.min(1f, (age - closingStart) / (float) CLOSE_MS)) : 1f;
        float scale = Math.max(0f, Math.min(open, close));
        if (scale <= 0) return;

        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();
        // ALWAYS horizontally center the broadcast HUD on the actual screen,
        // not on the space remaining to the right of the timing tower.
        // Compact format, with message wrapping inside the fixed maximum.
        final int margin = 12;
        final int width = Math.max(100, Math.min(310, screenW - margin * 2));
        final int leftW = Math.min(114, Math.max(83, width / 3));
        final int messageW = Math.max(36, width - leftW - 23);
        List<String> lines = wrap(font, active.message, messageW);
        int height = Math.max(35, lines.size() * (font.lineHeight + 3) + 13);
        int x = (screenW - width) / 2;
        // Anchor to the TOP of the actual Minecraft GUI viewport, not its vertical centre.
        // 12% of GUI height avoids moving the banner down when the window is enlarged.
        // The 38px upper cap keeps it close to the top on very tall screens.
        // GUI-scaled dimensions must be used consistently with MatrixStack drawing.
        int topAnchorY = Math.min(38, Math.max(8, Math.round(screenH * 0.12f)));
        int y = Math.max(2, Math.min(topAnchorY, screenH - height - 2));
        int animatedWidth = Math.max(1, Math.round(width * scale));
        int animatedX = (screenW - animatedWidth) / 2;
        ms.pushPose();
        ms.translate(0, 0, 450);
        HudRenderUtils.drawBeveledRect(ms, animatedX, y, animatedWidth, height, Math.min(9, animatedWidth / 3), 0xF20A0B0E);
        if (scale > 0.98f) {
            AbstractGui.fill(ms, x + leftW, y + 5, x + leftW + 1, y + height - 5, 0xFF77777A);
            font.draw(ms, active.authority, x + 9, y + (height - font.lineHeight) / 2, 0xFFFFFFFF);
            int ty = y + (height - lines.size() * (font.lineHeight + 3) + 3) / 2;
            for (String line : lines) {
                font.draw(ms, line, x + leftW + 12, ty, 0xFFFFFFFF);
                ty += font.lineHeight + 3;
            }
        }
        ms.popPose();
    }

    private static List<String> wrap(FontRenderer font, String message, int maxWidth) {
        List<String> out = new ArrayList<>();
        for (String paragraph : message.split("\\n", -1)) {
            String line = "";
            for (String word : paragraph.split(" ")) {
                if (word.isEmpty()) continue;
                String attempt = line.isEmpty() ? word : line + " " + word;
                if (font.width(attempt) <= maxWidth) {
                    line = attempt;
                    continue;
                }
                if (!line.isEmpty()) {
                    out.add(line);
                    line = "";
                }
                if (font.width(word) <= maxWidth) {
                    line = word;
                    continue;
                }
                // A single long token (e.g. circuit name or URL) must not spill outside
                // the compact 310px banner. Split only on complete Unicode code points.
                int start = 0;
                while (start < word.length()) {
                    int end = start;
                    while (end < word.length()) {
                        int next = end + Character.charCount(word.codePointAt(end));
                        if (font.width(word.substring(start, next)) > maxWidth && end > start) break;
                        end = next;
                        // Even an individual glyph wider than maxWidth must make progress.
                        if (font.width(word.substring(start, end)) > maxWidth) break;
                    }
                    String piece = word.substring(start, end);
                    if (end < word.length()) out.add(piece);
                    else line = piece;
                    start = end;
                }
            }
            out.add(line);
        }
        return out;
    }
}
