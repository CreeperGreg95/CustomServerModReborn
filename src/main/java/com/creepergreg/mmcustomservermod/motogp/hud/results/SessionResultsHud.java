package com.creepergreg.mmcustomservermod.motogp.hud.results;

import com.creepergreg.mmcustomservermod.motogp.client.MotoGPAudioManager;
import com.creepergreg.mmcustomservermod.motogp.hud.IHudComponent;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudAnimationController;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudRenderUtils;
import com.creepergreg.mmcustomservermod.motogp.logic.RacePhase;
import com.creepergreg.mmcustomservermod.motogp.logic.RaceDirectionManager;
import com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.screen.inventory.InventoryScreen;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.Style;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SessionResultsHud implements IHudComponent {

    private static final ResourceLocation LOGO_MOTOGP = new ResourceLocation("minecraftmodde", "textures/gui/logo_motogp.png");
    private static final ResourceLocation LOGO_SPRINT = new ResourceLocation("minecraftmodde", "textures/gui/logo_mgp_sprint.png");

    public static final ResourceLocation FONT_INLINE_WIDE  = new ResourceLocation("minecraftmodde", "mgpinline_boldwide");
    public static final ResourceLocation FONT_DISPLAY_WIDE = new ResourceLocation("minecraftmodde", "mgpdisplay_boldwide");
    public static final ResourceLocation FONT_PILOT_NAME   = new ResourceLocation("minecraftmodde", "mgpdisplaymediumexpanded");

    private static final int C_BG_TV_SOLID = 0xFF06060A;
    private static final int C_RED_MOTOGP  = 0xFFE2001A;
    private static final int C_ROW_BG      = 0xFF0E0E16;
    private static final int C_ROW_BORDER  = 0xFF350409;
    private static final int C_WHITE       = 0xFFFFFFFF;

    private static boolean active = false;
    private static boolean alreadyShownForThisSession = false;

    private static final long ENTER_DURATION_MS   = 800L;
    private static final long EXIT_DURATION_MS    = 800L;
    private static final long PAGE_SWAP_TIME_MS   = 60_000L;
    private static final long PAGE_TRANS_HALF_MS  = 600L;

    private static long activeElapsedMs = 0L;
    private static long lastFrameTime = 0L;

    public static void show() {
        show(false);
    }

    public static void show(boolean force) {
        if (!force && (active || alreadyShownForThisSession)) {
            return;
        }

        active = true;
        alreadyShownForThisSession = true;
        activeElapsedMs = 0L;
        lastFrameTime = System.currentTimeMillis();
        MotoGPAudioManager.playNoLive();
    }

    public static void hide() {
        active = false;
        activeElapsedMs = 0L;
        lastFrameTime = 0L;
        MotoGPAudioManager.playOpeningSequence();
    }

    public static long getTotalDisplayDurationMs() {
        String sess = ClientRaceData.session != null ? ClientRaceData.session : "";
        return isRaceSession(sess) ? 120_000L : 60_000L;
    }

    public static boolean isResultsActive() {
        if (!active) return false;
        long totalDuration = getTotalDisplayDurationMs();
        if (activeElapsedMs > totalDuration) {
            active = false;
            MotoGPAudioManager.stopAll(0.05f);
            return false;
        }
        return true;
    }

    @Override
    public boolean isVisible() {
        if (ClientRaceData.phase != RacePhase.FINISH) {
            alreadyShownForThisSession = false;
        }
        return isResultsActive();
    }

    @Override
    public void render(MatrixStack ms, Minecraft mc, FontRenderer font, float partialTicks) {
        if (!isVisible()) return;

        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();

        long now = System.currentTimeMillis();
        if (lastFrameTime == 0L) lastFrameTime = now;
        long delta = now - lastFrameTime;
        lastFrameTime = now;

        if (!mc.isPaused()) {
            activeElapsedMs += delta;
        }

        long totalDuration = getTotalDisplayDurationMs();

        if (activeElapsedMs > totalDuration) {
            active = false;
            MotoGPAudioManager.stopAll(0.05f);
            return;
        }

        String sess = ClientRaceData.session != null ? ClientRaceData.session : "";
        boolean isTimed = isTimedSession(sess);
        boolean isRace  = isRaceSession(sess);

        boolean isStandingsPage = isRace && (activeElapsedMs >= PAGE_SWAP_TIME_MS);

        float windowAlpha = 1.0f;
        float contentOffsetX = 0.0f;

        long exitStartTime = totalDuration - EXIT_DURATION_MS;

        if (activeElapsedMs < ENTER_DURATION_MS) {
            float p = (float) activeElapsedMs / (float) ENTER_DURATION_MS;
            float eased = HudAnimationController.easeOutCubic(p);
            windowAlpha = eased;
            contentOffsetX = (1.0f - eased) * -screenW;
        } else if (activeElapsedMs > exitStartTime) {
            float p = (float) (activeElapsedMs - exitStartTime) / (float) EXIT_DURATION_MS;
            float eased = HudAnimationController.easeInCubic(p);
            windowAlpha = 1.0f - eased;
            contentOffsetX = eased * screenW;
        }

        float pageOffsetX = 0.0f;
        float contentAlpha = 1.0f;

        if (isRace) {
            long swapDelta = activeElapsedMs - PAGE_SWAP_TIME_MS;

            if (swapDelta >= -PAGE_TRANS_HALF_MS && swapDelta < 0) {
                float progress = (float) (swapDelta + PAGE_TRANS_HALF_MS) / (float) PAGE_TRANS_HALF_MS;
                float eased = HudAnimationController.easeInCubic(1.0f - progress);
                pageOffsetX = eased * 160.0f;
                contentAlpha = 1.0f - eased;
            } else if (swapDelta >= 0 && swapDelta <= PAGE_TRANS_HALF_MS) {
                float progress = (float) swapDelta / (float) PAGE_TRANS_HALF_MS;
                float eased = HudAnimationController.easeOutCubic(progress);
                pageOffsetX = (1.0f - eased) * -160.0f;
                contentAlpha = eased;
            }
        }

        float totalContentAlpha = windowAlpha * contentAlpha;

        ms.pushPose();
        ms.translate(0, 0, 800);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        renderAnimatedBackground(ms, screenW, screenH, activeElapsedMs, windowAlpha);

        ms.pushPose();
        ms.translate(contentOffsetX, 0, 0);

        int leftColW = (int) (screenW * 0.32f);
        int tableX   = leftColW + 10;
        int tableW   = screenW - tableX - 16;

        String leftLabel;
        if (isStandingsPage) {
            leftLabel = "LEADER";
        } else if (isRace) {
            leftLabel = "WINNER";
        } else {
            leftLabel = "FASTEST LAP";
        }

        renderPlayerSkin(mc, 0 + 50, 0, leftColW - 50, screenH, pageOffsetX, totalContentAlpha);

        ms.pushPose();
        ms.translate(pageOffsetX, 0, 0);

        renderVerticalHeightText(ms, font, 0, 0, screenH, leftLabel, totalContentAlpha);
        int tableTopY = renderHeader(ms, mc, font, tableX, 16, tableW, isStandingsPage, totalContentAlpha);
        renderTable(ms, font, tableX, tableTopY, tableW, screenH, isStandingsPage, isTimed, totalContentAlpha);

        ms.popPose();
        ms.popPose();
        ms.popPose();
    }

    private void renderAnimatedBackground(MatrixStack ms, int w, int h, long animTime, float alpha) {
        AbstractGui.fill(ms, 0, 0, w, h, colorWithAlpha(C_BG_TV_SOLID, alpha));

        double dTime = (double) animTime;
        double pulse = Math.sin(dTime * 0.0035) * 0.18 + 0.82;
        int glowW = (int) (w * 0.38);
        for (int i = 0; i < glowW; i++) {
            float fade = (1.0f - ((float) i / glowW));
            int a = (int) (85.0 * fade * pulse * alpha);
            AbstractGui.fill(ms, i, 0, i + 1, h, (a << 24) | 0x8A000F);
        }

        int streakCount = 14;
        for (int i = 0; i < streakCount; i++) {
            int barY = 12 + i * (h / streakCount);
            double speed = 0.42 + ((i % 4) * 0.16);
            double travelRange = (double) w + 550.0;
            double posX = ((dTime * speed + (i * 150.0)) % travelRange) - 250.0;

            int streakLen = 140 + ((i % 3) * 70);
            int startX = (int) posX;
            int endX   = startX + streakLen;

            if (endX > 0 && startX < w + 200) {
                AbstractGui.fill(ms, startX, barY, endX, barY + 2, colorWithAlpha(0x66B80014, alpha));
                int tipW = Math.min(26, endX - startX);
                AbstractGui.fill(ms, endX - tipW, barY, endX, barY + 2, colorWithAlpha(0xCCFF1A33, alpha));
            }
        }

        AbstractGui.fill(ms, 0, 0, w, 2, colorWithAlpha(C_RED_MOTOGP, alpha));
        AbstractGui.fill(ms, 0, h - 2, w, h, colorWithAlpha(C_RED_MOTOGP, alpha));

        int beamX = (int) (((dTime * 0.6) % ((double) w + 250.0)) - 120.0);
        if (beamX + 100 > 0 && beamX < w) {
            AbstractGui.fill(ms, Math.max(0, beamX), 0, Math.min(w, beamX + 100), 2, colorWithAlpha(0xFFFFFFFF, alpha));
        }
    }

    private void renderVerticalHeightText(MatrixStack ms, FontRenderer font, int x, int y, int h, String label, float alpha) {
        StringTextComponent comp = new StringTextComponent(label);
        comp.setStyle(Style.EMPTY.withFont(FONT_INLINE_WIDE));

        int rawWidth = font.width(comp);
        if (rawWidth <= 0) return;

        float availableHeight = (float) h - 32.0f;
        float targetScale = availableHeight / (float) rawWidth;

        float maxThickness = 46.0f;
        if (targetScale * 9.0f > maxThickness) {
            targetScale = maxThickness / 9.0f;
        }

        float textLength = (float) rawWidth * targetScale;
        float startY = y + h - (h - textLength) / 2.0f;
        float startX = x + 18.0f;

        ms.pushPose();
        ms.translate(startX, startY, 0);
        ms.mulPose(Vector3f.ZP.rotationDegrees(-90f));
        ms.scale(targetScale, targetScale, 1.0f);

        font.draw(ms, comp, 0, 0, colorWithAlpha(C_WHITE, alpha));

        ms.popPose();
    }

    private void renderPlayerSkin(Minecraft mc, int x, int y, int w, int h, float totalOffsetX, float alpha) {
        if (alpha <= 0.05f) return;

        LivingEntity entityToRender = mc.player;
        List<String> pilots = getPilotsList();
        if (!pilots.isEmpty() && mc.level != null) {
            String p1Name = cleanPilotName(pilots.get(0));
            for (PlayerEntity player : mc.level.players()) {
                if (player.getName().getString().equalsIgnoreCase(p1Name)) {
                    entityToRender = player;
                    break;
                }
            }
        }

        if (entityToRender == null) return;

        ItemStack mainHand = entityToRender.getItemBySlot(EquipmentSlotType.MAINHAND);
        ItemStack offHand  = entityToRender.getItemBySlot(EquipmentSlotType.OFFHAND);

        float prevAnimPos      = entityToRender.animationPosition;
        float prevAnimSpeed    = entityToRender.animationSpeed;
        float prevAnimSpeedOld = entityToRender.animationSpeedOld;
        float prevAttackAnim   = entityToRender.attackAnim;
        float prevOAttackAnim  = entityToRender.oAttackAnim;
        boolean prevSwinging   = entityToRender.swinging;
        int prevSwingTime      = entityToRender.swingTime;
        boolean wasInvisible   = entityToRender.isInvisible();

        entityToRender.setItemSlot(EquipmentSlotType.MAINHAND, ItemStack.EMPTY);
        entityToRender.setItemSlot(EquipmentSlotType.OFFHAND,  ItemStack.EMPTY);
        entityToRender.animationPosition = 0.0f;
        entityToRender.animationSpeed    = 0.0f;
        entityToRender.animationSpeedOld = 0.0f;
        entityToRender.attackAnim        = 0.0f;
        entityToRender.oAttackAnim       = 0.0f;
        entityToRender.swinging          = false;
        entityToRender.swingTime         = 0;
        entityToRender.setInvisible(false);

        int avatarX = x + (w / 2) + 10 + (int) totalOffsetX;
        int avatarY = y + h - 18;
        int avatarScale = (int) (h * 0.42f);

        RenderSystem.clear(256, Minecraft.ON_OSX);
        RenderSystem.pushMatrix();
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);

        InventoryScreen.renderEntityInInventory(avatarX, avatarY, avatarScale, -22.0f, -4.0f, entityToRender);

        RenderSystem.popMatrix();
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();

        entityToRender.setItemSlot(EquipmentSlotType.MAINHAND, mainHand);
        entityToRender.setItemSlot(EquipmentSlotType.OFFHAND,  offHand);
        entityToRender.animationPosition = prevAnimPos;
        entityToRender.animationSpeed    = prevAnimSpeed;
        entityToRender.animationSpeedOld = prevAnimSpeedOld;
        entityToRender.attackAnim        = prevAttackAnim;
        entityToRender.oAttackAnim       = prevOAttackAnim;
        entityToRender.swinging          = prevSwinging;
        entityToRender.swingTime         = prevSwingTime;
        entityToRender.setInvisible(wasInvisible);
    }

    private int renderHeader(MatrixStack ms, Minecraft mc, FontRenderer font, int x, int y, int w, boolean isStandings, float alpha) {
        String sess = ClientRaceData.session != null ? ClientRaceData.session.toUpperCase() : "RACE";
        boolean isSprint = sess.contains("SPR");

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.color4f(1.0f, 1.0f, 1.0f, alpha);

        int logoW;
        if (isSprint && !isStandings) {
            mc.getTextureManager().bind(LOGO_SPRINT);
            AbstractGui.blit(ms, x, y, 0, 0, 54, 20, 54, 20);
            logoW = 54;
        } else {
            mc.getTextureManager().bind(LOGO_MOTOGP);
            AbstractGui.blit(ms, x, y + 2, 0, 0, 62, 11, 62, 11);
            logoW = 62;
        }

        String hashtag = ClientRaceData.gpName != null ? ClientRaceData.gpName.replace("_", " ") : "#CUBANBYNIGHT";
        if (!hashtag.startsWith("#")) hashtag = "#" + hashtag;

        StringTextComponent hashComp = new StringTextComponent(hashtag);
        hashComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));

        ms.pushPose();
        ms.translate(x + logoW + 8, y + 8.0f, 0);
        ms.scale(0.75f, 0.75f, 1.0f);
        font.draw(ms, hashComp, 0, 0, colorWithAlpha(C_WHITE, alpha));
        ms.popPose();

        String resultTitle = isStandings ? "RIDER STANDINGS" : getSessionResultTitle(sess);
        StringTextComponent titleComp = new StringTextComponent(resultTitle);
        titleComp.setStyle(Style.EMPTY.withFont(FONT_DISPLAY_WIDE));

        ms.pushPose();
        ms.translate(x, y + 22, 0);
        ms.scale(1.70f, 1.70f, 1.0f);
        font.draw(ms, titleComp, 0, 0, colorWithAlpha(C_WHITE, alpha));
        ms.popPose();

        return y + 46;
    }

    private void renderTable(MatrixStack ms, FontRenderer font, int x, int y, int w, int screenH, boolean isStandings, boolean isTimed, float alpha) {
        List<String> pilots = getPilotsList();
        int rows = Math.min(pilots.size(), 10);

        int availableH = screenH - y - 18;
        int rowH = Math.max(14, Math.min(18, availableH / 10));

        boolean isSprint = isSprintSession(ClientRaceData.session);

        int colPosW = 18;
        int colNumW = 24;
        int xPos    = x + 2;
        int xNum    = xPos + colPosW + 4;
        int xName   = xNum + colNumW + 8;

        int xPoints, xTime;

        if (isStandings) {
            xPoints = x + (int) (w * 0.78f);
            xTime   = -1;
        } else if (isTimed) {
            xPoints = -1;
            xTime   = x + (int) (w * 0.78f);
        } else {
            xPoints = x + (int) (w * 0.65f);
            xTime   = x + (int) (w * 0.78f);
        }

        for (int i = 0; i < rows; i++) {
            int rowY = y + (i * rowH);
            String pilotRaw = pilots.get(i);
            int number = getPilotNumber(pilotRaw, i);

            AbstractGui.fill(ms, x, rowY, x + w, rowY + rowH - 2, colorWithAlpha(C_ROW_BG, alpha));
            AbstractGui.fill(ms, x, rowY + rowH - 2, x + w, rowY + rowH - 1, colorWithAlpha(C_ROW_BORDER, alpha));

            StringTextComponent posComp = new StringTextComponent(String.valueOf(i + 1));
            posComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_GP));
            font.draw(ms, posComp, xPos + 4, rowY + (rowH - 10) / 2f, colorWithAlpha(C_WHITE, alpha));

            int teamColor = getTeamColor(number);
            int badgeH = rowH - 4;
            AbstractGui.fill(ms, xNum, rowY + 1, xNum + colNumW, rowY + 1 + badgeH, colorWithAlpha(teamColor, alpha));

            StringTextComponent numComp = new StringTextComponent(String.valueOf(number));
            numComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_GP));
            float nw = font.width(numComp) * 0.75f;
            int numTextColor = (teamColor == 0xFFFFFFFF || teamColor == 0xFFD6E000) ? 0xFF000000 : 0xFFFFFFFF;

            ms.pushPose();
            ms.translate(xNum + (colNumW - nw) / 2f, rowY + (rowH - 9) / 2f, 0);
            ms.scale(0.75f, 0.75f, 1f);
            font.draw(ms, numComp, 0, 0, colorWithAlpha(numTextColor, alpha));
            ms.popPose();

            String pilotName = formatFullName(pilotRaw);
            StringTextComponent nameComp = new StringTextComponent(pilotName);
            nameComp.setStyle(Style.EMPTY.withFont(FONT_PILOT_NAME));

            ms.pushPose();
            ms.translate(xName, rowY + (rowH - 10) / 2f, 0);
            ms.scale(0.82f, 0.82f, 1f);
            font.draw(ms, nameComp, 0, 0, colorWithAlpha(C_WHITE, alpha));
            ms.popPose();

            if (isStandings) {
                double totalPts = getPointsForPosition(i + 1, isSprint);
                StringTextComponent champPts = new StringTextComponent(formatPoints(totalPts) + " PTS");
                champPts.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_GP));
                font.draw(ms, champPts, xPoints, rowY + (rowH - 10) / 2f, colorWithAlpha(C_WHITE, alpha));
            } else if (!isTimed && xPoints > 0) {
                double pts = getPointsForPosition(i + 1, isSprint);
                if (pts > 0) {
                    StringTextComponent ptsComp = new StringTextComponent("+" + formatPoints(pts));
                    ptsComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_GP));
                    font.draw(ms, ptsComp, xPoints, rowY + (rowH - 10) / 2f, colorWithAlpha(C_WHITE, alpha));
                }
            }

            if (xTime > 0) {
                String timeGap = getPilotTimeOrGap(pilotRaw, i, isTimed);
                StringTextComponent timeComp = new StringTextComponent(timeGap);
                timeComp.setStyle(Style.EMPTY.withFont(HudRenderUtils.FONT_SESSION));

                int timeColor = C_WHITE;
                if (timeGap.equals("DNF") || timeGap.equals("DNS") || timeGap.equals("NC")) {
                    timeColor = 0xFFFFAA00;
                }

                font.draw(ms, timeComp, xTime, rowY + (rowH - 9) / 2f, colorWithAlpha(timeColor, alpha));
            }
        }
    }

    private String getPilotTimeOrGap(String pilotRaw, int index, boolean isTimed) {
        String cleanName = cleanPilotName(pilotRaw);
        String status = null;

        if (ClientRaceData.pilotStatuses != null) {
            status = ClientRaceData.pilotStatuses.get(cleanName);
            if (status == null) status = ClientRaceData.pilotStatuses.get(pilotRaw);
        }

        if (status != null && !status.isEmpty()) {
            String upper = status.toUpperCase().trim();
            if (upper.contains("DNS")) return (index == 0 && !isTimed) ? "WINNER" : "DNS";
            if (upper.contains("DNF") || upper.contains("OUT") || upper.contains("CRASH")) return "DNF";
            if (upper.contains("NC"))  return "NC";

            String cleanTime = upper.replace("_BEST", "")
                    .replace("BEST", "")
                    .replace("_PB", "")
                    .replace("PB", "")
                    .replace("_ORANGE", "")
                    .trim();

            if (cleanTime.length() > 11 && cleanTime.contains(":")) {
                cleanTime = "19:37.125";
            }

            if (!cleanTime.contains("SECTOR") && (cleanTime.contains(":") || cleanTime.contains(".") || cleanTime.contains("+"))) {
                return (index == 0) ? cleanTime : (cleanTime.startsWith("+") ? cleanTime : "+" + cleanTime);
            }
            if (index == 0 && (upper.equals("WINNER") || upper.equals("LEADER"))) {
                return "WINNER";
            }
        }

        if (!isTimed && index == 0) {
            return "WINNER";
        }

        return isTimed ? "NC" : "DNS";
    }

    private List<String> getPilotsList() {
        List<String> list = new ArrayList<>();
        if (ClientRaceData.registeredPilotNames != null) {
            for (String p : ClientRaceData.registeredPilotNames) {
                if (!p.equalsIgnoreCase("NO PILOTS REGISTERED") && !p.trim().isEmpty()) {
                    String clean = cleanPilotName(p);
                    if (!containsIgnoreCase(list, clean)) {
                        list.add(clean);
                    }
                }
            }
        }

        if (list.isEmpty() && Minecraft.getInstance().player != null) {
            list.add(cleanPilotName(Minecraft.getInstance().player.getName().getString()));
        }

        return list;
    }

    private static boolean containsIgnoreCase(List<String> list, String name) {
        for (String s : list) {
            if (s.equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    private static String cleanPilotName(String raw) {
        if (raw == null || raw.isEmpty()) return "DEV";
        String clean = raw.replaceAll("^[0-9]+\\s+", "").trim();
        if (clean.contains("|")) clean = clean.split("\\|")[0].trim();
        return clean.replace("_", " ").trim();
    }

    private static String formatFullName(String raw) {
        return cleanPilotName(raw).toUpperCase();
    }

    private static int getPilotNumber(String rawName, int index) {
        String clean = cleanPilotName(rawName).toUpperCase();

        if (ClientRaceData.pilotNumbers != null) {
            Integer num = ClientRaceData.pilotNumbers.get(clean);
            if (num != null) return num;
            for (Map.Entry<String, Integer> entry : ClientRaceData.pilotNumbers.entrySet()) {
                if (clean.contains(entry.getKey()) || entry.getKey().contains(clean)) {
                    return entry.getValue();
                }
            }
        }
        return index + 1;
    }

    private static int getTeamColor(int number) {
        switch (number) {
            case 93: case 63: return 0xFFD00010;
            case 89: case 72: return 0xFF7A288E;
            case 79:          return 0xFF0099DD;
            case 49: case 21: return 0xFFD6E000;
            case 73: case 54: return 0xFF7E9DB9;
            case 37: case 33: return 0xFFE85B00;
            case 20: case 42: return 0xFF0044AA;
            case 10: case 36: return 0xFFFF5500;
            default: {
                int[] palette = { 0xFF7A288E, 0xFFD00010, 0xFF0099DD, 0xFFE85B00, 0xFF0044AA, 0xFFD6E000 };
                return palette[Math.abs(number) % palette.length];
            }
        }
    }

    public static boolean isTimedSession(String session) {
        if (session == null || session.isEmpty()) return false;
        String s = session.toUpperCase().replace("_", " ").trim();
        return s.startsWith("FP") || s.contains("FREE") || s.contains("PRACTICE")
                || s.equals("PR") || s.startsWith("Q") || s.contains("QUALIF")
                || s.contains("WUP") || s.contains("WARM");
    }

    public static boolean isSprintSession(String session) {
        if (session == null) return false;
        String s = session.toUpperCase();
        return s.contains("SPR");
    }

    public static boolean isRaceSession(String session) {
        if (session == null || session.isEmpty()) return true;
        String s = session.toUpperCase().replace("_", " ").trim();
        if (isTimedSession(s)) return false;
        return s.contains("RAC") || s.contains("GRAND PRIX") || s.contains("GP") || s.contains("SPR");
    }

    private String getSessionResultTitle(String rawSess) {
        String s = rawSess != null ? rawSess.toUpperCase().replace("_", " ").trim() : "RACE";
        if (s.contains("SPR")) return "SPRINT RESULTS";
        if (s.contains("GRAND PRIX")) return "GRAND PRIX RESULTS";
        if (s.contains("RAC")) return "RACE RESULTS";
        if (s.contains("PRACTICE") || s.equals("PR")) return "PRACTICE RESULTS";
        if (s.contains("Q1") || s.contains("Q2")) return s + " RESULTS";
        if (s.contains("FP")) return s + " RESULTS";
        if (s.contains("WUP")) return "WARM UP RESULTS";
        return s + " RESULTS";
    }

    private double getPointsForPosition(int pos, boolean isSprint) {
        if (isSprint) {
            int[] sprintPts = { 12, 9, 7, 6, 5, 4, 3, 2, 1 };
            return ((pos >= 1 && pos <= sprintPts.length) ? sprintPts[pos - 1] : 0) * effectivePointsMultiplier();
        } else {
            int[] racePts = { 25, 20, 16, 13, 11, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1 };
            return ((pos >= 1 && pos <= racePts.length) ? racePts[pos - 1] : 0) * effectivePointsMultiplier();
        }
    }

    /** Results broadcast: a completed normal race awards full points; a Race Direction
     * decision under red flag overrides it with half/full points. This displays points
     * for the provided positions; the official classification still needs validation. */
    private static double effectivePointsMultiplier() {
        RaceDirectionManager rd = RaceDirectionManager.get();
        return rd.hasOfficialPointsDecision() ? rd.getPointsMultiplier() : 1.0D;
    }

    private static String formatPoints(double points) {
        if (points == Math.rint(points)) return Long.toString((long) points);
        return String.format(java.util.Locale.US, "%.1f", points);
    }

    private static int colorWithAlpha(int color, float alpha) {
        int a = (color >>> 24);
        int rgb = color & 0x00FFFFFF;
        int newA = Math.max(0, Math.min(255, (int) (a * alpha)));
        return (newA << 24) | rgb;
    }
}