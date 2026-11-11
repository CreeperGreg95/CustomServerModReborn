package com.creepergreg.mmcustomservermod.motogp.hud.telemetry;

import com.creepergreg.mmcustomservermod.motogp.hud.IHudComponent;
import com.creepergreg.mmcustomservermod.motogp.hud.common.HudRenderUtils;
import com.creepergreg.mmcustomservermod.motogp.hud.common.PilotIdentityHud;
import com.creepergreg.mmcustomservermod.motogp.client.MotoGPHudScaleSettings;
import com.creepergreg.mmcustomservermod.motogp.hud.results.SessionResultsHud;
import com.creepergreg.mmcustomservermod.motogp.logic.RacePhase;
import com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.Style;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;
import java.util.Map;

@Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class MotoGPSpeedometerHud implements IHudComponent {

    public static final MotoGPSpeedometerHud INSTANCE = new MotoGPSpeedometerHud();
    public static boolean ENABLED = true;

    // ── EMPLACEMENT DES POLICES (Prêt pour vos futures polices MotoGP) ─────
    public static ResourceLocation FONT_SPEED_DIGITS = HudRenderUtils.FONT_GP;
    public static ResourceLocation FONT_NUMBER_BADGE = HudRenderUtils.FONT_GP;
    public static ResourceLocation FONT_TEXT          = HudRenderUtils.FONT_SESSION;

    private static double smoothedSpeedBps = 0.0;

    @SubscribeEvent
    public static void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;
        INSTANCE.render(event.getMatrixStack(), mc, mc.font, event.getPartialTicks());
    }

    @Override
    public boolean isVisible() {
        if (!ENABLED || SessionResultsHud.isResultsActive()) return false;
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null
                && ClientRaceData.hudVisible
                && ClientRaceData.session != null
                && !ClientRaceData.session.equalsIgnoreCase("none")
                && ClientRaceData.phase != RacePhase.IDLE;
    }

    @Override
    public void render(MatrixStack ms, Minecraft mc, FontRenderer font, float partialTicks) {
        if (!isVisible() || mc.player == null) return;

        // Réinitialisation OpenGL pour empêcher l'assombrissement dû à la météo
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);

        // 1. Calcul physique de la vitesse et détection de recul
        Vector3d vel = mc.player.getDeltaMovement();
        Vector3d look = mc.player.getViewVector(1.0f);

        double currentBps = Math.sqrt(vel.x * vel.x + vel.z * vel.z) * 20.0;
        smoothedSpeedBps += (currentBps - smoothedSpeedBps) * 0.25;
        int speedDisplay = (int) Math.round(smoothedSpeedBps);

        double dotProduct = (vel.x * look.x) + (vel.z * look.z);
        boolean isReversing = speedDisplay > 0 && dotProduct < -0.01;

        // Rapports : -1 = R, 0 = N, 1 à 6 = Marche avant
        int gear = 0;
        if (isReversing) {
            gear = -1;
        } else if (speedDisplay > 28) gear = 6;
        else if (speedDisplay > 22) gear = 5;
        else if (speedDisplay > 16) gear = 4;
        else if (speedDisplay > 10) gear = 3;
        else if (speedDisplay > 3)  gear = 2;
        else if (speedDisplay > 0)  gear = 1;

        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();

        // Axe central unique pour aligner tous les éléments
        int centerX = screenWidth - 52;
        int topY = screenHeight - 62;

        // Ce HUD est rendu via son propre événement Forge et n'est pas dans
        // MotoGPHudManager. Appliquer ici le même facteur, ancré en bas à droite.
        float hudScale = MotoGPHudScaleSettings.getScale();
        ms.pushPose();
        ms.translate(screenWidth * (1f - hudScale), screenHeight * (1f - hudScale), 0f);
        ms.scale(hudScale, hudScale, 1f);
        ms.translate(0, 0, 420);

        // ── 1. GESTION DU PSEUDO (Court / Long si 4+ caractères) ───────────
        String rawName = mc.player.getName().getString().toUpperCase();
        String displayedName;

        if (rawName.length() <= 3) {
            displayedName = rawName;
        } else {
            boolean showFullName = ((System.currentTimeMillis() / 4000L) % 2) == 1;
            displayedName = showFullName ? rawName : rawName.substring(0, 3);
        }

        int configuredNumber = PilotIdentityHud.number(mc.player.getName().getString(), 0);
        String pilotNumber = configuredNumber > 0 ? Integer.toString(configuredNumber) : "--";
        int teamColor = configuredNumber > 0 ? PilotIdentityHud.colour(configuredNumber) : 0xFF666666;

        StringTextComponent nameComp = new StringTextComponent(displayedName);
        nameComp.setStyle(Style.EMPTY.withFont(FONT_TEXT));
        float nameScale = 0.70f;
        int nameW = (int) (font.width(nameComp) * nameScale);

        StringTextComponent numComp = new StringTextComponent(pilotNumber);
        numComp.setStyle(Style.EMPTY.withFont(FONT_NUMBER_BADGE));
        float numScale = 0.65f;
        int numW = (int) (font.width(numComp) * numScale);
        int numBoxW = Math.max(12, numW + 6);
        int numBoxH = 9;

        int dashW = 8;
        int spacing = 3;
        int totalHeaderW = dashW + spacing + nameW + spacing + numBoxW + spacing + dashW;
        int headerStartX = centerX - (totalHeaderW / 2);

        // Tiret gauche
        AbstractGui.fill(ms, headerStartX, topY + 5, headerStartX + dashW, topY + 6, 0xAAFFFFFF);

        // Pseudo
        int nameX = headerStartX + dashW + spacing;
        ms.pushPose();
        ms.translate(nameX, topY + 2.5f, 0);
        ms.scale(nameScale, nameScale, 1f);
        font.draw(ms, nameComp, 0, 0, 0xFFFFFFFF);
        ms.popPose();

        // Boîtier Numéro Team (Violet / Couleur d'écurie)
        int numBoxX = nameX + nameW + spacing;
        AbstractGui.fill(ms, numBoxX, topY + 1, numBoxX + numBoxW, topY + 1 + numBoxH, teamColor);
        ms.pushPose();
        ms.translate(numBoxX + (numBoxW - numW) / 2.0f, topY + 2.5f, 0);
        ms.scale(numScale, numScale, 1f);
        font.draw(ms, numComp, 0, 0, PilotIdentityHud.numberTextColour(teamColor));
        ms.popPose();

        // Tiret droit
        int rightDashX = numBoxX + numBoxW + spacing;
        AbstractGui.fill(ms, rightDashX, topY + 5, rightDashX + dashW, topY + 6, 0xAAFFFFFF);

        // ── 2. JAUGE D'ACCÉLÉRATION / RECUL (CENTRÉE SUR centerX) ──────────
        int barW = 46;
        int barX = centerX - (barW / 2);
        int barY = topY + 13;

        // Rainure
        AbstractGui.fill(ms, barX, barY, barX + barW, barY + 2, 0x6622222A);

        double speedRatio = Math.min(1.0, smoothedSpeedBps / 30.0);
        int fillW = (int) (barW * speedRatio);

        if (fillW > 0) {
            if (isReversing) {
                // Marche arrière : Rouge et remplissage inversé (droite à gauche)
                int startX = barX + barW - fillW;
                AbstractGui.fill(ms, startX, barY, barX + barW, barY + 2, 0xFFFF1111);
            } else {
                // Marche avant : Vert néon (gauche à droite)
                AbstractGui.fill(ms, barX, barY, barX + fillW, barY + 2, 0xFF76FF03);
            }
        }

        // ── 3. CHIFFRE DE VITESSE ET B/S (CENTRÉS ENSEMBLE) ────────────────
        String speedStr = String.valueOf(speedDisplay);
        StringTextComponent speedComp = new StringTextComponent(speedStr);
        speedComp.setStyle(Style.EMPTY.withFont(FONT_SPEED_DIGITS));
        float speedScale = 1.35f;
        int spdW = (int) (font.width(speedComp) * speedScale);

        StringTextComponent unitComp = new StringTextComponent("B/S");
        unitComp.setStyle(Style.EMPTY.withFont(FONT_TEXT));
        float unitScale = 0.65f;
        int unitW = (int) (font.width(unitComp) * unitScale);

        int totalSpeedBlockW = spdW + 3 + unitW;
        int speedStartX = centerX - (totalSpeedBlockW / 2);

        // Chiffre de vitesse
        ms.pushPose();
        ms.translate(speedStartX, topY + 16, 0);
        ms.scale(speedScale, speedScale, 1f);
        font.draw(ms, speedComp, 0, 0, 0xFFFFFFFF);
        ms.popPose();

        // Mention B/S alignée verticalement
        ms.pushPose();
        ms.translate(speedStartX + spdW + 3, topY + 18.5f, 0);
        ms.scale(unitScale, unitScale, 1f);
        font.draw(ms, unitComp, 0, 0, 0xCCFFFFFF);
        ms.popPose();

        // ── 4. BOÎTE DE VITESSES (AVEC N EN 1ÈRE) ─────────────────────────
        int gearY = topY + 33;

        if (gear == -1) {
            drawGearText(ms, font, "R", centerX, gearY, 0xFFFF2222, 0.88f);
        } else if (gear == 0) {
            drawGearText(ms, font, "N", centerX - 7, gearY, 0xFF00FF00, 0.82f);
            drawGearText(ms, font, "1", centerX + 7, gearY, 0x55FFFFFF, 0.68f);
        } else if (gear == 1) {
            drawGearText(ms, font, "N", centerX - 14, gearY, 0x55FFFFFF, 0.68f);
            drawGearText(ms, font, "1", centerX, gearY - 1, 0xFFFFFFFF, 0.88f);
            drawGearText(ms, font, "2", centerX + 14, gearY, 0x55FFFFFF, 0.68f);
        } else {
            drawGearText(ms, font, String.valueOf(gear - 1), centerX - 14, gearY, 0x55FFFFFF, 0.68f);
            drawGearText(ms, font, String.valueOf(gear), centerX, gearY - 1, 0xFFFFFFFF, 0.88f);
            if (gear < 6) {
                drawGearText(ms, font, String.valueOf(gear + 1), centerX + 14, gearY, 0x55FFFFFF, 0.68f);
            }
        }

        ms.popPose();
    }

    private static void drawGearText(MatrixStack ms, FontRenderer font, String text, int centerX, int y, int color, float scale) {
        StringTextComponent comp = new StringTextComponent(text);
        comp.setStyle(Style.EMPTY.withFont(FONT_TEXT));
        ms.pushPose();
        int tw = (int) (font.width(comp) * scale);
        ms.translate(centerX - (tw / 2.0f), y, 0);
        ms.scale(scale, scale, 1f);
        font.draw(ms, comp, 0, 0, color);
        ms.popPose();
    }

    /**
     * Récupère le vrai numéro de course (1 à 999) en ignorant strictement les chronos et badges
     */
    private static String getPlayerConfiguredNumber(Minecraft mc) {
        if (mc.player == null) return "72";
        String name = mc.player.getName().getString();

        try {
            for (Field f : ClientRaceData.class.getDeclaredFields()) {
                f.setAccessible(true);
                String fName = f.getName().toLowerCase();

                if (Map.class.isAssignableFrom(f.getType()) && (fName.contains("number") || fName.contains("pilot"))) {
                    if (fName.contains("badge") || fName.contains("time") || fName.contains("sector")) continue;

                    Map<?, ?> map = (Map<?, ?>) f.get(null);
                    if (map != null && !map.isEmpty()) {
                        Object val = map.get(name);
                        if (val == null) val = map.get(name.toUpperCase());
                        if (val == null) val = map.get(name.toLowerCase());
                        if (val == null) val = map.get(mc.player.getUUID());
                        if (val == null) val = map.get(mc.player.getUUID().toString());

                        if (val != null) {
                            String s = String.valueOf(val).trim();
                            if (s.matches("^[0-9]{1,3}$")) {
                                return s;
                            }
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}

        try {
            if (ClientRaceData.registeredPilotNames != null) {
                for (String p : ClientRaceData.registeredPilotNames) {
                    if (p != null && p.toUpperCase().contains(name.toUpperCase())) {
                        String[] tokens = p.split("[\\s|#]+");
                        for (String t : tokens) {
                            if (t.matches("^[0-9]{1,3}$") && !t.equals("1")) {
                                return t;
                            }
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}

        return "72";
    }

    /**
     * Récupère la couleur officielle d'écurie (violet de la Timing Tower)
     */
    private static int getPlayerTeamColor(Minecraft mc) {
        if (mc.player == null) return 0xFF7B2CBF;
        String name = mc.player.getName().getString();
        String number = getPlayerConfiguredNumber(mc);

        try {
            for (Field f : ClientRaceData.class.getDeclaredFields()) {
                f.setAccessible(true);
                String fName = f.getName().toLowerCase();

                if (Map.class.isAssignableFrom(f.getType()) && (fName.contains("color") || fName.contains("team"))) {
                    Map<?, ?> map = (Map<?, ?>) f.get(null);
                    if (map != null && !map.isEmpty()) {
                        Object val = map.get(name);
                        if (val == null) val = map.get(name.toUpperCase());
                        if (val == null) val = map.get(number);
                        if (val == null) {
                            try { val = map.get(Integer.parseInt(number)); } catch (Exception ignored) {}
                        }

                        if (val instanceof Integer) {
                            int c = (Integer) val;
                            if ((c & 0xFF000000) != 0) return c;
                            return c | 0xFF000000;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}

        return 0xFF7B2CBF;
    }
}