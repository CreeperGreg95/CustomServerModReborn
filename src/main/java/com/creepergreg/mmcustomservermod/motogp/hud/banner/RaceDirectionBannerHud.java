package com.creepergreg.mmcustomservermod.motogp.hud.banner;

import com.creepergreg.mmcustomservermod.motogp.hud.IHudComponent;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudAnimationController;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudRenderUtils;
import com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.Style;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/** Standalone top-center TV overlay; animated beveled right edge, FIFO for simultaneous sanctions. */
public final class RaceDirectionBannerHud implements IHudComponent {
    private static final ResourceLocation FONT_MESSAGE = new ResourceLocation("minecraftmodde", "motogptextblack");
    private static final ResourceLocation FONT_AUTHORITY = new ResourceLocation("minecraftmodde", "motogpregular");
    private static final ResourceLocation STEWARDS_LOGO = new ResourceLocation("minecraftmodde", "textures/gui/logo_motogp.png");
    private static final int LOGO_TEX_W = 1927;
    private static final int LOGO_TEX_H = 308;

    private static final Deque<Notice> QUEUE = new ArrayDeque<>();
    private static Notice active;
    private static long started;
    private static final long OPEN_MS = 350, CLOSE_MS = 320;

    private static final class Notice {
        final String authority, message;
        final long durationMs;
        Notice(String authority, String message, int ticks) {
            this.authority = authority;
            this.message = message;
            this.durationMs = ticks * 50L;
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
        if (active == null && !QUEUE.isEmpty()) {
            active = QUEUE.removeFirst();
            started = now;
        }
    }

    @Override
    public boolean isVisible() {
        advance();
        return active != null;
    }

    @Override
    public void render(MatrixStack ms, Minecraft mc, FontRenderer font, float partialTicks) {
        advance();
        if (active == null) return;

        long age = System.currentTimeMillis() - started;
        float open = HudAnimationController.easeOutCubic(Math.min(1f, age / (float) OPEN_MS));
        long closingStart = OPEN_MS + active.durationMs;
        float close = age > closingStart
                ? 1f - HudAnimationController.easeInCubic(Math.min(1f, (age - closingStart) / (float) CLOSE_MS))
                : 1f;
        float scale = Math.max(0f, Math.min(open, close));
        if (scale <= 0f) return;

        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();
        final int margin = 12;
        final int width = Math.max(160, Math.min(325, screenW - margin * 2));
        final int leftW = Math.min(126, Math.max(105, width / 3));
        final int dividerInset = 12;
        final int dividerX = leftW + dividerInset;
        final int messageW = Math.max(36, width - dividerX - 18);
        final boolean stewards = active.authority != null
                && active.authority.toUpperCase(Locale.ROOT).contains("STEWARDS");

        List<String> authorityLines = authorityLines(font, active.authority, leftW - 20, stewards);
        List<String> messageLines = wrap(font, active.message, messageW, FONT_MESSAGE);
        int height = Math.max(stewards ? 48 : 42,
                Math.max(contentBlockHeight(authorityLines.size(), stewards),
                        messageLines.size() * (font.lineHeight + 3)) + 14);

        int x = (screenW - width) / 2;
        int topAnchorY = Math.min(38, Math.max(8, Math.round(screenH * 0.12f)));
        // If the flag banner is shown, keep Race Direction below it.
        // Both are drawn through MotoGPHudManager using the same top-centre scale anchor,
        // so the gap remains consistent at 55%, 100% and 150% HUD size.
        String shownFlag = ClientRaceData.activeFlag == null ? "OFF"
                : ClientRaceData.activeFlag.toUpperCase(Locale.ROOT);
        boolean flagBannerVisible = ClientRaceData.hudVisible && !"OFF".equals(shownFlag);
        if (flagBannerVisible) {
            // FlagBannerHud: targetY=16, height=20. Leave 14 GUI pixels of breathing room.
            topAnchorY = Math.max(topAnchorY, 16 + 20 + 14);
        }
        int y = Math.max(2, Math.min(topAnchorY, screenH - height - 2));
        int animatedWidth = Math.max(1, Math.round(width * scale));
        int animatedX = (screenW - animatedWidth) / 2;

        ms.pushPose();
        ms.translate(0, 0, 450);
        HudRenderUtils.drawBeveledRect(ms, animatedX, y, animatedWidth, height,
                Math.min(9, animatedWidth / 3), 0xF20A0B0E);

        if (scale > 0.98f) {
            AbstractGui.fill(ms, x + dividerX, y + 5, x + dividerX + 1, y + height - 5, 0xFF9A9A9E);
            if (stewards) {
                drawStewardsAuthority(ms, mc, font, x, y, leftW, height, authorityLines);
            } else {
                drawAuthorityBlock(ms, font, x, y, leftW, height, authorityLines);
            }

            int ty = y + (height - messageLines.size() * (font.lineHeight + 3) + 3) / 2;
            for (String line : messageLines) {
                font.draw(ms, styled(line, FONT_MESSAGE), x + dividerX + 12, ty, 0xFFFFFFFF);
                ty += font.lineHeight + 3;
            }
        }
        ms.popPose();
    }

