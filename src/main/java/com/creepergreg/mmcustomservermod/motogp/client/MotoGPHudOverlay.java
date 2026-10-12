package com.creepergreg.mmcustomservermod.motogp.client;

import com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData;
import com.creepergreg.mmcustomservermod.motogp.logic.RacePhase;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * MotoGP HUD Overlay — Widget gauche + éléments broadcast
 *
 * Gère :
 *   • Widget gauche (logo, session, laps, START, CHEQUERED FLAG)
 *   • Widget droit (pitlane / procédure de départ)
 *   • Bannière top-center (SIGHTING LAP / WARM UP LAP)
 *   • Watermark
 *   • Délègue la Timing Tower à MotoGPTimingTower.render()
 *
 * EMPLACEMENT :
 *   src/main/java/com/creepergreg/mmcustomservermod/client/MotoGPHudOverlay.java
 */
public class MotoGPHudOverlay {

    // ── Fonts ──────────────────────────────────────────────────────────────────
    private static final ResourceLocation FONT_SESSION = new ResourceLocation("minecraftmodde", "motogpregular");
    private static final ResourceLocation FONT_GP      = new ResourceLocation("minecraftmodde", "motogptextblack");

    // ── Logos ──────────────────────────────────────────────────────────────────
    private static final ResourceLocation LOGO_MOTOGP    = new ResourceLocation("minecraftmodde", "textures/gui/logo_motogp.png");
    private static final ResourceLocation LOGO_MOTO2     = new ResourceLocation("minecraftmodde", "textures/gui/logo_moto2.png");
    private static final ResourceLocation LOGO_MOTO3     = new ResourceLocation("minecraftmodde", "textures/gui/logo_moto3.png");
    private static final ResourceLocation LOGO_WATERMARK = new ResourceLocation("minecraftmodde", "textures/gui/watermark.png");

    // ── Watermark config ────────────────────────────────────────────────────────
    public static int   watermarkWidth  = 48;
    public static int   watermarkHeight = 12;
    public static float watermarkAlpha  = 0.70f;

    // ── Titre complet du GP (partagé avec d'autres classes) ────────────────────
    public static String fullGpTitle = "RED BULL GRAND PRIX OF SAN MARINO";

    // ── Sessions ────────────────────────────────────────────────────────────────
    private static final Map<String, String> SESSION_MAP = new HashMap<>();
    static {
        SESSION_MAP.put("PR",           "PRACTICE");
        SESSION_MAP.put("WUP",          "WARM UP");
        SESSION_MAP.put("GPRAC",        "GRAND PRIX");
        SESSION_MAP.put("RAC",          "GRAND PRIX");
        SESSION_MAP.put("SPR",          "SPRINT");
        SESSION_MAP.put("FP1",          "FP1");
        SESSION_MAP.put("FP2",          "FP2");
        SESSION_MAP.put("Q1",           "QUALIFYING 1");
        SESSION_MAP.put("Q2",           "QUALIFYING 2");
        SESSION_MAP.put("OFFICIAL TEST","OFFICIAL TEST");
    }

    // ── État interne ────────────────────────────────────────────────────────────
    private static MotoGPConfig manualConfig        = new MotoGPConfig();
    private static long         manualStartTimestamp = 0L;
    private static RacePhase lastRecordedPhase    = RacePhase.IDLE;
    private static long         phaseChangeTimestamp = 0L;
    private static boolean      isHiding             = false;
    private static long         hideStartTime        = 0L;

    // Contrôle de la timing tower (tous les 5 tours, 30 secondes)
    private static int lastTowerLap = -1;

    // ── API publique ────────────────────────────────────────────────────────────

    public static void applyConfig(MotoGPConfig newConfig) {
        if (!newConfig.active) {
            hide();
            return;
        }
        manualConfig = newConfig;
        manualConfig.active = true;
        isHiding = false;
        manualStartTimestamp = System.currentTimeMillis();
        if (newConfig.fullName != null && !newConfig.fullName.isEmpty()) {
            fullGpTitle = newConfig.fullName.toUpperCase();
        }
    }

