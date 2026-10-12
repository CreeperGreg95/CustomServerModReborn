package com.creepergreg.mmcustomservermod.motogp.client;

import com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.Style;

import java.util.List;

/**
 * MotoGP Timing Tower — reproduction broadcast 2026
 *
 * UTILISATION :
 *   Appeler MotoGPTimingTower.render(...) depuis MotoGPHudOverlay.onRenderOverlay().
 *   Appeler MotoGPTimingTower.showTower(durée_ms) pour déclencher l'affichage.
 *   Appeler MotoGPTimingTower.hideTower() pour masquer.
 *
 * DONNÉES PILOTES :
 *   Les badges (PIT, gaps, meilleur tour) sont lus depuis ClientRaceData.pilotStatuses.
 *   Valeurs acceptées : "PIT", "LAP", "+1.234", "23", "" (pas de badge).
 *
 * EMPLACEMENT :
 *   src/main/java/com/creepergreg/mmcustomservermod/client/MotoGPTimingTower.java
 */
public class MotoGPTimingTower {

    // ── Fonts ──────────────────────────────────────────────────────────────────
    private static final ResourceLocation FONT_SESSION = new ResourceLocation("minecraftmodde", "motogpregular");
    private static final ResourceLocation FONT_GP      = new ResourceLocation("minecraftmodde", "motogptextblack");

    // ── Logos ──────────────────────────────────────────────────────────────────
    private static final ResourceLocation LOGO_MOTOGP = new ResourceLocation("minecraftmodde", "textures/gui/logo_motogp.png");
    private static final ResourceLocation LOGO_MOTO2  = new ResourceLocation("minecraftmodde", "textures/gui/logo_moto2.png");
    private static final ResourceLocation LOGO_MOTO3  = new ResourceLocation("minecraftmodde", "textures/gui/logo_moto3.png");

    // ── Palette officielle MotoGP 2026 ─────────────────────────────────────────
    // Fonds
    private static final int C_BG          = 0xE00A0A12; // panel principal  88% opacité
    private static final int C_ROW_EVEN    = 0xCC0D0D1A; // ligne paire
    private static final int C_ROW_ODD     = 0xCC080810; // ligne impaire
    private static final int C_FOOTER_BG   = 0xEE060610; // footer hashtag

    // Accents
    private static final int C_RED         = 0xFFE2001A; // rouge officiel 2026
    private static final int C_WHITE       = 0xFFFFFFFF;
    private static final int C_GREY        = 0xFFAAAAAA;

    // Colonne position
    private static final int C_POS1_BG     = 0xFFFFFFFF; // P1 : fond blanc
    private static final int C_POS1_TEXT   = 0xFF0A0A12; // P1 : texte sombre
    private static final int C_POS23_BG    = 0xFF888890; // P2-P3 : gris moyen
    private static final int C_POS23_TEXT  = 0xFF000000;
    private static final int C_POS_BG      = 0xFF1E1E30; // P4+ : fond sombre
    private static final int C_POS_TEXT    = 0xFFCCCCCC;

    // Badges
    private static final int C_BADGE_PIT_BG    = 0xFF151522;
    private static final int C_BADGE_PIT_TEXT  = 0xFF888899;
    private static final int C_BADGE_GAP_BG    = 0xFFE87722; // orange broadcast
    private static final int C_BADGE_GAP_TEXT  = 0xFF000000;
    private static final int C_BADGE_BEST_BG   = 0xFFAA00FF; // violet meilleur tour
    private static final int C_BADGE_BEST_TEXT = 0xFFFFFFFF;
    private static final int C_BADGE_RED_BG    = 0xFFCC0000; // rouge intervalle
    private static final int C_BADGE_RED_TEXT  = 0xFFFFFFFF;

    // ── Layout ────────────────────────────────────────────────────────────────
    private static final int TOWER_MARGIN_LEFT = 8;
    private static final int TOWER_WIDTH       = 130;
    private static final int PAD_LEFT          = 6;
    private static final int LOGO_H            = 12;
    private static final int HEADER_H          = 38; // logo (12) + gap (4) + session (10) + gap (12)
    private static final int TIMER_H           = 26;
    private static final int ROW_H             = 12;
    private static final int FOOTER_H          = 13;
    private static final int MAX_ROWS          = 22;
    private static final int POS_W             = 16; // largeur colonne position
    private static final int BADGE_W           = 30; // largeur badge
    private static final int BADGE_PAD_RIGHT   = 3;  // marge droite badge

