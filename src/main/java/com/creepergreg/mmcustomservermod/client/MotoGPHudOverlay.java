package com.creepergreg.mmcustomservermod.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import com.creepergreg.mmcustomservermod.logic.RacePhase;
import com.creepergreg.mmcustomservermod.network.ClientRaceData;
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

public class MotoGPHudOverlay {

    // --- POLICES ---
    private static final ResourceLocation FONT_SESSION = new ResourceLocation("minecraftmodde", "motogpregular");
    private static final ResourceLocation FONT_GP = new ResourceLocation("minecraftmodde", "motogptextblack");

    // --- LOGOS & WATERMARK ---
    private static final ResourceLocation LOGO_MOTOGP = new ResourceLocation("minecraftmodde", "textures/gui/logo_motogp.png");
    private static final ResourceLocation LOGO_MOTO2 = new ResourceLocation("minecraftmodde", "textures/gui/logo_moto2.png");
    private static final ResourceLocation LOGO_MOTO3 = new ResourceLocation("minecraftmodde", "textures/gui/logo_moto3.png");
    private static final ResourceLocation LOGO_WATERMARK = new ResourceLocation("minecraftmodde", "textures/gui/watermark.png");

    // Paramètres du Watermark (ajustables selon la taille de votre PNG)
    public static int watermarkWidth = 48;
    public static int watermarkHeight = 22;
    public static float watermarkAlpha = 0.75f;

    // Titre long de l'épreuve (Img 2 n°2)
    public static String fullGpTitle = "RED BULL\nGRAND PRIX OF\nSAN MARINO AND\nTHE RIMINI\nRIVIERA";

    private static final Map<String, String> SESSION_MAP = new HashMap<>();
    static {
        SESSION_MAP.put("PR", "PRACTICE");
        SESSION_MAP.put("WUP", "WARM UP");
        SESSION_MAP.put("GPRAC", "GRAND PRIX");
        SESSION_MAP.put("RAC", "GRAND PRIX");
        SESSION_MAP.put("SPR", "SPRINT");
        SESSION_MAP.put("FP1", "FP1");
        SESSION_MAP.put("FP2", "FP2");
        SESSION_MAP.put("Q1", "Q1");
        SESSION_MAP.put("Q2", "Q2");
    }

    private static MotoGPConfig manualConfig = new MotoGPConfig();
    private static long manualStartTimestamp = 0;

    private static RacePhase lastRecordedPhase = RacePhase.IDLE;
    private static long phaseChangeTimestamp = 0;

    private static boolean isHiding = false;
    private static long hideStartTime = 0;

    // --- BISEAU PARFAIT À 45° EN BAS À DROITE ---
    public static void drawBeveledRect(MatrixStack ms, int x, int y, int width, int height, int bevel, int color) {
        AbstractGui.fill(ms, x, y, x + width, y + height - bevel, color);
        for (int i = 0; i < bevel; i++) {
            int currentY = y + height - bevel + i;
            int lineWidth = width - (i + 1);
            AbstractGui.fill(ms, x, currentY, x + lineWidth, currentY + 1, color);
        }
    }

    public static void applyConfig(MotoGPConfig newConfig) {
        if (!newConfig.active) {
            hide();
            return;
        }
        manualConfig = newConfig;
        manualConfig.active = true;
        isHiding = false;
        manualStartTimestamp = System.currentTimeMillis();
    }

    public static void trigger(String mClass, String gp, String session) {
        MotoGPConfig c = new MotoGPConfig();
        c.category = session.equalsIgnoreCase("SPR") ? "motogp" : mClass;
        c.gpName = gp.startsWith("#") ? gp : "#" + gp;
        c.session = session;
        c.active = true;
        applyConfig(c);
    }

    public static void hide() {
        if (!isHiding) {
            isHiding = true;
            hideStartTime = System.currentTimeMillis();
        }
    }

    private static float easeOutCubic(float x) {
        float f = Math.max(0.0f, Math.min(1.0f, x));
        return (float) (1.0 - Math.pow(1.0 - f, 3));
    }