    private static void drawAuthorityBlock(MatrixStack ms, FontRenderer font, int x, int y, int leftW,
                                           int height, List<String> lines) {
        int blockH = contentBlockHeight(lines.size(), false);
        int ty = y + (height - blockH) / 2;
        for (String line : lines) {
            ITextComponent comp = styled(line, FONT_AUTHORITY);
            int tx = x + 16;
            font.draw(ms, comp, tx, ty, 0xFFFFFFFF);
            ty += font.lineHeight + 2;
        }
    }

    private static void drawStewardsAuthority(MatrixStack ms, Minecraft mc, FontRenderer font, int x, int y,
                                              int leftW, int height, List<String> lines) {
        int logoW = 66;
        int logoH = 11;
        int textBlockH = lines.size() * (font.lineHeight + 2) - 2;
        int totalH = logoH + 6 + Math.max(0, textBlockH);
        int top = y + (height - totalH) / 2;

        mc.getTextureManager().bind(STEWARDS_LOGO);
        int logoX = x + 16;
        AbstractGui.blit(ms, logoX, top, logoW, logoH, 0f, 0f, LOGO_TEX_W, LOGO_TEX_H, LOGO_TEX_W, LOGO_TEX_H);

        int ty = top + logoH + 6;
        for (String line : lines) {
            ITextComponent comp = styled(line, FONT_AUTHORITY);
            int tx = x + 16;
            font.draw(ms, comp, tx, ty, 0xFFFFFFFF);
            ty += font.lineHeight + 2;
        }
    }

    private static int contentBlockHeight(int lineCount, boolean stewards) {
        int linesH = Math.max(0, lineCount * (Minecraft.getInstance().font.lineHeight + 2) - 2);
        return stewards ? (11 + 6 + linesH) : linesH;
    }

    private static ITextComponent styled(String text, ResourceLocation fontId) {
        return new StringTextComponent(text == null ? "" : text).setStyle(Style.EMPTY.withFont(fontId));
    }

    private static List<String> authorityLines(FontRenderer font, String authority, int maxWidth, boolean stewards) {
        String src = authority == null ? "" : authority.trim();
        if (stewards) {
            src = src.replace("MotoGP", "").replace("MOTOGP", "").trim();
            if (src.isEmpty()) src = "STEWARDS";
        }
        if (src.equalsIgnoreCase("Race Direction")) {
            List<String> lines = new ArrayList<>();
            lines.add("RACE");
            lines.add("DIRECTION");
            return lines;
        }
        return wrap(font, src, maxWidth, FONT_AUTHORITY);
    }

    private static List<String> wrap(FontRenderer font, String message, int maxWidth, ResourceLocation fontId) {
        List<String> out = new ArrayList<>();
        for (String paragraph : (message == null ? "" : message).split("\\n", -1)) {
            String line = "";
            for (String word : paragraph.split(" ")) {
                if (word.isEmpty()) continue;
                String attempt = line.isEmpty() ? word : line + " " + word;
                if (!line.isEmpty() && font.width(styled(attempt, fontId)) > maxWidth) {
                    out.add(line);
                    line = word;
                } else if (line.isEmpty() && font.width(styled(word, fontId)) > maxWidth) {
                    for (String fragment : breakLongWord(font, word, maxWidth, fontId)) {
                        if (!fragment.isEmpty()) out.add(fragment);
                    }
                    line = "";
                } else {
                    line = attempt;
                }
            }
            if (!line.isEmpty()) out.add(line);
            if (paragraph.isEmpty()) out.add("");
        }
        if (out.isEmpty()) out.add("");
        return out;
    }

    private static List<String> breakLongWord(FontRenderer font, String word, int maxWidth, ResourceLocation fontId) {
        List<String> out = new ArrayList<>();
        int start = 0;
        while (start < word.length()) {
            int end = start + 1;
            while (end <= word.length() && font.width(styled(word.substring(start, end), fontId)) <= maxWidth) {
                end++;
            }
            int safeEnd = Math.max(start + 1, end - 1);
            out.add(word.substring(start, safeEnd));
            start = safeEnd;
        }
        return out;
    }
}
