package com.creepergreg.mmcustomservermod.motogp.hud.session;

import com.creepergreg.mmcustomservermod.motogp.hud.IHudComponent;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudAnimationController;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudRenderUtils;
import com.creepergreg.mmcustomservermod.motogp.hud.tower.TimingTowerHud;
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

public class SessionBadgeHud implements IHudComponent {

    private static final ResourceLocation LOGO_MOTOGP = new ResourceLocation("minecraftmodde", "textures/gui/logo_motogp.png");
    private static final ResourceLocation LOGO_MOTO2  = new ResourceLocation("minecraftmodde", "textures/gui/logo_moto2.png");
    private static final ResourceLocation LOGO_MOTO3  = new ResourceLocation("minecraftmodde", "textures/gui/logo_moto3.png");
    private static final ResourceLocation LOGO_SPRINT = new ResourceLocation("minecraftmodde", "textures/gui/logo_mgp_sprint.png");

    private enum BadgeState {
        HIDDEN, ENTERING, VISIBLE, EXITING_TO_HIDE, EXITING_TO_REPLACE, FOLDING_TO_NONE
    }

    private BadgeState state = BadgeState.HIDDEN;
    private String activeCategory = "MotoGP";
    private String activeSession  = "";
    private String activeHashtag  = "";
    private String pendingCategory = "MotoGP";
    private String pendingSession  = "";
    private String pendingHashtag  = "";

    private long stateStartTime = 0L;
    private int  exitStartX     = 18;
    private int  lastSeenAnimId = -1;
    // Une reprise de course peut afficher silencieusement le HUD sans changer
    // hudAnimationId. Detecter aussi le changement de visibilite.
    private boolean lastSeenHudVisible = false;

    private RacePhase lastSeenPhase = RacePhase.IDLE;
    // A first client sync / map reconnection must never replay LIGHTS OUT.
    private boolean initialPhaseObserved = false;
    private int hideInitialHeight = 66;
    private boolean hideHadTimer = false;

    private long finishTimestamp = 0L;
    private boolean isAutoFoldingTimer = false;
    private long autoFoldStartTime = 0L;
    private boolean timerAutoFolded = false;

    private long raceStartTimestamp = 0L;
    private boolean towerTriggered = false;

    private static int currentBadgeWidth = 112;

    private static boolean isRedFlagDisplay() {
        return ClientRaceData.activeFlag != null &&
                ClientRaceData.activeFlag.toUpperCase(java.util.Locale.ROOT).contains("RED");
    }

    public static int getBadgeWidth() {
        return Math.max(96, currentBadgeWidth);
    }

    public static String formatSessionLabel(String rawSession, String category) {
        if (rawSession == null || rawSession.trim().isEmpty() || rawSession.equalsIgnoreCase("none")) {
            return "";
        }
        String s = rawSession.replace("_", " ").trim().toUpperCase();
        switch (s) {
            case "FP1": return "FP1";
            case "PR":
            case "PRACTICE": return "PRACTICE";
            case "FP2": return "FP2";
            case "Q1": return "QUALIFYING 1";
            case "Q2": return "QUALIFYING 2";
            case "WUP":
            case "WARM UP": return "WUP";
            case "SPR":
            case "SPRINT": return "SPRINT";
            case "RAC":
            case "RACE":
            case "GPRAC":
            case "GRAND PRIX":
                if (category != null && (category.equalsIgnoreCase("Moto2") || category.equalsIgnoreCase("Moto3"))) {
                    return "RACE";
                } else {
                    return "GRAND PRIX";
                }
            default: return s;
        }
    }

    public static boolean isTimedSession(String session) {
        if (session == null || session.trim().isEmpty()) return false;
        String s = session.replace("_", " ").trim().toUpperCase();
        if (s.equals("SPRINT") || s.equals("SPR") || s.equals("RACE") || s.equals("GRAND PRIX") || s.equals("RAC") || s.equals("GPRAC") || s.equals("NONE")) {
            return false;
        }
        return s.equals("PR") || s.equals("PRACTICE")
                || s.startsWith("FP")
                || s.equals("Q1") || s.equals("Q2") || s.startsWith("QUAL")
                || s.contains("WARM") || s.equals("WUP");
    }