    // ── État ──────────────────────────────────────────────────────────────────
    private static boolean towerVisible       = false;
    private static long    towerShowTimestamp = 0L;
    private static long    towerDurationMs    = 0L; // 0 = permanent

    // ── API publique ──────────────────────────────────────────────────────────

    /** Affiche la tower. durée 0 = permanent jusqu'à hideTower(). */
    public static void showTower(long durationMs) {
        if (!towerVisible) towerShowTimestamp = System.currentTimeMillis();
        towerVisible    = true;
        towerDurationMs = durationMs;
    }

    public static void hideTower() {
        towerVisible = false;
    }

    public static boolean isVisible() {
        return towerVisible;
    }

    // ── Point d'entrée appelé depuis MotoGPHudOverlay ─────────────────────────

    /**
     * @param ms         MatrixStack du frame courant
     * @param font       FontRenderer vanilla
     * @param mc         instance Minecraft
     * @param now        System.currentTimeMillis()
     * @param category   "motogp" | "moto2" | "moto3"
     * @param gpName     ex: "#AustrianGP"
     * @param sessionLabel ex: "PRACTICE", "QUALIFYING 1", "GRAND PRIX"
     */
    public static void render(MatrixStack ms, FontRenderer font, Minecraft mc,
                              long now, String category, String gpName, String sessionLabel) {

        // Auto-hide si durée dépassée
        if (towerVisible && towerDurationMs > 0
                && (now - towerShowTimestamp) > towerDurationMs) {
            towerVisible = false;
            return;
        }
        if (!towerVisible) return;

        List<String> pilots = ClientRaceData.registeredPilotNames;
        if (pilots == null || pilots.isEmpty()) return;

        int rows   = Math.min(pilots.size(), MAX_ROWS);
        int totalH = HEADER_H + TIMER_H + rows * ROW_H + FOOTER_H;

        int screenH = mc.getWindow().getGuiScaledHeight();
        int towerY  = (screenH - totalH) / 2; // centré verticalement

        // Slide-in depuis la gauche (350 ms)
        float progress = easeOutCubic((now - towerShowTimestamp) / 350f);
        int offX  = -(TOWER_WIDTH + 20);
        int baseX = (int)(offX + (TOWER_MARGIN_LEFT - offX) * progress);

        // ── Fond du panel entier ─────────────────────────────────────────────
        fill(ms, baseX, towerY, baseX + TOWER_WIDTH, towerY + totalH, C_BG);

        // ── HEADER ───────────────────────────────────────────────────────────
        renderHeader(ms, font, mc, baseX, towerY, category, sessionLabel);

        // Ligne rouge fine sous le header
        int sep1Y = towerY + HEADER_H - 1;
        fill(ms, baseX, sep1Y, baseX + TOWER_WIDTH, sep1Y + 1, C_RED);

        // ── CHRONO ───────────────────────────────────────────────────────────
        renderTimer(ms, font, baseX, towerY);

        // Ligne rouge fine sous le chrono
        int sep2Y = towerY + HEADER_H + TIMER_H - 1;
        fill(ms, baseX, sep2Y, baseX + TOWER_WIDTH, sep2Y + 1, C_RED);

        // ── LIGNES PILOTES ────────────────────────────────────────────────────
        int rowsStartY = towerY + HEADER_H + TIMER_H;
        for (int i = 0; i < rows; i++) {
            renderRow(ms, font, baseX, rowsStartY + i * ROW_H, i, pilots.get(i));
        }

        // ── FOOTER ───────────────────────────────────────────────────────────
        renderFooter(ms, font, baseX, rowsStartY + rows * ROW_H, gpName);
    }

    // ── HEADER : logo + session ───────────────────────────────────────────────