    private static float easeInCubic(float x) {
        float f = Math.max(0.0f, Math.min(1.0f, x));
        return f * f * f;
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;

        boolean isPlanningMode = (ClientRaceData.phase != RacePhase.IDLE);
        boolean isManualMode = manualConfig.active && !isPlanningMode;

        if (!isPlanningMode && !isManualMode && !isHiding) return;

        Minecraft mc = Minecraft.getInstance();
        FontRenderer font = mc.font;
        MatrixStack matrixStack = event.getMatrixStack();

        long now = System.currentTimeMillis();

        if (isPlanningMode && ClientRaceData.phase != lastRecordedPhase) {
            lastRecordedPhase = ClientRaceData.phase;
            phaseChangeTimestamp = now;
            isHiding = false;
        }

        long elapsedMs = isPlanningMode ? (now - phaseChangeTimestamp) : (now - manualStartTimestamp);
        RacePhase currentPhase = isPlanningMode ? ClientRaceData.phase : RacePhase.IDLE;

        // 1. BANDEAU HAUT-CENTRE
        if (currentPhase == RacePhase.SIGHTING_LAP || currentPhase == RacePhase.WARMUP_LAP) {
            renderTopCenterBanner(matrixStack, font, mc, currentPhase, elapsedMs);
        }

        // 2. DÉCOMPTE PIT LANE / WARM UP (Centré verticalement à droite)
        if (isPlanningMode && (currentPhase == RacePhase.WAITING_SIGHTING
                || currentPhase == RacePhase.SIGHTING_LAP
                || currentPhase == RacePhase.WAITING_GRID
                || currentPhase == RacePhase.WARMUP_LAP)) {
            renderRightPitlaneWidget(matrixStack, font, mc, currentPhase, elapsedMs);
        }

        // 3. WIDGET GAUCHE
        renderLeftMainWidget(matrixStack, font, mc, currentPhase, elapsedMs, isPlanningMode, isManualMode, now);

        // 4. WATERMARK EN BAS À DROITE (Lissé)
        renderWatermark(matrixStack, mc);
    }

    // =========================================================================
    // WATERMARK EN BAS À DROITE (Lissage bilinéaire activé)
    // =========================================================================
    private void renderWatermark(MatrixStack matrixStack, Minecraft mc) {
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();

        int x = screenWidth - watermarkWidth - 14;
        int y = screenHeight - watermarkHeight - 12;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, watermarkAlpha);

        mc.getTextureManager().bind(LOGO_WATERMARK);

        // Active le filtre linéaire OpenGL pour supprimer les pixels en escalier
        RenderSystem.texParameter(3553, 10241, 9729); // GL_TEXTURE_MIN_FILTER = GL_LINEAR
        RenderSystem.texParameter(3553, 10240, 9729); // GL_TEXTURE_MAG_FILTER = GL_LINEAR