    @Override
    public boolean isVisible() {
        return true;
    }

    @Override
    public void render(MatrixStack ms, Minecraft mc, FontRenderer font, float partialTicks) {
        if (!TimingTowerHud.isFullyHidden()) {
            return;
        }

        long now = System.currentTimeMillis();

        if (ClientRaceData.hudAnimationId != lastSeenAnimId
                || ClientRaceData.hudVisible != lastSeenHudVisible) {
            lastSeenAnimId = ClientRaceData.hudAnimationId;
            lastSeenHudVisible = ClientRaceData.hudVisible;
            raceStartTimestamp = 0L;
            towerTriggered = false;

            if (ClientRaceData.hudVisible) {
                state = BadgeState.ENTERING;
                stateStartTime = now;
                activeCategory = ClientRaceData.category != null ? ClientRaceData.category : "MotoGP";
                activeSession  = ClientRaceData.session  != null ? ClientRaceData.session  : "";
                activeHashtag  = ClientRaceData.gpName   != null ? ClientRaceData.gpName   : "";
                timerAutoFolded = false;
                isAutoFoldingTimer = false;
                finishTimestamp = 0L;
            } else {
                if (state != BadgeState.HIDDEN) {
                    state = BadgeState.EXITING_TO_HIDE;
                    stateStartTime = now;
                    exitStartX = 18;
                    boolean isTimed = isTimedSession(activeSession);
                    boolean isSessionRunning = isTimed && (ClientRaceData.phase == RacePhase.RACE || ClientRaceData.phase == RacePhase.FINISH);
                    boolean isPreSession = isTimed && (ClientRaceData.phase != RacePhase.RACE && ClientRaceData.phase != RacePhase.FINISH && ClientRaceData.timeRemainingSec > 0);
                    hideHadTimer = (isSessionRunning || isPreSession) && !timerAutoFolded;
                    hideInitialHeight = hideHadTimer ? (isSessionRunning ? 66 : 48) : (activeSession.isEmpty() ? 20 : 32);
                }
            }
        }

        if (state == BadgeState.HIDDEN) return;

        String targetCat  = ClientRaceData.category != null ? ClientRaceData.category : "MotoGP";
        String targetSess = ClientRaceData.session  != null ? ClientRaceData.session  : "";
        String targetTag  = ClientRaceData.gpName   != null ? ClientRaceData.gpName   : "";

        boolean sessionBecameNone = (targetSess.isEmpty() || targetSess.equalsIgnoreCase("none")) && !activeSession.isEmpty();

        if (sessionBecameNone && (state == BadgeState.VISIBLE || state == BadgeState.ENTERING)) {
            state = BadgeState.FOLDING_TO_NONE;
            stateStartTime = now;
            pendingCategory = targetCat;
            pendingHashtag = targetTag;
            hideInitialHeight = (isTimedSession(activeSession) && !timerAutoFolded) ? 66 : 32;
            raceStartTimestamp = 0L;
            towerTriggered = false;
        } else {
            boolean dataChanged = !targetCat.equalsIgnoreCase(activeCategory)
                    || !targetSess.equalsIgnoreCase(activeSession)
                    || !targetTag.equalsIgnoreCase(activeHashtag);

            if (dataChanged && (state == BadgeState.VISIBLE || state == BadgeState.ENTERING)) {
                pendingCategory = targetCat;
                pendingSession  = targetSess;
                pendingHashtag  = targetTag;
                exitStartX      = 18;
                state           = BadgeState.EXITING_TO_REPLACE;
                stateStartTime  = now;
                timerAutoFolded = false;
                isAutoFoldingTimer = false;
                finishTimestamp = 0L;
                raceStartTimestamp = 0L;
                towerTriggered = false;
            }
        }

        if (!initialPhaseObserved) {
            initialPhaseObserved = true;
            lastSeenPhase = ClientRaceData.phase;
        }
        if (ClientRaceData.phase != lastSeenPhase) {
            RacePhase previousPhase = lastSeenPhase;
            if (ClientRaceData.phase == RacePhase.RACE) {
                // Only a genuine transition from the five start lights starts
                // the broadcast START animation, never login or world load.
                if (!isTimedSession(activeSession) && previousPhase == RacePhase.START_SEQUENCE &&
                        !isRedFlagDisplay()) {
                    raceStartTimestamp = now;
                    towerTriggered = false;
                } else {
                    raceStartTimestamp = 0L;
                }
                timerAutoFolded = false;
                isAutoFoldingTimer = false;
                finishTimestamp = 0L;
            } else if (ClientRaceData.phase == RacePhase.IDLE) {
                timerAutoFolded = false;
                isAutoFoldingTimer = false;
                finishTimestamp = 0L;
                raceStartTimestamp = 0L;
                towerTriggered = false;
            }
            lastSeenPhase = ClientRaceData.phase;
        }

        String sessionLabel = formatSessionLabel(activeSession, activeCategory);
        boolean isTimed = isTimedSession(activeSession);
        boolean isSprint = sessionLabel.equalsIgnoreCase("SPRINT");
        boolean isRaceOrSprint = isSprint || sessionLabel.equalsIgnoreCase("RACE") || sessionLabel.equalsIgnoreCase("GRAND PRIX");
        boolean hasSessionText = !isSprint && !sessionLabel.isEmpty();

        String safeHashtag = activeHashtag.startsWith("#") ? activeHashtag : "#" + activeHashtag;
        safeHashtag = safeHashtag.replace("_", " ");

        ResourceLocation logo = LOGO_MOTOGP;
        int logoW = 62;
        int logoH = 11;
        if (activeCategory.equalsIgnoreCase("moto2")) { logo = LOGO_MOTO2; logoW = 48; }
        if (activeCategory.equalsIgnoreCase("moto3")) { logo = LOGO_MOTO3; logoW = 48; }

        StringTextComponent sessionComp = new StringTextComponent(sessionLabel);
        sessionComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION).withColor(TextFormatting.GRAY));

        StringTextComponent hashtagComp = new StringTextComponent(safeHashtag);
        hashtagComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_GP).withColor(TextFormatting.WHITE));

        // Déroulement du départ de course
        // Never run the TV start / lap-count reveal while the lights are still red
        // or while the race is interrupted.
        boolean redFlag = ClientRaceData.activeFlag != null &&
                ClientRaceData.activeFlag.toUpperCase(java.util.Locale.ROOT).contains("RED");
        boolean isRaceStarting = isRaceOrSprint && raceStartTimestamp > 0 &&
                ClientRaceData.phase == RacePhase.RACE && !redFlag;
        long raceElapsed = (raceStartTimestamp > 0) ? (now - raceStartTimestamp) : 0L;

        boolean showStartBanner    = isRaceStarting && (raceElapsed < 6000L);
        boolean showCompactBetween = isRaceStarting && (raceElapsed >= 6000L && raceElapsed < 9000L);
        boolean showLapsToGo       = isRaceStarting && (raceElapsed >= 9000L && raceElapsed < 14000L);

        if (isRaceStarting && raceElapsed >= 14000L && !towerTriggered) {
            towerTriggered = true;
            TimingTowerHud.showTower(0);
            return;
        }

        boolean isPreSession = isTimed && (ClientRaceData.phase == RacePhase.WAITING_SIGHTING
                || ClientRaceData.phase == RacePhase.START_SEQUENCE
                || ClientRaceData.phase == RacePhase.WAITING_GRID
                || (ClientRaceData.phase != RacePhase.RACE && ClientRaceData.phase != RacePhase.FINISH && ClientRaceData.timeRemainingSec > 0));

        boolean isSessionRunning = isTimed && (ClientRaceData.phase == RacePhase.RACE || ClientRaceData.phase == RacePhase.FINISH);
        boolean isFinished = isTimed && ((ClientRaceData.phase == RacePhase.FINISH) || (isSessionRunning && ClientRaceData.timeRemainingSec <= 0));

        if (isFinished && isSessionRunning) {
            if (finishTimestamp == 0L) finishTimestamp = now;
            if (!timerAutoFolded && !isAutoFoldingTimer && (now - finishTimestamp >= 180_000L)) {
                isAutoFoldingTimer = true;
                autoFoldStartTime = now;
            }
        } else {
            finishTimestamp = 0L;
        }

        int sec = Math.max(0, ClientRaceData.timeRemainingSec);
        int totalDuration = ClientRaceData.sessionDurationSec > 0 ? ClientRaceData.sessionDurationSec : Math.max(sec, 1);
        int elapsedSeconds = totalDuration - sec;
        boolean isGreenFlash = isSessionRunning && !isFinished && (elapsedSeconds < 5);

        String timerText = "";
        String startsDigits = "";
        if (isPreSession) {
            startsDigits = String.format("%02d:%02d", sec / 60, sec % 60);
        } else if (isSessionRunning) {
            if (sec >= 3600) {
                timerText = String.format("%d:%02d:%02d", sec / 3600, (sec % 3600) / 60, sec % 60);
            } else {
                timerText = String.format("%02d:%02d", sec / 60, sec % 60);
            }
        }

        int paddingX = 8;
        int textW = hasSessionText ? font.width(sessionComp) : 0;
        int hashW = (int)(font.width(hashtagComp) * 0.88f);

        int minBoxWidth = 96;
        int maxInnerW = Math.max(isSprint ? 54 : logoW, Math.max(textW, hashW));
        int totalWidth = Math.max(minBoxWidth, paddingX * 2 + maxInnerW + 4);

        currentBadgeWidth = totalWidth;

        int finalX     = 18;
        int offscreenX = -totalWidth - 30;

        int baseY = 16;
        int bevel = 5;

        int boxX       = finalX;
        int footerX    = finalX;
        float timerAlpha   = 1.0f;
        float sessionAlpha = 1.0f;
        float sprintTrans  = 0.0f;
        boolean drawTimerBar   = false;
        boolean drawSessionRow = false;
        boolean drawFooter     = false;

        boolean hasTimer = isTimed && (isSessionRunning || isPreSession) && !timerAutoFolded;

        if (isSprint && (state == BadgeState.VISIBLE || state == BadgeState.ENTERING)) {
            long elapsed = now - stateStartTime;
            if (elapsed > 800L) {
                sprintTrans = HudAnimationController.easeInOutCubic(Math.min(1f, (elapsed - 800f) / 550.0f));
            }
        }

        int fullTargetHeight;
        if (showStartBanner) {
            fullTargetHeight = isSprint ? 44 : 50;
        } else if (showCompactBetween) {
            fullTargetHeight = isSprint ? 22 : 32;
        } else if (showLapsToGo) {
            fullTargetHeight = isSprint ? 60 : 66; // Élargi pour loger la barre de progression
        } else if (isSprint) {
            fullTargetHeight = (int)(22 + (10 * sprintTrans));
        } else if (hasTimer) {
            fullTargetHeight = isSessionRunning ? 66 : 48;
        } else if (hasSessionText) {
            fullTargetHeight = 32;
        } else {
            fullTargetHeight = 20;
        }

        int headerHeight = fullTargetHeight;

        if (isAutoFoldingTimer) {
            long foldElapsed = now - autoFoldStartTime;
            if (foldElapsed < 500L) {
                drawTimerBar = true;
                drawSessionRow = hasSessionText;
                drawFooter = true;
                timerAlpha = Math.max(0f, 1f - (foldElapsed / 250.0f));
                headerHeight = (int)(66 - (34 * HudAnimationController.easeOutCubic(foldElapsed / 500.0f)));
            } else {
                isAutoFoldingTimer = false;
                timerAutoFolded = true;
                headerHeight = 32;
            }
        }

        if (state == BadgeState.FOLDING_TO_NONE) {
            long elapsed = now - stateStartTime;
            drawFooter = true;
            if (hideInitialHeight > 32) {
                if (elapsed < 450L) {
                    drawTimerBar = true;
                    drawSessionRow = true;
                    timerAlpha = Math.max(0f, 1f - (elapsed / 200.0f));
                    headerHeight = (int)(hideInitialHeight - ((hideInitialHeight - 32) * HudAnimationController.easeOutCubic(elapsed / 450.0f)));
                } else if (elapsed < 900L) {
                    drawTimerBar = false;
                    drawSessionRow = true;
                    sessionAlpha = Math.max(0f, 1f - ((elapsed - 450f) / 200.0f));
                    headerHeight = (int)(32 - (12 * HudAnimationController.easeOutCubic((elapsed - 450f) / 450.0f)));
                } else {
                    activeSession = "";
                    activeCategory = pendingCategory;
                    activeHashtag = pendingHashtag;
                    state = BadgeState.VISIBLE;
                    headerHeight = 20;
                }
            } else {
                if (elapsed < 450L) {
                    drawSessionRow = true;
                    sessionAlpha = Math.max(0f, 1f - (elapsed / 200.0f));
                    headerHeight = (int)(32 - (12 * HudAnimationController.easeOutCubic(elapsed / 450.0f)));
                } else {
                    activeSession = "";
                    activeCategory = pendingCategory;
                    activeHashtag = pendingHashtag;
                    state = BadgeState.VISIBLE;
                    headerHeight = 20;
                }
            }
        } else if (state == BadgeState.EXITING_TO_HIDE) {
            long elapsed = now - stateStartTime;
            drawFooter = true;
            if (hideHadTimer) {
                if (elapsed < 500L) {
                    drawTimerBar = true;
                    drawSessionRow = true;
                    timerAlpha = Math.max(0f, 1f - (elapsed / 250.0f));
                    headerHeight = (int)(hideInitialHeight - ((hideInitialHeight - 32) * HudAnimationController.easeOutCubic(elapsed / 500.0f)));
                } else if (elapsed < 950L) {
                    drawTimerBar = false;
                    drawSessionRow = true;
                    sessionAlpha = Math.max(0f, 1f - ((elapsed - 500f) / 250.0f));
                    headerHeight = (int)(32 - (12 * HudAnimationController.easeOutCubic((elapsed - 500f) / 450.0f)));
                } else if (elapsed < 1400L) {
                    drawTimerBar = false;
                    drawSessionRow = false;
                    headerHeight = 20;
                    float p = HudAnimationController.easeInCubic((elapsed - 950f) / 450.0f);
                    footerX = (int)(finalX - ((finalX - offscreenX) * p));
                } else if (elapsed < 1850L) {
                    drawTimerBar = false;
                    drawSessionRow = false;
                    drawFooter = false;
                    headerHeight = 20;
                    float p = HudAnimationController.easeInCubic((elapsed - 1400f) / 450.0f);
                    boxX = (int)(finalX - ((finalX - offscreenX) * p));
                } else {
                    state = BadgeState.HIDDEN;
                    return;
                }
            } else {
                if (elapsed < 450L) {
                    drawSessionRow = true;
                    sessionAlpha = Math.max(0f, 1f - (elapsed / 200.0f));
                    headerHeight = (int)(32 - (12 * HudAnimationController.easeOutCubic(elapsed / 450.0f)));
                } else if (elapsed < 900L) {
                    drawSessionRow = false;
                    headerHeight = 20;
                    float p = HudAnimationController.easeInCubic((elapsed - 450f) / 450.0f);
                    footerX = (int)(finalX - ((finalX - offscreenX) * p));
                } else if (elapsed < 1350L) {
                    drawSessionRow = false;
                    drawFooter = false;
                    headerHeight = 20;
                    float p = HudAnimationController.easeInCubic((elapsed - 900f) / 450.0f);
                    boxX = (int)(finalX - ((finalX - offscreenX) * p));
                } else {
                    state = BadgeState.HIDDEN;
                    return;
                }
            }
        } else if (state == BadgeState.ENTERING) {
            long elapsed = now - stateStartTime;
            if (elapsed < 150L) {
                return;
            } else if (elapsed < 600L) {
                float p = HudAnimationController.easeOutCubic((elapsed - 150f) / 450.0f);
                boxX = (int)(offscreenX + (finalX - offscreenX) * p);
                headerHeight = 20;
            } else if (elapsed < 950L) {
                boxX = finalX;
                drawFooter = true;
                float p = HudAnimationController.easeOutCubic((elapsed - 500f) / 450.0f);
                footerX = (int)(offscreenX + (finalX - offscreenX) * p);
                headerHeight = 20;
            } else if (elapsed < 1350L) {
                boxX = finalX;
                footerX = finalX;
                drawFooter = true;
                if (isSprint) {
                    headerHeight = (int)(22 + (10 * sprintTrans));
                } else if (hasSessionText) {
                    drawSessionRow = true;
                    float p = HudAnimationController.easeOutCubic((elapsed - 850f) / 500.0f);
                    headerHeight = (int)(20 + (12 * p));
                    sessionAlpha = Math.min(1f, (elapsed - 950f) / 350.0f);
                } else {
                    headerHeight = 20;
                }
            } else if (elapsed < 1850L) {
                boxX = finalX;
                footerX = finalX;
                drawFooter = true;
                drawSessionRow = hasSessionText;
                sessionAlpha = 1.0f;
                if (isSprint) {
                    headerHeight = (int)(22 + (10 * sprintTrans));
                } else if (hasTimer) {
                    drawTimerBar = true;
                    float p = HudAnimationController.easeOutCubic((elapsed - 1250f) / 600.0f);
                    int targetH = isSessionRunning ? 66 : 48;
                    headerHeight = (int)(32 + ((targetH - 32) * p));
                    timerAlpha = Math.min(1f, (elapsed - 1450f) / 400.0f);
                } else {
                    headerHeight = hasSessionText ? 32 : 20;
                }
            } else {
                state = BadgeState.VISIBLE;
                boxX = finalX;
                footerX = finalX;
                headerHeight = fullTargetHeight;
                drawFooter = true;
                drawSessionRow = hasSessionText;
                drawTimerBar = hasTimer;
                sessionAlpha = 1.0f;
                timerAlpha = 1.0f;
            }
        } else if (!isAutoFoldingTimer) {
            boxX = finalX;
            footerX = finalX;
            headerHeight = fullTargetHeight;
            drawFooter = true;
            drawSessionRow = hasSessionText;
            drawTimerBar = hasTimer;
            sessionAlpha = 1.0f;
            timerAlpha = 1.0f;
        }

        ms.pushPose();

        AbstractGui.fill(ms, boxX, baseY, boxX + totalWidth, baseY + headerHeight, HudRenderUtils.COLOR_BG_DARK);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        if (isSprint) {
            if (sprintTrans < 1.0f && !showStartBanner && !showLapsToGo) {
                RenderSystem.color4f(1f, 1f, 1f, 1f - sprintTrans);
                mc.getTextureManager().bind(logo);
                AbstractGui.blit(ms, boxX + paddingX, baseY + 5, 0, 0, logoW, logoH, logoW, logoH);
            }
            if (sprintTrans > 0.0f || showStartBanner || showLapsToGo || showCompactBetween) {
                RenderSystem.color4f(1f, 1f, 1f, 1f);
                mc.getTextureManager().bind(LOGO_SPRINT);
                AbstractGui.blit(ms, boxX + paddingX, baseY + 5, 0, 0, 54, 20, 54, 20);
            }
            RenderSystem.color4f(1f, 1f, 1f, 1f);
        } else {
            mc.getTextureManager().bind(logo);
            AbstractGui.blit(ms, boxX + paddingX, baseY + 5, 0, 0, logoW, logoH, logoW, logoH);

            if (drawSessionRow && hasSessionText) {
                int alphaInt = (int)(sessionAlpha * 255f) & 0xFF;
                int color = (alphaInt << 24) | 0x00B0B0B0;
                font.draw(ms, sessionComp, boxX + paddingX, baseY + 19, color);
            }
        }

        if (showStartBanner) {
            int textY = isSprint ? (baseY + 26) : (baseY + 31);
            ms.pushPose();
            ms.translate(boxX + paddingX, textY, 0);
            ms.scale(1.45f, 1.45f, 1f);
            StringTextComponent startComp = new StringTextComponent("START");
            startComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_GP));
            font.draw(ms, startComp, 0, 0, 0xFFFFFFFF);
            ms.popPose();
        }
        // ── "X LAPS TO GO" AVEC BARRE DE PROGRESSION INTERCALÉE (IMAGE 1) ─────
        else if (showLapsToGo) {
            int barY = isSprint ? (baseY + 28) : (baseY + 31);
            int barH = 2;
            int barMargin = paddingX + 2;
            int barX = boxX + barMargin;
            int maxBarW = totalWidth - (barMargin * 2);

            // Rendu de la barre de progression (fond gris + remplissage orange)
            AbstractGui.fill(ms, barX, barY, barX + maxBarW, barY + barH, 0xFFC8C8C8);

            int totalLaps = Math.max(1, ClientRaceData.totalLaps);
            int remLaps = Math.max(0, ClientRaceData.lapsRemaining);
            int completedLaps = Math.max(0, totalLaps - remLaps);
            float progress = Math.max(0f, Math.min(1f, (float) completedLaps / (float) totalLaps));
            int fillW = (int)(maxBarW * progress);
            if (fillW > 0) {
                AbstractGui.fill(ms, barX, barY, barX + fillW, barY + barH, 0xFFFF3C00);
            }

            int contentY = isSprint ? (baseY + 34) : (baseY + 37);

            String lapNum = (ClientRaceData.lapsRemaining <= 1) ? "1" : String.valueOf(ClientRaceData.lapsRemaining);
            StringTextComponent numComp = new StringTextComponent(lapNum);
            numComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));
            float numScale = 2.00f;
            int numW = (int)(font.width(numComp) * numScale);

            String lapLabel1 = (ClientRaceData.lapsRemaining <= 1) ? "FINAL" : "LAPS";
            String lapLabel2 = (ClientRaceData.lapsRemaining <= 1) ? "LAP" : "TO GO";
            StringTextComponent line1 = new StringTextComponent(lapLabel1);
            line1.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));
            StringTextComponent line2 = new StringTextComponent(lapLabel2);
            line2.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));

            float textScale = 0.80f;
            int toGoTextW = (int)(Math.max(font.width(line1), font.width(line2)) * textScale);

            int totalGroupW = numW + 6 + toGoTextW;
            int startX = boxX + (totalWidth - totalGroupW) / 2;

            ms.pushPose();
            ms.translate(startX, contentY, 0);
            ms.scale(numScale, numScale, 1f);
            font.draw(ms, numComp, 0, 0, 0xFFFFFFFF);
            ms.popPose();

            ms.pushPose();
            ms.translate(startX + numW + 6, contentY + 1, 0);
            ms.scale(textScale, textScale, 1f);
            font.draw(ms, line1, 0, 0, 0xFFFFFFFF);
            font.draw(ms, line2, 0, 9, 0xFFB0B0B0);
            ms.popPose();
        }
        else if (isTimed && drawTimerBar && headerHeight >= 40) {
            if (isPreSession) {
                int contentY = baseY + 34;
                ms.pushPose();
                ms.translate(boxX + paddingX, contentY + 3, 0);
                ms.scale(0.65f, 0.65f, 1f);
                StringTextComponent labelComp = new StringTextComponent("STARTS IN");
                labelComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));
                int labelAlpha = (int)(timerAlpha * 255f) & 0xFF;
                font.draw(ms, labelComp, 0, 0, (labelAlpha << 24) | 0x00AAAAAA);
                ms.popPose();

                StringTextComponent digitsComp = new StringTextComponent(startsDigits);
                digitsComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));
                int digitsW = (int)(font.width(digitsComp) * 1.15f);
                int digitsX = boxX + totalWidth - paddingX - digitsW;

                ms.pushPose();
                ms.translate(digitsX, contentY, 0);
                ms.scale(1.15f, 1.15f, 1f);
                font.draw(ms, digitsComp, 0, 0, (labelAlpha << 24) | 0x00FFFFFF);
                ms.popPose();
            } else if (isSessionRunning) {
                int barY = baseY + 33;
                int barH = 2;
                int barMargin = paddingX + 2;
                int barX = boxX + barMargin;
                int maxBarW = totalWidth - (barMargin * 2);

                int alphaInt = (int)(timerAlpha * 255f) & 0xFF;

                if (isFinished) {
                    int sqSize = 3;
                    int count = maxBarW / sqSize;
                    for (int i = 0; i < count; i++) {
                        int sqX = barX + (i * sqSize);
                        int sqNextX = Math.min(barX + maxBarW, sqX + sqSize);
                        boolean isEven = (i % 2 == 0);
                        AbstractGui.fill(ms, sqX, barY, sqNextX, barY + 1, (alphaInt << 24) | (isEven ? 0x00FFFFFF : 0x00151515));
                        AbstractGui.fill(ms, sqX, barY + 1, sqNextX, barY + barH, (alphaInt << 24) | (isEven ? 0x00151515 : 0x00FFFFFF));
                    }
                } else {
                    int barTrackColor = (alphaInt << 24) | 0x00C8C8C8;
                    AbstractGui.fill(ms, barX, barY, barX + maxBarW, barY + barH, barTrackColor);

                    int barFillColor = (alphaInt << 24) | (isGreenFlash ? 0x0000FF00 : 0x00FF3C00);

                    float progress = Math.max(0f, Math.min(1f, 1.0f - ((float) sec / (float) totalDuration)));
                    int fillWidth = (int)(maxBarW * progress);
                    if (fillWidth > 0) {
                        AbstractGui.fill(ms, barX, barY, barX + fillWidth, barY + barH, barFillColor);
                    }
                }

                int timerRGB = isGreenFlash ? 0x0000FF00 : 0x00FFFFFF;
                int timerColor = (alphaInt << 24) | timerRGB;

                StringTextComponent timerComp = new StringTextComponent(timerText);
                timerComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));
                int timerRawW = font.width(timerComp);

                float maxAvailableW = (float)(totalWidth - paddingX * 2 - 4);
                float scaleW = (maxAvailableW * 0.88f) / (float)Math.max(1, timerRawW);
                float scaleH = ((headerHeight - 37) * 0.88f) / 9.0f;
                float targetScale = Math.min(2.40f, Math.min(scaleW, scaleH));
                if (targetScale < 1.70f) targetScale = 1.70f;

                int scaledTimerW = (int)(timerRawW * targetScale);
                int scaledTimerH = (int)(9.0f * targetScale);

                int timerX = boxX + (totalWidth - scaledTimerW) / 2;
                int timerY = (baseY + 36) + ((headerHeight - 38) - scaledTimerH) / 2 + 1;

                ms.pushPose();
                ms.translate(timerX, timerY, 0);
                ms.scale(targetScale, targetScale, 1f);
                font.draw(ms, timerComp, 0, 0, timerColor);
                ms.popPose();
            }
        }

        // Ligne rouge délimitatrice
        if (!isSessionRunning || state == BadgeState.EXITING_TO_HIDE || isFinished || timerAutoFolded || state == BadgeState.FOLDING_TO_NONE || showStartBanner || showLapsToGo || showCompactBetween) {
            int lineY = baseY + headerHeight - 1;
            AbstractGui.fill(ms, boxX, lineY, boxX + totalWidth, lineY + 1, HudRenderUtils.COLOR_RED_MOTOGP);
        }

        // Pied de page
        if (drawFooter) {
            int footerY = baseY + headerHeight;
            int footerH = 13;
            HudRenderUtils.drawBeveledRect(ms, footerX, footerY, totalWidth, footerH, bevel, HudRenderUtils.COLOR_BG_BEVEL);

            ms.pushPose();
            ms.translate(footerX + paddingX, footerY + 3, 0);
            ms.scale(0.88f, 0.88f, 1f);
            font.draw(ms, hashtagComp, 0, 0, 0xFFFFFFFF);
            ms.popPose();
        }

        ms.popPose();
    }
}