    private static void renderHeader(MatrixStack ms, FontRenderer font, Minecraft mc,
                                     int bx, int by, String category, String sessionLabel) {
        // Sélection du logo
        ResourceLocation logo = LOGO_MOTOGP;
        int logoW = 60;
        if (category.equalsIgnoreCase("moto2")) { logo = LOGO_MOTO2; logoW = 46; }
        if (category.equalsIgnoreCase("moto3")) { logo = LOGO_MOTO3; logoW = 46; }

        // Dessin du logo
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.color4f(1f, 1f, 1f, 1f);
        mc.getTextureManager().bind(logo);
        AbstractGui.blit(ms, bx + PAD_LEFT, by + 5, 0, 0, logoW, LOGO_H, logoW, LOGO_H);
        RenderSystem.disableBlend();

        // Nom de session (ex: PRACTICE) en dessous du logo
        ms.pushPose();
        ms.translate(bx + PAD_LEFT, by + 21, 0);
        ms.scale(0.88f, 0.88f, 1f);
        StringTextComponent sessionComp = new StringTextComponent(sessionLabel);
        sessionComp.setStyle(Style.EMPTY.withFont(FONT_SESSION));
        font.draw(ms, sessionComp, 0, 0, C_WHITE);
        ms.popPose();
    }

    // ── CHRONO ────────────────────────────────────────────────────────────────

    private static void renderTimer(MatrixStack ms, FontRenderer font, int bx, int by) {
        int sec = ClientRaceData.timeRemainingSec;
        String timerText;
        if (sec >= 3600) {
            timerText = String.format("%d:%02d:%02d", sec / 3600, (sec % 3600) / 60, sec % 60);
        } else {
            timerText = String.format("%d:%02d", sec / 60, sec % 60);
        }

        ms.pushPose();
        ms.translate(bx + PAD_LEFT, by + HEADER_H + 4, 0);
        ms.scale(1.5f, 1.5f, 1f);
        StringTextComponent timerComp = new StringTextComponent(timerText);
        timerComp.setStyle(Style.EMPTY.withFont(FONT_SESSION));
        font.draw(ms, timerComp, 0, 0, C_WHITE);
        ms.popPose();
    }

    // ── LIGNE PILOTE ──────────────────────────────────────────────────────────

    private static void renderRow(MatrixStack ms, FontRenderer font,
                                  int bx, int by, int index, String rawName) {
        // Fond alterné
        fill(ms, bx, by, bx + TOWER_WIDTH, by + ROW_H, index % 2 == 0 ? C_ROW_EVEN : C_ROW_ODD);

        // ── Colonne position ──────────────────────────────────────────────────
        int posBg, posText;
        if (index == 0)      { posBg = C_POS1_BG;  posText = C_POS1_TEXT; }
        else if (index < 3)  { posBg = C_POS23_BG; posText = C_POS23_TEXT; }
        else                 { posBg = C_POS_BG;   posText = C_POS_TEXT; }

        fill(ms, bx, by, bx + POS_W, by + ROW_H, posBg);

        // Numéro de position centré dans sa colonne
        String posStr  = String.valueOf(index + 1);
        float  posScale = 0.60f;
        int    posW    = (int)(font.width(posStr) * posScale);
        int    posX    = bx + (POS_W - posW) / 2;
        int    posY    = by + (ROW_H - (int)(font.lineHeight * posScale)) / 2;
        ms.pushPose();
        ms.translate(posX, posY, 0);
        ms.scale(posScale, posScale, 1f);
        font.draw(ms, posStr, 0, 0, posText);
        ms.popPose();

        // Petit liseré rouge sur le bord gauche (toutes positions)
        fill(ms, bx, by, bx + 2, by + ROW_H, index == 0 ? 0xFFFFCC00 : C_RED);

        // ── Nom du pilote/joueur ──────────────────────────────────────────────
        String displayName = formatName(rawName);
        float  nameScale   = 0.625f;
        int    nameX       = bx + POS_W + 4;
        int    nameY       = by + (ROW_H - (int)(font.lineHeight * nameScale)) / 2;
        ms.pushPose();
        ms.translate(nameX, nameY, 0);
        ms.scale(nameScale, nameScale, 1f);
        font.draw(ms, displayName, 0, 0, C_WHITE);
        ms.popPose();

        // ── Badge (PIT / gap / meilleur tour) ────────────────────────────────
        String status = getStatus(rawName);
        if (status != null && !status.isEmpty()) {
            renderBadge(ms, font, bx, by, status);
        }
    }

    // ── BADGE ─────────────────────────────────────────────────────────────────