        AbstractGui.blit(matrixStack, x, y, 0.0F, 0.0F, watermarkWidth, watermarkHeight, watermarkWidth, watermarkHeight);

        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    // =========================================================================
    // WIDGET DÉCOMPTE PIT LANE (Largeur ajustée & Centré au milieu à droite)
    // =========================================================================
    private void renderRightPitlaneWidget(MatrixStack matrixStack, FontRenderer font, Minecraft mc, RacePhase phase, long elapsedMs) {
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();

        // Boîte compacte sans vide à droite
        int width = 104;
        int height = 28;
        int bevel = 5;

        int sec = ClientRaceData.timeRemainingSec;

        boolean isWaitingOpening = (phase == RacePhase.WAITING_SIGHTING);
        boolean isSighting = (phase == RacePhase.SIGHTING_LAP);
        boolean isGridWaiting = (phase == RacePhase.WAITING_GRID);

        String headerText;
        boolean greenLightOn;
        boolean redLightOn;
        String contentText;
        int contentColor;

        if (isGridWaiting) {
            headerText = "WARM UP LAP STARTS IN";
            redLightOn = true;
            greenLightOn = false;
            contentText = String.format("%d:%02d:%02d", sec / 3600, (sec % 3600) / 60, sec % 60);
            contentColor = 0xFFFFFF;

        } else if (isWaitingOpening && sec > 0) {
            headerText = "PIT LANE OPENS IN";
            redLightOn = true;
            greenLightOn = false;
            contentText = String.format("%d:%02d:%02d", sec / 3600, (sec % 3600) / 60, sec % 60);
            contentColor = 0xFFFFFF;

        } else if (isSighting && elapsedMs < 3000) {
            // OPEN pendant 3s
            headerText = "PIT LANE IS";
            redLightOn = false;
            greenLightOn = true;
            contentText = "OPEN";
            contentColor = 0x33FF00;

        } else if (isSighting && elapsedMs < 5000) {
            // Chrono vert pendant 2s
            headerText = "PIT LANE CLOSES IN";
            redLightOn = false;
            greenLightOn = true;
            contentText = String.format("%d:%02d:%02d", sec / 3600, (sec % 3600) / 60, sec % 60);
            contentColor = 0x33FF00;

        } else if (isSighting && sec > 0) {
            // Chrono blanc
            headerText = "PIT LANE CLOSES IN";
            redLightOn = false;
            greenLightOn = true;
            contentText = String.format("%d:%02d:%02d", sec / 3600, (sec % 3600) / 60, sec % 60);
            contentColor = 0xFFFFFF;

        } else {
            // CLOSED en rouge
            headerText = "PIT LANE IS";
            redLightOn = true;
            greenLightOn = false;
            contentText = "CLOSED";
            contentColor = 0xFF2200;
        }

        // Animation d'entrée et de sortie fluide par la droite
        float slideIn = easeOutCubic(elapsedMs / 350.0f);
        int finalX = screenWidth - width - 16;
        int offscreenX = screenWidth + 20;

        int baseX = (int) (offscreenX - ((offscreenX - finalX) * slideIn));

        if (phase == RacePhase.WARMUP_LAP && elapsedMs > 3000) {
            float slideOut = easeInCubic((elapsedMs - 3000) / 300.0f);
            baseX = (int) (finalX + ((offscreenX - finalX) * slideOut));
            if (slideOut >= 1.0f) return;
        }

        // Positionné au centre vertical sur le bord droit de l'écran
        int baseY = (screenHeight - height) / 2;

        matrixStack.pushPose();

        // Fond biseauté
        drawBeveledRect(matrixStack, baseX, baseY, width, height, bevel, 0xEE0B0B0E);

        // 1. En-tête
        matrixStack.pushPose();
        matrixStack.translate(baseX + 8, baseY + 4, 0);
        matrixStack.scale(0.70f, 0.70f, 1.0f);
        StringTextComponent headerComp = new StringTextComponent(headerText);
        headerComp.setStyle(Style.EMPTY.withFont(FONT_GP).withColor(TextFormatting.WHITE));
        font.draw(matrixStack, headerComp, 0, 0, 0xFFFFFF);
        matrixStack.popPose();

        // 2. Feux indicateurs
        int lightX = baseX + 8;
        int lightY = baseY + 13;
        int lightW = 12;
        int lightH = 5;

        int redColor = redLightOn ? 0xFFFF1111 : 0xFF350808;
        int greenColor = greenLightOn ? 0xFF00FF00 : 0xFF082B08;

        AbstractGui.fill(matrixStack, lightX, lightY, lightX + lightW, lightY + lightH, redColor);
        AbstractGui.fill(matrixStack, lightX, lightY + lightH + 2, lightX + lightW, lightY + (lightH * 2) + 2, greenColor);

        // 3. Chrono ou texte OPEN / CLOSED (aligné immédiatement après les feux)
        int contentX = lightX + lightW + 6;
        matrixStack.pushPose();
        matrixStack.translate(contentX, baseY + 12, 0);
        matrixStack.scale(1.15f, 1.15f, 1.0f);
        StringTextComponent mainComp = new StringTextComponent(contentText);
        mainComp.setStyle(Style.EMPTY.withFont(FONT_SESSION));
        font.draw(matrixStack, mainComp, 0, 0, contentColor);
        matrixStack.popPose();

        matrixStack.popPose();
    }