    public static void trigger(String mClass, String gp, String session) {
        MotoGPConfig c = new MotoGPConfig();
        c.category = session.equalsIgnoreCase("SPR") ? "motogp" : mClass;
        c.gpName   = gp.startsWith("#") ? gp : "#" + gp;
        c.session  = session;
        c.active   = true;
        applyConfig(c);
    }

    public static void hide() {
        if (!isHiding) {
            isHiding      = true;
            hideStartTime = System.currentTimeMillis();
        }
    }

    // ── Easing ─────────────────────────────────────────────────────────────────

    private static float easeOutCubic(float x) {
        float f = Math.max(0f, Math.min(1f, x));
        return (float)(1.0 - Math.pow(1.0 - f, 3));
    }

    private static float easeInCubic(float x) {
        float f = Math.max(0f, Math.min(1f, x));
        return f * f * f;
    }

    // ── Dessin ─────────────────────────────────────────────────────────────────

    /**
     * Rectangle avec bevel (coin bas-droit coupé en escalier).
     * Conservé pour la compatibilité avec les widgets existants.
     */
    public static void drawBeveledRect(MatrixStack ms, int x, int y,
                                       int width, int height, int bevel, int color) {
        AbstractGui.fill(ms, x, y, x + width, y + height - bevel, color);
        for (int i = 0; i < bevel; i++) {
            AbstractGui.fill(ms, x, y + height - bevel + i, x + width - (i + 1), y + height - bevel + i + 1, color);
        }
    }

    // ── ÉVÉNEMENT PRINCIPAL ────────────────────────────────────────────────────

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;

        boolean isPlanningMode = (ClientRaceData.phase != RacePhase.IDLE);
        boolean isManualMode   = manualConfig.active && !isPlanningMode;

        if (!isPlanningMode && !isManualMode && !isHiding) {
            // Watermark toujours affiché
            renderWatermark(event.getMatrixStack(), Minecraft.getInstance());
            return;
        }

        Minecraft    mc   = Minecraft.getInstance();
        FontRenderer font = mc.font;
        MatrixStack  ms   = event.getMatrixStack();
        long now = System.currentTimeMillis();

        // Mise à jour de la phase
        if (isPlanningMode && ClientRaceData.phase != lastRecordedPhase) {
            lastRecordedPhase    = ClientRaceData.phase;
            phaseChangeTimestamp = now;
            isHiding             = false;
        }

        long      elapsedMs    = isPlanningMode ? (now - phaseChangeTimestamp) : (now - manualStartTimestamp);
        RacePhase currentPhase = isPlanningMode ? ClientRaceData.phase : RacePhase.IDLE;

        // ── Déclenchement de la timing tower tous les 5 tours (30 s) ────────
        if (isPlanningMode && currentPhase == RacePhase.RACE) {
            int lapsDone = ClientRaceData.totalLaps - ClientRaceData.lapsRemaining;
            if (lapsDone > 0 && lapsDone % 5 == 0 && lapsDone != lastTowerLap) {
                lastTowerLap = lapsDone;
                MotoGPTimingTower.showTower(30_000L);
            }
        }

        // ── Bannière top-center (SIGHTING LAP / WARM UP LAP) ────────────────
        if (currentPhase == RacePhase.SIGHTING_LAP || currentPhase == RacePhase.WARMUP_LAP) {
            renderTopCenterBanner(ms, font, mc, currentPhase, elapsedMs);
        }

        // ── Widget droit (pitlane / procédure de départ) ─────────────────────
        if (isPlanningMode && (currentPhase == RacePhase.WAITING_SIGHTING
                || currentPhase == RacePhase.SIGHTING_LAP
                || currentPhase == RacePhase.WAITING_GRID
                || currentPhase == RacePhase.WARMUP_LAP)) {
            renderRightPitlaneWidget(ms, font, mc, currentPhase, elapsedMs);
        }

        // ── Widget gauche principal ───────────────────────────────────────────
        renderLeftMainWidget(ms, font, mc, currentPhase, elapsedMs, isPlanningMode, isManualMode, now);

        // ── Timing Tower (déléguée à MotoGPTimingTower) ──────────────────────
        if (MotoGPTimingTower.isVisible()) {
            String cat        = isPlanningMode ? ClientRaceData.category : manualConfig.category;
            String gpName     = isPlanningMode ? ClientRaceData.gpName   : manualConfig.gpName;
            String sessKey    = isPlanningMode ? "GRAND PRIX" : manualConfig.session.toUpperCase();
            String sessLabel  = SESSION_MAP.getOrDefault(sessKey, sessKey);
            MotoGPTimingTower.render(ms, font, mc, now, cat, gpName, sessLabel);
        }