    private static void renderBadge(MatrixStack ms, FontRenderer font,
                                    int bx, int by, String status) {
        int badgeX = bx + TOWER_WIDTH - BADGE_W - BADGE_PAD_RIGHT;
        int badgeY = by + 2;
        int badgeH = ROW_H - 4;

        int bgColor, textColor;
        switch (status.toUpperCase()) {
            case "PIT":
                bgColor   = C_BADGE_PIT_BG;
                textColor = C_BADGE_PIT_TEXT;
                break;
            case "LAP":
                bgColor   = C_BADGE_BEST_BG;
                textColor = C_BADGE_BEST_TEXT;
                break;
            default:
                // "+1.234" ou valeur avec point → orange gap
                // entier court sans point → rouge
                if (status.contains(".") || status.startsWith("+")) {
                    bgColor   = C_BADGE_GAP_BG;
                    textColor = C_BADGE_GAP_TEXT;
                } else {
                    bgColor   = C_BADGE_RED_BG;
                    textColor = C_BADGE_RED_TEXT;
                }
                break;
        }

        fill(ms, badgeX, badgeY, badgeX + BADGE_W, badgeY + badgeH, bgColor);

        // Texte centré dans le badge
        float  bs     = 0.55f;
        int    labelW = (int)(font.width(status) * bs);
        int    labelX = badgeX + (BADGE_W - labelW) / 2;
        int    labelY = badgeY + (badgeH - (int)(font.lineHeight * bs)) / 2;
        ms.pushPose();
        ms.translate(labelX, labelY, 0);
        ms.scale(bs, bs, 1f);
        font.draw(ms, status, 0, 0, textColor);
        ms.popPose();
    }

    // ── FOOTER : hashtag ──────────────────────────────────────────────────────

    private static void renderFooter(MatrixStack ms, FontRenderer font,
                                     int bx, int footerY, String gpName) {
        fill(ms, bx, footerY, bx + TOWER_WIDTH, footerY + FOOTER_H, C_FOOTER_BG);
        // Ligne rouge en haut du footer
        fill(ms, bx, footerY, bx + TOWER_WIDTH, footerY + 1, C_RED);

        String hashtag = gpName.startsWith("#") ? gpName : "#" + gpName;
        float  fs = 0.65f;
        int    fy = footerY + (FOOTER_H - (int)(font.lineHeight * fs)) / 2;
        ms.pushPose();
        ms.translate(bx + PAD_LEFT, fy, 0);
        ms.scale(fs, fs, 1f);
        StringTextComponent hashComp = new StringTextComponent(hashtag);
        hashComp.setStyle(Style.EMPTY.withFont(FONT_GP));
        font.draw(ms, hashComp, 0, 0, C_GREY);
        ms.popPose();
    }

    // ── HELPERS ───────────────────────────────────────────────────────────────

    /**
     * Formate le nom du joueur au style broadcast MotoGP : "P NOM"
     *   "PedroAcosta"  → "P ACOSTA"
     *   "marc_marquez" → "M MARQUEZ"
     *   "AlexRins"     → "A RINS"  (camelCase détecté)
     */
    private static String formatName(String raw) {
        if (raw == null || raw.isEmpty()) return "???";
        String name = raw.trim().replace("_", " ").replace("-", " ");

        // Tentative de découpage camelCase → "AlexRins" → "Alex Rins"
        if (!name.contains(" ")) {
            name = name.replaceAll("(?<=[a-z])(?=[A-Z])", " ");
        }

        String[] parts = name.trim().toUpperCase().split("\\s+");
        if (parts.length >= 2) {
            String initial = parts[0].substring(0, 1);
            String last    = parts[parts.length - 1];
            if (last.length() > 8) last = last.substring(0, 8);
            return initial + " " + last;
        } else {
            String single  = parts[0];
            String initial = single.substring(0, 1);
            String rest    = single.substring(1, Math.min(single.length(), 9));
            return initial + " " + rest;
        }
    }

    /**
     * Récupère le statut badge d'un pilote dans ClientRaceData.pilotStatuses.
     * Retourne "PIT" par défaut si absent.
     */
    private static String getStatus(String pilotName) {
        if (ClientRaceData.pilotStatuses == null) return "PIT";
        String s = ClientRaceData.pilotStatuses.get(pilotName);
        return (s != null) ? s : "PIT";
    }

    private static void fill(MatrixStack ms, int x1, int y1, int x2, int y2, int color) {
        AbstractGui.fill(ms, x1, y1, x2, y2, color);
    }

    private static float easeOutCubic(float x) {
        float f = Math.max(0f, Math.min(1f, x));
        return (float)(1.0 - Math.pow(1.0 - f, 3));
    }
}