    // =========================================================================
    // WIDGET GAUCHE (Présentation complète Img 2 n°2 ou Compact)
    // =========================================================================
    private void renderLeftMainWidget(MatrixStack matrixStack, FontRenderer font, Minecraft mc, RacePhase currentPhase,
                                      long elapsedMs, boolean isPlanningMode, boolean isManualMode, long now) {
        String currentCat = isPlanningMode ? ClientRaceData.category : manualConfig.category;
        String currentGp = isPlanningMode ? ClientRaceData.gpName : manualConfig.gpName;

        boolean isRacePhase = (currentPhase == RacePhase.RACE);
        boolean isFinalLap = isRacePhase && (ClientRaceData.lapsRemaining == 1);
        boolean isFinishPhase = (currentPhase == RacePhase.FINISH);

        boolean showFullPresentation = (currentPhase == RacePhase.BROADCAST_START || currentPhase == RacePhase.WAITING_SIGHTING);

        String sessionTitle = isPlanningMode ? "GRAND PRIX" : SESSION_MAP.getOrDefault(manualConfig.session.toUpperCase(), manualConfig.session.toUpperCase());

        StringTextComponent sessionComp = new StringTextComponent(sessionTitle);
        sessionComp.setStyle(Style.EMPTY.withFont(FONT_SESSION).withColor(TextFormatting.WHITE));

        StringTextComponent gpComp = new StringTextComponent(currentGp);
        gpComp.setStyle(Style.EMPTY.withFont(FONT_GP).withColor(TextFormatting.GRAY));

        int paddingLeft = 9;
        int logoHeight = 12;
        int logoWidth = 68;
        ResourceLocation logoToDraw = LOGO_MOTOGP;

        if (currentCat.equalsIgnoreCase("moto2")) {
            logoToDraw = LOGO_MOTO2;
            logoWidth = 50;
        } else if (currentCat.equalsIgnoreCase("moto3")) {
            logoToDraw = LOGO_MOTO3;
            logoWidth = 50;
        }

        int maxContentWidth = Math.max(font.width(sessionComp), font.width(gpComp));
        String[] titleLines = fullGpTitle.split("\n");
        if (showFullPresentation) {
            for (String line : titleLines) {
                int w = (int) (font.width(line) * 0.78f);
                if (w > maxContentWidth) maxContentWidth = w;
            }
        } else if (isRacePhase) {
            String lapText = isFinalLap ? "FINAL LAP" : ("LAPS " + ClientRaceData.lapsRemaining);
            maxContentWidth = Math.max(maxContentWidth, font.width(lapText));
        }

        int width = paddingLeft + Math.max(logoWidth, maxContentWidth) + 12;

        int finalX = 20;
        int startX = -width - 30;
        int baseX;

        if (isHiding) {
            float hideProgress = easeInCubic((now - hideStartTime) / 300.0f);
            baseX = (int) (finalX - ((finalX - startX) * hideProgress));
            if (hideProgress >= 1.0f) {
                isHiding = false;
                if (!isPlanningMode) manualConfig.active = false;
                return;
            }
        } else {
            float slideProgress = easeOutCubic(elapsedMs / 350.0f);
            baseX = (int) (startX + ((finalX - startX) * slideProgress));
        }
        int baseY = 20;

        matrixStack.pushPose();

        if (showFullPresentation) {
            // Version Étendue (Img 2 n°2)
            int headerHeight = 32;
            int lineHeight = 10;
            int bodyHeight = (titleLines.length * lineHeight) + 6;
            int footerHeight = 16;
            int totalHeight = headerHeight + bodyHeight + footerHeight;
            int bevel = 6;

            drawBeveledRect(matrixStack, baseX, baseY, width, totalHeight, bevel, 0xEE0B0B0E);

            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            mc.getTextureManager().bind(logoToDraw);
            AbstractGui.blit(matrixStack, baseX + paddingLeft, baseY + 5, 0, 0, logoWidth, logoHeight, logoWidth, logoHeight);
            font.draw(matrixStack, sessionComp, baseX + paddingLeft, baseY + 19, 0xFFFFFF);

            int redLineY = baseY + headerHeight - 1;
            AbstractGui.fill(matrixStack, baseX, redLineY, baseX + width, redLineY + 1, 0xFFCC0000);

            int textY = redLineY + 5;
            for (String line : titleLines) {
                matrixStack.pushPose();
                matrixStack.translate(baseX + paddingLeft, textY, 0);
                matrixStack.scale(0.78f, 0.78f, 1.0f);
                StringTextComponent lineComp = new StringTextComponent(line);
                lineComp.setStyle(Style.EMPTY.withFont(FONT_GP).withColor(TextFormatting.WHITE));
                font.draw(matrixStack, lineComp, 0, 0, 0xFFFFFF);
                matrixStack.popPose();
                textY += lineHeight;
            }

            int sepY = textY + 2;
            AbstractGui.fill(matrixStack, baseX + paddingLeft, sepY, baseX + width - paddingLeft, sepY + 1, 0x44FFFFFF);

            matrixStack.pushPose();
            matrixStack.translate(baseX + paddingLeft, sepY + 4, 0);
            matrixStack.scale(0.85f, 0.85f, 1.0f);
            font.draw(matrixStack, gpComp, 0, 0, 0xAAAAAA);
            matrixStack.popPose();

        } else {
            // Version Compacte
            float unfoldProgress = easeOutCubic(elapsedMs / 350.0f);
            int headerHeight = 20;
            if (unfoldProgress > 0.01f) {
                headerHeight = (isRacePhase || isFinishPhase) ? (int) (20 + (26 * unfoldProgress)) : (int) (20 + (14 * unfoldProgress));
            }

            int footerHeight = 14;
            int bevel = 5;

            AbstractGui.fill(matrixStack, baseX, baseY, baseX + width, baseY + headerHeight, 0xEE0B0B0E);

            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            mc.getTextureManager().bind(logoToDraw);
            AbstractGui.blit(matrixStack, baseX + paddingLeft, baseY + 4, 0, 0, logoWidth, logoHeight, logoWidth, logoHeight);

            if (unfoldProgress > 0.1f) {
                int sessionY = baseY + 18;
                font.draw(matrixStack, sessionComp, baseX + paddingLeft, sessionY, 0xFFFFFF);

                if (isRacePhase) {
                    if (isFinalLap) {
                        StringTextComponent finalLapComp = new StringTextComponent("FINAL LAP");
                        finalLapComp.setStyle(Style.EMPTY.withFont(FONT_SESSION).withColor(TextFormatting.GOLD));
                        font.draw(matrixStack, finalLapComp, baseX + paddingLeft, sessionY + 12, 0xFFCC00);
                    } else {
                        String lapsText = "LAPS " + ClientRaceData.lapsRemaining;
                        StringTextComponent lapsComp = new StringTextComponent(lapsText);
                        lapsComp.setStyle(Style.EMPTY.withFont(FONT_SESSION).withColor(TextFormatting.WHITE));
                        font.draw(matrixStack, lapsComp, baseX + paddingLeft, sessionY + 12, 0xFFFFFF);
                    }
                } else if (isFinishPhase) {
                    StringTextComponent finishComp = new StringTextComponent("CHEQUERED FLAG");
                    finishComp.setStyle(Style.EMPTY.withFont(FONT_SESSION).withColor(TextFormatting.GREEN));
                    font.draw(matrixStack, finishComp, baseX + paddingLeft, sessionY + 12, 0x33FF00);
                }
            }

            int lineY = baseY + headerHeight - 1;
            int lineColor = isFinishPhase ? 0xFF33FF00 : 0xFFCC0000;
            AbstractGui.fill(matrixStack, baseX, lineY, baseX + width, lineY + 1, lineColor);

            int footerY = baseY + headerHeight;
            int footerBg = isFinishPhase ? 0xFF002200 : 0xFF050505;
            drawBeveledRect(matrixStack, baseX, footerY, width, footerHeight, bevel, footerBg);

            font.draw(matrixStack, gpComp, baseX + paddingLeft, footerY + 3, 0xAAAAAA);
        }

        matrixStack.popPose();
    }