        // ── Watermark ────────────────────────────────────────────────────────
        renderWatermark(ms, mc);
    }

    // ── WATERMARK ──────────────────────────────────────────────────────────────

    private void renderWatermark(MatrixStack ms, Minecraft mc) {
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        int x  = sw - watermarkWidth  - 14;
        int y  = sh - watermarkHeight - 12;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.color4f(1f, 1f, 1f, watermarkAlpha);
        mc.getTextureManager().bind(LOGO_WATERMARK);
        RenderSystem.texParameter(3553, 10241, 9729);
        RenderSystem.texParameter(3553, 10240, 9729);
        AbstractGui.blit(ms, x, y, 0, 0,
                watermarkWidth, watermarkHeight,
                watermarkWidth, watermarkHeight);
        RenderSystem.color4f(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }

    // ── WIDGET DROIT (pitlane) ─────────────────────────────────────────────────

    private void renderRightPitlaneWidget(MatrixStack ms, FontRenderer font, Minecraft mc,
                                          RacePhase phase, long elapsedMs) {
        int screenWidth  = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();
        int width  = 116;
        int height = 28;
        int bevel  = 5;
        int sec    = ClientRaceData.timeRemainingSec;

        boolean isWaitingOpening = (phase == RacePhase.WAITING_SIGHTING);
        boolean isSighting       = (phase == RacePhase.SIGHTING_LAP);
        boolean isGridWaiting    = (phase == RacePhase.WAITING_GRID);

        String headerText;
        boolean greenLightOn, redLightOn;
        String contentText;
        int contentColor;

        String currentSession = manualConfig.session.toUpperCase();
        boolean isRaceOrSprint = currentSession.contains("RAC")
                || currentSession.contains("SPR")
                || currentSession.contains("GPRAC");

        if (!isRaceOrSprint) {
            headerText   = currentSession + " SESSION";
            redLightOn   = false;
            greenLightOn = true;
            contentText  = String.format("%d:%02d:%02d", sec / 3600, (sec % 3600) / 60, sec % 60);
            contentColor = 0x33FF00;
        } else if (isGridWaiting) {
            headerText   = "WARM UP LAP IN";
            redLightOn   = true;
            greenLightOn = false;
            contentText  = String.format("%d:%02d:%02d", sec / 3600, (sec % 3600) / 60, sec % 60);
            contentColor = 0xFFFFFF;
        } else if (isWaitingOpening && sec > 0) {
            headerText   = "PIT LANE OPENS IN";
            redLightOn   = true;
            greenLightOn = false;
            contentText  = String.format("%d:%02d:%02d", sec / 3600, (sec % 3600) / 60, sec % 60);
            contentColor = 0xFFFFFF;
        } else if (isSighting && elapsedMs < 3000) {
            headerText   = "PIT LANE IS";
            redLightOn   = false;
            greenLightOn = true;
            contentText  = "OPEN";
            contentColor = 0x33FF00;
        } else if (isSighting && sec <= 180 && sec > 60) {
            headerText   = "3 MINUTES BOARD";
            redLightOn   = true;
            greenLightOn = false;
            contentText  = String.format("0:%02d", sec);
            contentColor = 0xFFAA00;
        } else if (isSighting && sec <= 60 && sec > 0) {
            headerText   = "1 MINUTE - GRID";
            redLightOn   = true;
            greenLightOn = false;
            contentText  = String.format("0:%02d", sec);
            contentColor = 0xFF2200;
        } else if (isSighting && sec > 0) {
            headerText   = "PIT LANE CLOSES IN";
            redLightOn   = false;
            greenLightOn = true;
            contentText  = String.format("%d:%02d:%02d", sec / 3600, (sec % 3600) / 60, sec % 60);
            contentColor = 0xFFFFFF;
        } else {
            headerText   = "PROCEDURE";
            redLightOn   = true;
            greenLightOn = false;
            contentText  = "GRID CLOSED";
            contentColor = 0xFF2200;
        }

        float slideIn  = easeOutCubic(elapsedMs / 350.0f);
        int   finalX   = screenWidth - width - 16;
        int   offscreenX = screenWidth + 20;
        int   baseX    = (int)(offscreenX - ((offscreenX - finalX) * slideIn));

        if (phase == RacePhase.WARMUP_LAP && elapsedMs > 3000) {
            float slideOut = easeInCubic((elapsedMs - 3000) / 300.0f);
            baseX = (int)(finalX + ((offscreenX - finalX) * slideOut));
            if (slideOut >= 1.0f) return;
        }

        int baseY = (screenHeight - height) / 2;

        ms.pushPose();
        drawBeveledRect(ms, baseX, baseY, width, height, bevel, 0xEE0B0B0E);

        ms.pushPose();
        ms.translate(baseX + 6, baseY + 4, 0);
        ms.scale(0.65f, 0.65f, 1f);
        StringTextComponent headerComp = new StringTextComponent(headerText);
        headerComp.setStyle(Style.EMPTY.withFont(FONT_GP).withColor(TextFormatting.WHITE));
        font.draw(ms, headerComp, 0, 0, 0xFFFFFF);
        ms.popPose();

        int lightX = baseX + 6;
        int lightY = baseY + 13;
        int lightW = 10;
        int lightH = 5;
        AbstractGui.fill(ms, lightX, lightY, lightX + lightW, lightY + lightH,
                greenLightOn ? 0xFF00FF00 : 0xFF082B08);
        AbstractGui.fill(ms, lightX, lightY + lightH + 2, lightX + lightW, lightY + (lightH * 2) + 2,
                redLightOn  ? 0xFFFF1111 : 0xFF350808);

        int contentX = lightX + lightW + 6;
        ms.pushPose();
        ms.translate(contentX, baseY + 12, 0);
        ms.scale(1.05f, 1.05f, 1f);
        StringTextComponent mainComp = new StringTextComponent(contentText);
        mainComp.setStyle(Style.EMPTY.withFont(FONT_SESSION));
        font.draw(ms, mainComp, 0, 0, contentColor);
        ms.popPose();

        ms.popPose();
    }

    // ── WIDGET GAUCHE PRINCIPAL ────────────────────────────────────────────────

    private void renderLeftMainWidget(MatrixStack ms, FontRenderer font, Minecraft mc,
                                      RacePhase currentPhase, long elapsedMs,
                                      boolean isPlanningMode, boolean isManualMode, long now) {

        String currentCat = isPlanningMode ? ClientRaceData.category : manualConfig.category;
        String currentGp  = isPlanningMode ? ClientRaceData.gpName   : manualConfig.gpName;

        boolean isStartSequence   = (currentPhase == RacePhase.START_SEQUENCE);
        boolean isRacePhase       = (currentPhase == RacePhase.RACE);
        boolean isFinalLap        = isRacePhase && (ClientRaceData.lapsRemaining == 1);
        boolean isFinishPhase     = (currentPhase == RacePhase.FINISH);
        boolean showFullPresentation = (currentPhase == RacePhase.BROADCAST_START
                || currentPhase == RacePhase.WAITING_SIGHTING);

        String sessionTitle = isPlanningMode
                ? "GRAND PRIX"
                : SESSION_MAP.getOrDefault(manualConfig.session.toUpperCase(), manualConfig.session.toUpperCase());

        StringTextComponent sessionComp = new StringTextComponent(sessionTitle);
        sessionComp.setStyle(Style.EMPTY.withFont(FONT_SESSION).withColor(TextFormatting.WHITE));

        StringTextComponent gpComp = new StringTextComponent(currentGp);
        gpComp.setStyle(Style.EMPTY.withFont(FONT_GP).withColor(TextFormatting.GRAY));

        int paddingLeft = 9;
        int logoHeight  = 12;
        int logoWidth   = 68;
        ResourceLocation logoToDraw = LOGO_MOTOGP;

        if (currentCat.equalsIgnoreCase("moto2")) { logoToDraw = LOGO_MOTO2; logoWidth = 50; }
        if (currentCat.equalsIgnoreCase("moto3")) { logoToDraw = LOGO_MOTO3; logoWidth = 50; }

        // Calcul de la largeur minimale nécessaire
        int maxContentWidth = Math.max(font.width(sessionComp), font.width(gpComp));
        String[] titleLines = fullGpTitle.split("\n");

        if (showFullPresentation) {
            for (String line : titleLines) {
                int w = (int)(font.width(line) * 0.78f);
                if (w > maxContentWidth) maxContentWidth = w;
            }
        } else if (isRacePhase) {
            // Dans ton rendu HUD :
            String lapText = (ClientRaceData.lapsRemaining <= 0) ? "FINAL LAP" : (ClientRaceData.lapsRemaining + " LAPS TO GO");
            maxContentWidth = Math.max(maxContentWidth, font.width(lapText));
        }

        int width  = paddingLeft + Math.max(logoWidth, maxContentWidth) + 12;
        int finalX = 20;
        int startX = -width - 30;
        int baseX;

        if (isHiding) {
            float hideProgress = easeInCubic((now - hideStartTime) / 400.0f);
            baseX = (int)(finalX - ((finalX - startX) * hideProgress));
            if (hideProgress >= 1.0f) {
                isHiding = false;
                if (!isPlanningMode) manualConfig.active = false;
                return;
            }
        } else {
            float slideProgress = easeOutCubic(elapsedMs / 450.0f);
            baseX = (int)(startX + ((finalX - startX) * slideProgress));
        }

        int baseY = 20;
        ms.pushPose();

        if (showFullPresentation) {
            // ── Mode présentation complète (début de broadcast) ──────────────
            int headerHeight = 32;
            int lineHeight   = 10;
            int bodyHeight   = (titleLines.length * lineHeight) + 6;
            int footerHeight = 16;
            int totalHeight  = headerHeight + bodyHeight + footerHeight;
            int bevel        = 6;

            drawBeveledRect(ms, baseX, baseY, width, totalHeight, bevel, 0xEE0B0B0E);

            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            mc.getTextureManager().bind(logoToDraw);
            AbstractGui.blit(ms, baseX + paddingLeft, baseY + 5, 0, 0,
                    logoWidth, logoHeight, logoWidth, logoHeight);
            font.draw(ms, sessionComp, baseX + paddingLeft, baseY + 19, 0xFFFFFF);

            int redLineY = baseY + headerHeight - 1;
            AbstractGui.fill(ms, baseX, redLineY, baseX + width, redLineY + 1, 0xFFE2001A);

            int textY = redLineY + 5;
            for (String line : titleLines) {
                ms.pushPose();
                ms.translate(baseX + paddingLeft, textY, 0);
                ms.scale(0.78f, 0.78f, 1f);
                StringTextComponent lineComp = new StringTextComponent(line);
                lineComp.setStyle(Style.EMPTY.withFont(FONT_GP).withColor(TextFormatting.WHITE));
                font.draw(ms, lineComp, 0, 0, 0xFFFFFF);
                ms.popPose();
                textY += lineHeight;
            }

            int sepY = textY + 2;
            AbstractGui.fill(ms, baseX + paddingLeft, sepY,
                    baseX + width - paddingLeft, sepY + 1, 0x44FFFFFF);

            ms.pushPose();
            ms.translate(baseX + paddingLeft, sepY + 4, 0);
            ms.scale(0.85f, 0.85f, 1f);
            font.draw(ms, gpComp, 0, 0, 0xAAAAAA);
            ms.popPose();

        } else {
            // ── Mode compact (course en cours, qualifications, etc.) ──────────
            float unfoldProgress = easeOutCubic(elapsedMs / 400.0f);
            int   headerHeight   = 20;

            if (unfoldProgress > 0.01f) {
                if (isStartSequence) {
                    headerHeight = (int)(20 + (32 * unfoldProgress));
                } else {
                    headerHeight = (isRacePhase || isFinishPhase)
                            ? (int)(20 + (26 * unfoldProgress))
                            : (int)(20 + (14 * unfoldProgress));
                }
            }

            int footerHeight = 14;
            int bevel        = 5;

            AbstractGui.fill(ms, baseX, baseY, baseX + width, baseY + headerHeight, 0xEE0B0B0E);

            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            mc.getTextureManager().bind(logoToDraw);
            AbstractGui.blit(ms, baseX + paddingLeft, baseY + 4, 0, 0,
                    logoWidth, logoHeight, logoWidth, logoHeight);

            if (unfoldProgress > 0.1f) {
                int sessionY = baseY + 18;
                font.draw(ms, sessionComp, baseX + paddingLeft, sessionY, 0xFFFFFF);

                if (isStartSequence) {
                    // "START" en grand, jaune or
                    ms.pushPose();
                    ms.translate(baseX + paddingLeft, sessionY + 8, 0);
                    ms.scale(1.35f, 1.35f, 1f);
                    StringTextComponent startComp = new StringTextComponent("START");
                    startComp.setStyle(Style.EMPTY.withFont(FONT_GP).withColor(TextFormatting.YELLOW));
                    font.draw(ms, startComp, 0, 0, 0xFFD700);
                    ms.popPose();

                } else if (isRacePhase) {
                    // Laps restants (la tower gère le classement)
                    if (isFinalLap) {
                        StringTextComponent finalLapComp = new StringTextComponent("FINAL LAP");
                        finalLapComp.setStyle(Style.EMPTY.withFont(FONT_SESSION).withColor(TextFormatting.GOLD));
                        font.draw(ms, finalLapComp, baseX + paddingLeft, sessionY + 12, 0xFFCC00);
                    } else {
                        String lapsText = ClientRaceData.lapsRemaining + " LAPS TO GO";
                        StringTextComponent lapsComp = new StringTextComponent(lapsText);
                        lapsComp.setStyle(Style.EMPTY.withFont(FONT_SESSION).withColor(TextFormatting.WHITE));
                        font.draw(ms, lapsComp, baseX + paddingLeft, sessionY + 12, 0xFFFFFF);
                    }

                } else if (isFinishPhase) {
                    StringTextComponent finishComp = new StringTextComponent("CHEQUERED FLAG");
                    finishComp.setStyle(Style.EMPTY.withFont(FONT_SESSION).withColor(TextFormatting.GREEN));
                    font.draw(ms, finishComp, baseX + paddingLeft, sessionY + 12, 0x33FF00);
                }
            }

            int lineY     = baseY + headerHeight - 1;
            int lineColor = isFinishPhase ? 0xFF33FF00 : 0xFFE2001A;
            AbstractGui.fill(ms, baseX, lineY, baseX + width, lineY + 1, lineColor);

            int footerY  = baseY + headerHeight;
            int footerBg = isFinishPhase ? 0xFF002200 : 0xFF050505;
            drawBeveledRect(ms, baseX, footerY, width, footerHeight, bevel, footerBg);
            font.draw(ms, gpComp, baseX + paddingLeft, footerY + 3, 0xAAAAAA);
        }

        ms.popPose();
    }

    // ── BANNIÈRE TOP-CENTER ─────────────────────────────────────────────────────

    private void renderTopCenterBanner(MatrixStack ms, FontRenderer font, Minecraft mc,
                                       RacePhase phase, long elapsedMs) {
        String text = (phase == RacePhase.WARMUP_LAP) ? "WARM UP LAP" : "SIGHTING LAP";

        StringTextComponent textComp = new StringTextComponent(text);
        textComp.setStyle(Style.EMPTY.withFont(FONT_SESSION).withColor(TextFormatting.WHITE));

        int textWidth   = font.width(textComp);
        int bannerWidth = textWidth + 30;
        int bannerHeight = 18;
        int bevel        = 5;

        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int bannerX     = (screenWidth - bannerWidth) / 2;

        float slideDown = easeOutCubic(elapsedMs / 350.0f);
        int   bannerY   = (int)(-bannerHeight - 5 + ((15 + bannerHeight + 5) * slideDown));

        ms.pushPose();
        drawBeveledRect(ms, bannerX, bannerY, bannerWidth, bannerHeight, bevel, 0xEE0B0B0E);
        AbstractGui.fill(ms, bannerX, bannerY + bannerHeight - 1,
                bannerX + bannerWidth - bevel, bannerY + bannerHeight, 0xFFE2001A);

        int textX = bannerX + (bannerWidth - textWidth) / 2;
        int textY = bannerY + (bannerHeight - font.lineHeight) / 2;
        font.draw(ms, textComp, textX, textY, 0xFFFFFF);
        ms.popPose();
    }
}