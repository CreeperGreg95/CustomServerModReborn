package com.creepergreg.mmcustomservermod.motogp.hud.tower;

import com.creepergreg.mmcustomservermod.motogp.hud.IHudComponent;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudAnimationController;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudRenderUtils;
import com.creepergreg.mmcustomservermod.motogp.hud.session.SessionBadgeHud;
import com.creepergreg.mmcustomservermod.motogp.logic.RacePhase;
import com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.Style;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class TimingTowerHud implements IHudComponent {

    private static final ResourceLocation LOGO_MOTOGP = new ResourceLocation("minecraftmodde", "textures/gui/logo_motogp.png");
    private static final ResourceLocation LOGO_MOTO2  = new ResourceLocation("minecraftmodde", "textures/gui/logo_moto2.png");
    private static final ResourceLocation LOGO_MOTO3  = new ResourceLocation("minecraftmodde", "textures/gui/logo_moto3.png");
    private static final ResourceLocation LOGO_SPRINT = new ResourceLocation("minecraftmodde", "textures/gui/logo_mgp_sprint.png");

    private static final int C_SOLID_BG    = 0xFF0A0A12;
    private static final int C_ROW_EVEN    = 0xFF10101E;
    private static final int C_ROW_ODD     = 0xFF0A0A14;
    private static final int C_FOOTER_BG   = 0xFF121216;
    private static final int C_RED         = 0xFFE2001A;
    private static final int C_WHITE       = 0xFFFFFFFF;

    private static final int C_POS1_BG     = 0xFFFFFFFF;
    private static final int C_POS1_TEXT   = 0xFF0A0A12;
    private static final int C_POS23_BG    = 0xFF888890;
    private static final int C_POS23_TEXT  = 0xFF000000;
    private static final int C_POS_BG      = 0xCC1A1A28;
    private static final int C_POS_TEXT    = 0xFFCCCCCC;

    private static final int C_BADGE_RED_BG    = 0xFFE2001A;
    private static final int C_BADGE_ORANGE_BG = 0xFFFF6600;
    // Fond 100% opaque pour éliminer toute superposition ou texte baveux
    private static final int C_BADGE_OPAQUE_BG = 0xFF141422;

    private static final int TOWER_X           = 18;
    private static final int TOWER_Y           = 16;
    private static final int PAD_LEFT          = 8;
    private static final int HEADER_TOP_H      = 32;
    private static final int TIMER_SECTION_H   = 32;
    private static final int ROW_H             = 13;
    private static final int FOOTER_H          = 13;
    private static final int POS_W             = 15;
    private static final int BADGE_W           = 52;
    private static final int WIDE_NUMBER_W     = 28;

    private static boolean towerVisible       = false;
    private static boolean isExpanding        = false;
    private static long    expandStartTime    = 0L;
    private static long    finishTimestamp    = 0L;
    private static long    towerShowTimestamp = 0L;
    private static long    manualWideTimestamp = 0L;
    // Fallback broadcast activation. A packet may arrive while the badge is not
    // rendering (world load/reconnect/graphics disabled); in that case the old
    // badge-driven showTower() event never happens.
    private static RacePhase lastObservedPhase = null;
    private static long automaticTowerAtMs = Long.MAX_VALUE;
    private static boolean manuallyHidden = false;

    public static void showTower(long durationMs) {
        manuallyHidden = false;
        towerVisible = true;
        isExpanding = true;
        expandStartTime = System.currentTimeMillis();
        towerShowTimestamp = System.currentTimeMillis();
        finishTimestamp = 0L;
    }

    public static void hideTower() {
        manuallyHidden = true;
        towerVisible = false;
        isExpanding = false;
        finishTimestamp = 0L;
    }

    public static void triggerWideView() {
        manualWideTimestamp = System.currentTimeMillis();
    }

    public static boolean isTowerActive() {
        long now = System.currentTimeMillis();
        RacePhase phase = ClientRaceData.phase;
        if (phase == null) phase = RacePhase.IDLE;

        // Observe all phase changes, including those while the broadcast HUD
        // was hidden. This does NOT depend on SessionBadgeHud rendering.
        if (phase != lastObservedPhase) {
            RacePhase previousPhase = lastObservedPhase;
            lastObservedPhase = phase;
            if (phase == RacePhase.RACE) {
                // Keep the 14s TV sequence only for a start actually observed
                // from START_SEQUENCE. When joining an ongoing RACE, show it now.
                automaticTowerAtMs = previousPhase == RacePhase.START_SEQUENCE
                        ? now + 14_000L : now;
                towerVisible = false;
                manuallyHidden = false;
                finishTimestamp = 0L;
            } else if (phase == RacePhase.FINISH) {
                // A client joining during FINISH must still see the tower.
                if (previousPhase != RacePhase.RACE) automaticTowerAtMs = now;
                manuallyHidden = false;
            } else {
                // On any pre-start, restart, or IDLE phase, hide rider list
                // and lap counter even if it was visible in the previous race.
                automaticTowerAtMs = Long.MAX_VALUE;
                towerVisible = false;
                manuallyHidden = false;
                finishTimestamp = 0L;
            }
        }

        if (!ClientRaceData.hudVisible) return false;
        String sess = ClientRaceData.session;
        if (sess == null || sess.isEmpty() || sess.equalsIgnoreCase("none")) return false;
        if (phase != RacePhase.RACE && phase != RacePhase.FINISH) return false;

        boolean isTimed = SessionBadgeHud.isTimedSession(sess);
        int sec = Math.max(0, ClientRaceData.timeRemainingSec);
        boolean isFinished = (phase == RacePhase.FINISH) || (isTimed && sec <= 0);
        if (isFinished) {
            if (finishTimestamp == 0L) finishTimestamp = now;
            if (now - finishTimestamp >= 120_000L) return false;
        } else {
            finishTimestamp = 0L;
        }

        if (manuallyHidden) return false;
        boolean autoReady = !isTimed && now >= automaticTowerAtMs;
        // For qualifications/practice keep the old timed-session behavior.
        return towerVisible || isTimed || autoReady;
    }

    private static boolean isRedFlagDisplay() {
        return ClientRaceData.activeFlag != null &&
                ClientRaceData.activeFlag.toUpperCase(java.util.Locale.ROOT).contains("RED");
    }

    public static boolean isFullyHidden() {
        return !isTowerActive();
    }

    @Override
    public boolean isVisible() {
        return isTowerActive();
    }

    @Override
    public void render(MatrixStack ms, Minecraft mc, FontRenderer font, float partialTicks) {
        if (!isVisible()) return;

        long now = System.currentTimeMillis();
        List<String> pilots = new ArrayList<>();
        if (ClientRaceData.registeredPilotNames != null) {
            for (String p : ClientRaceData.registeredPilotNames) {
                if (!p.equalsIgnoreCase("NO PILOTS REGISTERED") && !p.trim().isEmpty()) {
                    String clean = p.replaceAll("^[0-9]+\\s+", "").split("\\|")[0].trim();
                    boolean exists = pilots.stream().anyMatch(existing -> {
                        String exClean = existing.replaceAll("^[0-9]+\\s+", "").split("\\|")[0].trim();
                        return exClean.equalsIgnoreCase(clean);
                    });
                    if (!exists) {
                        pilots.add(p);
                    }
                }
            }
        }
        if (pilots.isEmpty() && mc.player != null) {
            pilots.add(mc.player.getName().getString());
        }

        long cycleTime = 300_000L;
        long wideDuration = 15_000L;
        long elapsedSinceStart = now - towerShowTimestamp;
        boolean isAutoWide = (elapsedSinceStart % cycleTime) < wideDuration && (elapsedSinceStart >= 30_000L);
        boolean isManualWide = (now - manualWideTimestamp) < wideDuration;
        boolean isWide = isAutoWide || isManualWide;

        int compactWidth = SessionBadgeHud.getBadgeWidth();
        int expandedWidth = 168;
        int towerWidth = isWide ? expandedWidth : compactWidth;

        int rows = Math.min(pilots.size(), 16);
        int rowsHeight = rows * ROW_H;

        boolean isTimed = SessionBadgeHud.isTimedSession(ClientRaceData.session);
        int sec = Math.max(0, ClientRaceData.timeRemainingSec);
        boolean isFinished = (ClientRaceData.phase == RacePhase.FINISH) || (isTimed && sec <= 0);

        long finishElapsed = (finishTimestamp > 0) ? (now - finishTimestamp) : 0L;
        boolean foldTimer = isFinished && finishElapsed >= 60_000L;

        // During pre-race / restart preparation, show rider roster but NEVER show a lap count.
        // Under RED FLAG, keep the interrupted lap count visible in red.
        boolean showRaceLapCounter = isTimed || isRedFlagDisplay() ||
                ClientRaceData.phase == RacePhase.RACE || ClientRaceData.phase == RacePhase.FINISH;
        int activeTimerSectionH = (foldTimer || !showRaceLapCounter) ? 0 : TIMER_SECTION_H;
        int upperSectionH = HEADER_TOP_H + activeTimerSectionH;
        int fullContentH = upperSectionH + rowsHeight + FOOTER_H;
        int currentH = fullContentH;

        if (isExpanding) {
            long expandElapsed = now - expandStartTime;
            float p = HudAnimationController.easeOutCubic(Math.min(1f, expandElapsed / 400.0f));
            currentH = (int)((upperSectionH + FOOTER_H) + ((fullContentH - (upperSectionH + FOOTER_H)) * p));
            if (expandElapsed >= 400L) isExpanding = false;
        }

        int baseX = TOWER_X;
        int baseY = TOWER_Y;

        ms.pushPose();
        ms.translate(0, 0, 400);

        int bodyHeight = Math.max(0, currentH - FOOTER_H);
        AbstractGui.fill(ms, baseX, baseY, baseX + towerWidth, baseY + bodyHeight, C_SOLID_BG);

        String cat = ClientRaceData.category != null ? ClientRaceData.category : "MotoGP";
        String rawSession = ClientRaceData.session != null ? ClientRaceData.session.toUpperCase().replace("_", " ") : "RACE";
        boolean isSprint = rawSession.equals("SPRINT") || rawSession.equals("SPR");

        ResourceLocation logo = LOGO_MOTOGP;
        int logoW = 62;
        int logoH = 11;
        if (cat.equalsIgnoreCase("moto2")) { logo = LOGO_MOTO2; logoW = 48; }
        if (cat.equalsIgnoreCase("moto3")) { logo = LOGO_MOTO3; logoW = 48; }

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        if (isSprint) {
            mc.getTextureManager().bind(LOGO_SPRINT);
            AbstractGui.blit(ms, baseX + PAD_LEFT, baseY + 5, 0, 0, 54, 20, 54, 20);
        } else {
            mc.getTextureManager().bind(logo);
            AbstractGui.blit(ms, baseX + PAD_LEFT, baseY + 5, 0, 0, logoW, logoH, logoW, logoH);

            String sessionTitle = rawSession.equals("RAC") || rawSession.equals("RACE") ? (cat.equalsIgnoreCase("motogp") ? "GRAND PRIX" : "RACE") : rawSession;
            StringTextComponent sessionComp = new StringTextComponent(sessionTitle);
            sessionComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));
            font.draw(ms, sessionComp, baseX + PAD_LEFT, baseY + 20, 0xFFB0B0B0);
        }

        boolean isRedFlag = ClientRaceData.activeFlag != null && ClientRaceData.activeFlag.toUpperCase().contains("RED");
        boolean isYellowFlag = ClientRaceData.activeFlag != null && ClientRaceData.activeFlag.toUpperCase().contains("YELLOW");

        int barY = baseY + 33;
        int barH = 2;
        int barMargin = PAD_LEFT + 2;
        int barX = baseX + barMargin;
        int maxBarW = towerWidth - (barMargin * 2);

        int totalDuration = ClientRaceData.sessionDurationSec > 0 ? ClientRaceData.sessionDurationSec : Math.max(sec, 1);
        int elapsedSec = totalDuration - sec;
        boolean isGreenFlash = isTimed && !isFinished && (elapsedSec < 5);

        int barFillColor;
        if (isRedFlag) {
            barFillColor = 0xFFFF1111;
        } else if (isYellowFlag) {
            barFillColor = 0xFFFFDF00;
        } else if (isGreenFlash) {
            barFillColor = 0xFF00FF00;
        } else {
            barFillColor = 0xFFFF3C00;
        }

        if (isFinished) {
            int sqSize = 3;
            int count = maxBarW / sqSize;
            for (int i = 0; i < count; i++) {
                int sqX = barX + (i * sqSize);
                int sqNextX = Math.min(barX + maxBarW, sqX + sqSize);
                boolean isEven = (i % 2 == 0);
                AbstractGui.fill(ms, sqX, barY, sqNextX, barY + 1, isEven ? 0xFFFFFFFF : 0xFF151515);
                AbstractGui.fill(ms, sqX, barY + 1, sqNextX, barY + barH, isEven ? 0xFF151515 : 0xFFFFFFFF);
            }
        } else if (isTimed) {
            AbstractGui.fill(ms, barX, barY, barX + maxBarW, barY + barH, 0xFFC8C8C8);
            float progress = Math.max(0f, Math.min(1f, 1.0f - ((float) sec / (float) totalDuration)));
            int fillW = (int)(maxBarW * progress);
            if (fillW > 0) AbstractGui.fill(ms, barX, barY, barX + fillW, barY + barH, barFillColor);
        } else {
            AbstractGui.fill(ms, barX, barY, barX + maxBarW, barY + barH, 0xFFC8C8C8);
            int totalLaps = Math.max(1, ClientRaceData.totalLaps);
            int remLaps = Math.max(0, ClientRaceData.lapsRemaining);
            int completedLaps = Math.max(0, totalLaps - remLaps);
            float progress = Math.max(0f, Math.min(1f, (float) completedLaps / (float) totalLaps));
            int fillW = (int)(maxBarW * progress);
            if (fillW > 0) AbstractGui.fill(ms, barX, barY, barX + fillW, barY + barH, barFillColor);
        }

        // Section centrale
        if (!foldTimer && showRaceLapCounter) {
            if (isTimed) {
                String timerText = (sec >= 3600) ? String.format("%d:%02d:%02d", sec / 3600, (sec % 3600) / 60, sec % 60) : String.format("%02d:%02d", sec / 60, sec % 60);
                StringTextComponent timerComp = new StringTextComponent(timerText);
                timerComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));
                int timerRawW = font.width(timerComp);

                float targetScale = Math.min(2.40f, (float)(towerWidth - PAD_LEFT * 2 - 4) * 0.88f / (float)Math.max(1, timerRawW));
                if (targetScale < 1.70f) targetScale = 1.70f;

                int scaledTimerW = (int)(timerRawW * targetScale);
                int timerX = baseX + (towerWidth - scaledTimerW) / 2;
                int timerY = (baseY + 36) + (26 - (int)(9f * targetScale)) / 2 + 1;

                int timerRGB;
                if (isRedFlag) {
                    timerRGB = 0xFF1111;
                } else if (isGreenFlash) {
                    timerRGB = 0x00FF00;
                } else {
                    timerRGB = 0xFFFFFF;
                }

                ms.pushPose();
                ms.translate(timerX, timerY, 0);
                ms.scale(targetScale, targetScale, 1f);
                font.draw(ms, timerComp, 0, 0, timerRGB);
                ms.popPose();
            } else {
                int totalLaps = Math.max(1, ClientRaceData.totalLaps);
                int remLaps = Math.max(0, ClientRaceData.lapsRemaining);
                int completedLaps = Math.max(0, Math.min(totalLaps, totalLaps - remLaps));
                // RED FLAG : montrer les TOURS VALIDES du segment, pas le tour
                // suivant. Exemple : 2 tours termines sur un restart de 4 =>
                // LAP 2 OF 4 (et non LAP 3 OF 4 ni LAP 17 OF 20).
                // Sans drapeau rouge, garder l'indication du tour en cours.
                int currentLap = isRedFlag ? completedLaps
                        : Math.min(totalLaps, completedLaps + 1);

                if (isFinished) {
                    String fText = "FINISH";
                    StringTextComponent fComp = new StringTextComponent(fText);
                    fComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));
                    int fW = font.width(fComp);
                    float fScale = 1.50f;
                    int fX = baseX + (towerWidth - (int)(fW * fScale)) / 2;
                    int fY = (baseY + 36) + (26 - (int)(9f * fScale)) / 2 + 1;
                    ms.pushPose();
                    ms.translate(fX, fY, 0);
                    ms.scale(fScale, fScale, 1f);
                    font.draw(ms, fComp, 0, 0, C_RED);
                    ms.popPose();
                } else if (remLaps > 5 || isRedFlag) {
                    // RED FLAG : LAP X OF Y du segment, fige sur ses tours
                    // COMPLETS, meme lorsqu'il reste moins de cinq tours.
                    StringTextComponent topComp = new StringTextComponent("LAP");
                    topComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));
                    float topScale = 0.65f;
                    int topX = baseX + PAD_LEFT + 2;

                    ms.pushPose();
                    ms.translate(topX, baseY + 38, 0);
                    ms.scale(topScale, topScale, 1f);
                    font.draw(ms, topComp, 0, 0, isRedFlag ? C_RED : 0xFFB0B0B0);
                    ms.popPose();

                    StringTextComponent botComp = new StringTextComponent(currentLap + " OF " + totalLaps);
                    botComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));
                    int rawW = Math.max(1, font.width(botComp));
                    // 79 OF 79 / 100 OF 100 : jamais de texte coupe ou debordant.
                    float botScale = Math.min(1.65f,
                            (towerWidth - PAD_LEFT * 2 - 4) / (float) rawW);
                    int botW = (int)(rawW * botScale);
                    int botX = baseX + (towerWidth - botW) / 2;
                    if (botX < baseX + PAD_LEFT) botX = baseX + PAD_LEFT;

                    ms.pushPose();
                    ms.translate(botX, baseY + 48, 0);
                    ms.scale(botScale, botScale, 1f);
                    font.draw(ms, botComp, 0, 0, isRedFlag ? C_RED : C_WHITE);
                    ms.popPose();
                } else if (remLaps > 1) {
                    String lapNumStr = String.valueOf(remLaps);
                    StringTextComponent numComp = new StringTextComponent(lapNumStr);
                    numComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));
                    float numScale = 2.10f;
                    int numW = (int)(font.width(numComp) * numScale);

                    StringTextComponent lapsComp = new StringTextComponent("LAPS");
                    lapsComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));
                    StringTextComponent toGoComp = new StringTextComponent("TO GO");
                    toGoComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));

                    float subScale = 0.82f;
                    int subW = (int)(Math.max(font.width(lapsComp), font.width(toGoComp)) * subScale);

                    int totalBlockW = numW + 6 + subW;
                    int startBlockX = baseX + (towerWidth - totalBlockW) / 2;
                    if (startBlockX < baseX + PAD_LEFT) startBlockX = baseX + PAD_LEFT;

                    int contentY = (baseY + 36) + (26 - (int)(9f * numScale)) / 2 + 1;

                    ms.pushPose();
                    ms.translate(startBlockX, contentY, 0);
                    ms.scale(numScale, numScale, 1f);
                    font.draw(ms, numComp, 0, 0, isRedFlag ? C_RED : C_WHITE);
                    ms.popPose();

                    int textX = startBlockX + numW + 6;
                    ms.pushPose();
                    ms.translate(textX, contentY + 1, 0);
                    ms.scale(subScale, subScale, 1f);
                    font.draw(ms, lapsComp, 0, 0, isRedFlag ? C_RED : C_WHITE);
                    font.draw(ms, toGoComp, 0, 9, isRedFlag ? C_RED : 0xFFB0B0B0);
                    ms.popPose();
                } else {
                    String lText = "LAST LAP";
                    StringTextComponent lComp = new StringTextComponent(lText);
                    lComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));
                    int lW = font.width(lComp);
                    float lScale = 1.35f;
                    int lX = baseX + (towerWidth - (int)(lW * lScale)) / 2;
                    if (lX < baseX + PAD_LEFT) lX = baseX + PAD_LEFT;
                    int lY = (baseY + 36) + (26 - (int)(9f * lScale)) / 2 + 1;

                    ms.pushPose();
                    ms.translate(lX, lY, 0);
                    ms.scale(lScale, lScale, 1f);
                    font.draw(ms, lComp, 0, 0, C_RED);
                    ms.popPose();
                }
            }
        }

        int sepRowY = baseY + upperSectionH - 1;
        AbstractGui.fill(ms, baseX, sepRowY, baseX + towerWidth, sepRowY + 1, C_RED);

        // Lignes des pilotes
        int currentY = baseY + upperSectionH;
        for (int i = 0; i < rows; i++) {
            if (currentY + ROW_H <= baseY + bodyHeight) {
                renderPilotRow(ms, font, baseX, currentY, towerWidth, i, pilots.get(i), isTimed, isWide);
            }
            currentY += ROW_H;
        }

        // Footer
        int footerY = baseY + bodyHeight;
        HudRenderUtils.drawBeveledRect(ms, baseX, footerY, towerWidth, FOOTER_H, 6, C_FOOTER_BG);

        String hashtag = ClientRaceData.gpName != null ? ClientRaceData.gpName.replace("_", " ") : "#MotoGP";
        if (!hashtag.startsWith("#")) hashtag = "#" + hashtag;

        StringTextComponent hashComp = new StringTextComponent(hashtag);
        hashComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_GP));

        ms.pushPose();
        ms.translate(baseX + PAD_LEFT, footerY + 3, 0);
        ms.scale(0.88f, 0.88f, 1f);
        font.draw(ms, hashComp, 0, 0, C_WHITE);
        ms.popPose();

        ms.popPose();
    }

    private static void renderPilotRow(MatrixStack ms, FontRenderer font, int bx, int by, int width, int index, String rawName, boolean isTimed, boolean isWide) {
        AbstractGui.fill(ms, bx, by, bx + width, by + ROW_H, index % 2 == 0 ? C_ROW_EVEN : C_ROW_ODD);

        int posBg = (index == 0) ? C_POS1_BG : (index < 3 ? C_POS23_BG : C_POS_BG);
        int posText = (index == 0) ? C_POS1_TEXT : (index < 3 ? C_POS23_TEXT : C_POS_TEXT);

        AbstractGui.fill(ms, bx, by, bx + POS_W, by + ROW_H, posBg);
        AbstractGui.fill(ms, bx, by, bx + 2, by + ROW_H, index == 0 ? 0xFFFFCC00 : C_RED);

        String posStr = String.valueOf(index + 1);
        StringTextComponent posComp = new StringTextComponent(posStr);
        posComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_GP));

        float posScale = 0.68f;
        int posW = (int)(font.width(posComp) * posScale);
        int posX = bx + (POS_W - posW) / 2;
        int posY = by + (ROW_H - (int)(font.lineHeight * posScale)) / 2;
        ms.pushPose();
        ms.translate(posX, posY, 0);
        ms.scale(posScale, posScale, 1f);
        font.draw(ms, posComp, 0, 0, posText);
        ms.popPose();

        int rightBadgeW = isWide ? WIDE_NUMBER_W : BADGE_W;
        int badgeX = bx + width - rightBadgeW - 3;
        int badgeY = by + 1;
        int badgeH = ROW_H - 2;

        String displayName = isWide ? formatFullName(rawName) : formatShortName(rawName);
        StringTextComponent nameComp = new StringTextComponent(displayName);
        nameComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));

        int nameX = bx + POS_W + 4;
        int availableW = (badgeX - 3) - nameX;
        int rawTextW = font.width(nameComp);

        float nameScale = 0.75f;
        if (rawTextW * nameScale > availableW) {
            nameScale = (float) availableW / (float) Math.max(1, rawTextW);
        }

        int nameY = by + (ROW_H - (int)(font.lineHeight * nameScale)) / 2;
        ms.pushPose();
        ms.translate(nameX, nameY, 0);
        ms.scale(nameScale, nameScale, 1f);
        font.draw(ms, nameComp, 0, 0, C_WHITE);
        ms.popPose();

        if (isWide) {
            renderNumberBadge(ms, font, badgeX, badgeY, rightBadgeW, badgeH, rawName, index);
        } else {
            String status = getPilotStatus(rawName);
            renderRightBadge(ms, font, badgeX, badgeY, rightBadgeW, badgeH, status, index == 0, isTimed);
        }
    }

    private static void renderNumberBadge(MatrixStack ms, FontRenderer font, int bx, int by, int w, int h, String rawName, int index) {
        int number = getPilotNumber(rawName, index);
        int teamColor = getTeamColor(number);
        AbstractGui.fill(ms, bx, by, bx + w, by + h, teamColor);

        String numStr = String.valueOf(number);
        StringTextComponent numComp = new StringTextComponent(numStr);
        numComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_GP));

        float scale = 0.70f;
        int nw = (int)(font.width(numComp) * scale);
        int nx = bx + (w - nw) / 2;
        int ny = by + (h - (int)(font.lineHeight * scale)) / 2;

        int textColor = (teamColor == 0xFFFFFFFF || teamColor == 0xFFD6E000) ? 0xFF000000 : 0xFFFFFFFF;

        ms.pushPose();
        ms.translate(nx, ny, 0);
        ms.scale(scale, scale, 1f);
        font.draw(ms, numComp, 0, 0, textColor);
        ms.popPose();
    }

    private static void renderRightBadge(MatrixStack ms, FontRenderer font, int bx, int by, int w, int h, String status, boolean isFirst, boolean isTimed) {
        // Fond 100% opaque pour éliminer tout effet baveux ou rémanence de texte
        int bg = isFirst ? 0xFFFFFFFF : C_BADGE_OPAQUE_BG;
        int text = isFirst ? 0xFF0A0A12 : C_WHITE;
        String label;

        String s = status != null ? status.trim() : "";

        if (s.contains("FINAL_SECTOR") || s.equals("FINAL SECTOR")) {
            label = "FINAL SECTOR";
            bg = C_BADGE_RED_BG;
            text = C_WHITE;
        } else if (s.contains("_BEST") || s.equals("BEST")) {
            bg = C_BADGE_RED_BG;
            text = C_WHITE;
            label = s.replace("_BEST", "").replace("BEST", "").trim();
        } else if (s.contains("_PB") || s.equals("PB")) {
            bg = C_BADGE_ORANGE_BG;
            text = C_WHITE;
            label = s.replace("_PB", "").replace("PB", "").trim();
        } else {
            String cleanVal = s.replace("_ORANGE", "").trim();
            if (isTimed) {
                label = cleanVal.startsWith("+") ? cleanVal.substring(1) : cleanVal;
                if (label.isEmpty()) label = "0:00.000";
            } else {
                if (isFirst) {
                    label = "LEADER";
                } else {
                    label = cleanVal.isEmpty() ? "+0.000" : (cleanVal.startsWith("+") ? cleanVal : "+" + cleanVal);
                }
            }
        }

        boolean isFinalSector = label.equals("FINAL SECTOR");
        float bs = isFinalSector ? 0.42f : 0.52f;

        // Rectangle bien net sans transparence parasite
        AbstractGui.fill(ms, bx, by, bx + w, by + h, bg);

        StringTextComponent badgeComp = new StringTextComponent(label);
        badgeComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));

        int lblW = (int)(font.width(badgeComp) * bs);
        int lx = bx + (w - lblW) / 2;
        int ly = by + (h - (int)(font.lineHeight * bs)) / 2;

        ms.pushPose();
        ms.translate(lx, ly, 0);
        ms.scale(bs, bs, 1f);
        font.draw(ms, badgeComp, 0, 0, text);
        ms.popPose();
    }

    private static String formatFullName(String raw) {
        if (raw == null || raw.isEmpty()) return "???";
        String clean = raw.replaceAll("^[0-9]+\\s+", "").replace("_", " ").trim();
        if (clean.contains("|")) clean = clean.split("\\|")[0].trim();
        String[] parts = clean.split("\\s+");
        if (parts.length >= 2) {
            String initial = parts[0].substring(0, 1).toUpperCase();
            StringBuilder last = new StringBuilder();
            for (int i = 1; i < parts.length; i++) {
                if (i > 1) last.append(" ");
                last.append(parts[i].toUpperCase());
            }
            return initial + " " + last;
        }
        return clean.toUpperCase();
    }

    private static String formatShortName(String raw) {
        if (raw == null || raw.isEmpty()) return "???";
        String clean = raw.replaceAll("^[0-9]+\\s+", "").replace("_", " ").trim();
        if (clean.contains("|")) clean = clean.split("\\|")[0].trim();
        String[] parts = clean.split("\\s+");
        if (parts.length >= 2) {
            String initial = parts[0].substring(0, 1).toUpperCase();
            String last = parts[parts.length - 1].toUpperCase();
            String shortLast = last.length() > 4 ? last.substring(0, 4) : last;
            return initial + " " + shortLast;
        }
        return clean.length() > 6 ? clean.substring(0, 6).toUpperCase() : clean.toUpperCase();
    }

    private static int getPilotNumber(String rawName, int index) {
        if (rawName == null || rawName.isEmpty()) return index + 1;
        String clean = rawName.replaceAll("^[0-9]+\\s+", "").trim();
        if (clean.contains("|")) clean = clean.split("\\|")[0].trim();

        if (ClientRaceData.pilotNumbers != null) {
            Integer num = ClientRaceData.pilotNumbers.get(clean.toUpperCase());
            if (num != null) return num;

            for (Map.Entry<String, Integer> entry : ClientRaceData.pilotNumbers.entrySet()) {
                if (clean.toUpperCase().contains(entry.getKey()) || entry.getKey().contains(clean.toUpperCase())) {
                    return entry.getValue();
                }
            }
        }
        return index + 1;
    }

    private static int getTeamColor(int number) {
        switch (number) {
            case 93: case 63: case 51: return 0xFFD00010;
            case 37: case 33: case 44: return 0xFFE85B00;
            case 89: case 72: case 23: return 0xFF7A288E;
            case 20: case 42: return 0xFF0055B8;
            case 49: case 21: return 0xFFD6E000;
            case 73: case 54: return 0xFF7E9DB9;
            case 5:  case 30: return 0xFFFFFFFF;
            case 12: case 41: case 25: return 0xFF0099DD;
            default: {
                int[] palette = { 0xFFE85B00, 0xFFD00010, 0xFF7A288E, 0xFF0055B8, 0xFFD6E000, 0xFF7E9DB9, 0xFF0099DD };
                return palette[Math.abs(number) % palette.length];
            }
        }
    }

    private static String getPilotStatus(String pilotName) {
        if (ClientRaceData.pilotStatuses == null) return "";
        String clean = pilotName.replaceAll("^[0-9]+\\s+", "").trim();
        if (clean.contains("|")) clean = clean.split("\\|")[0].trim();
        String s = ClientRaceData.pilotStatuses.get(clean);
        if (s == null) s = ClientRaceData.pilotStatuses.get(pilotName);
        return s != null ? s : "";
    }
}