    // =========================================================================
    // BANDEAU HAUT-CENTRE
    // =========================================================================
    private void renderTopCenterBanner(MatrixStack matrixStack, FontRenderer font, Minecraft mc, RacePhase phase, long elapsedMs) {
        String text = (phase == RacePhase.WARMUP_LAP) ? "WARM UP LAP" : "SIGHTING LAP";

        StringTextComponent textComp = new StringTextComponent(text);
        textComp.setStyle(Style.EMPTY.withFont(FONT_SESSION).withColor(TextFormatting.WHITE));

        int textWidth = font.width(textComp);
        int bannerWidth = textWidth + 30;
        int bannerHeight = 18;
        int bevel = 5;

        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int bannerX = (screenWidth - bannerWidth) / 2;

        float slideDown = easeOutCubic(elapsedMs / 350.0f);
        int bannerY = (int) (-bannerHeight - 5 + ((15 + bannerHeight + 5) * slideDown));

        matrixStack.pushPose();

        drawBeveledRect(matrixStack, bannerX, bannerY, bannerWidth, bannerHeight, bevel, 0xEE0B0B0E);
        AbstractGui.fill(matrixStack, bannerX, bannerY + bannerHeight - 1, bannerX + bannerWidth - bevel, bannerY + bannerHeight, 0xFFCC0000);

        int textX = bannerX + (bannerWidth - textWidth) / 2;
        int textY = bannerY + (bannerHeight - font.lineHeight) / 2;
        font.draw(matrixStack, textComp, textX, textY, 0xFFFFFF);

        matrixStack.popPose();
    }
}