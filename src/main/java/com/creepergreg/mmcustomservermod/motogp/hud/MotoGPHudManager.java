package com.creepergreg.mmcustomservermod.motogp.hud;

import com.creepergreg.mmcustomservermod.motogp.hud.common.HudAnimationController;
import com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData;
import com.creepergreg.mmcustomservermod.motogp.hud.banner.FlagBannerHud;
import com.creepergreg.mmcustomservermod.motogp.hud.banner.ProcedureBannerHud;
import com.creepergreg.mmcustomservermod.motogp.hud.banner.RaceDirectionBannerHud;
import com.creepergreg.mmcustomservermod.motogp.hud.procedure.PitlaneProcedureHud;
import com.creepergreg.mmcustomservermod.motogp.hud.results.SessionResultsHud;
import com.creepergreg.mmcustomservermod.motogp.hud.session.SessionBadgeHud;
import com.creepergreg.mmcustomservermod.motogp.hud.status.PilotLiveStatusHud;
import com.creepergreg.mmcustomservermod.motogp.hud.status.PilotPenaltyHud;
import com.creepergreg.mmcustomservermod.motogp.hud.tower.TimingTowerHud;
import com.creepergreg.mmcustomservermod.motogp.hud.tracker.LiveSectorTrackerHud;
import com.creepergreg.mmcustomservermod.motogp.hud.watermark.WatermarkHud;
import com.creepergreg.mmcustomservermod.broadcast.client.CameraRenderManager;
import com.creepergreg.mmcustomservermod.motogp.hud.telemetry.MotoGPSpeedometerHud;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.IngameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.CreativeScreen;
import net.minecraft.client.gui.screen.inventory.InventoryScreen;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

public class MotoGPHudManager {

    private final List<IHudComponent> components = new ArrayList<>();
    private final ProcedureBannerHud procedureBanner = new ProcedureBannerHud();

    public MotoGPHudManager() {
        components.add(new SessionBadgeHud());
        components.add(new TimingTowerHud());
        components.add(new SessionResultsHud());
        components.add(new FlagBannerHud());
        components.add(new LiveSectorTrackerHud());
        components.add(new PilotLiveStatusHud());
        components.add(new PilotPenaltyHud());
        components.add(procedureBanner);
        components.add(new PitlaneProcedureHud());
        components.add(new com.creepergreg.mmcustomservermod.motogp.hud.status.PitReturnHud());
        components.add(new WatermarkHud());
        components.add(new RaceDirectionBannerHud());
    }

    // ── MASQUE LE CHAT PENDANT L'ÉCRAN DES RÉSULTATS ─────────────────────────────
    @SubscribeEvent
    public void onRenderOverlayPre(RenderGameOverlayEvent.Pre event) {
        if (event.getType() == RenderGameOverlayEvent.ElementType.CHAT) {
            if (com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData.hudVisible && SessionResultsHud.isResultsActive()) {
                event.setCanceled(true); // Bloque complètement l'affichage du chat
            }
        }
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL || CameraRenderManager.isRenderingCamera) return;
        Minecraft mc = Minecraft.getInstance();
        // With a screen open, Minecraft renders Forge's overlays even under F1.
        // GameRenderer then clears their depth buffer before drawing the menu.
        if (mc.options.hideGui && !showsHudWithF1(mc.screen)) return;
        renderMotoGPHud(event.getMatrixStack(), event.getPartialTicks());
    }

    private static boolean showsHudWithF1(Screen screen) {
        return screen instanceof ChatScreen
                || screen instanceof IngameMenuScreen
                || screen instanceof InventoryScreen
                || screen instanceof CreativeScreen;
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.options.hideGui || mc.screen != null || mc.getOverlay() != null
                || mc.player == null || mc.level == null || CameraRenderManager.isRenderingCamera
                || (!ClientRaceData.hudVisible && !HudAnimationController.isVisible())) return;

        // F1 skips IngameGui.render during ordinary play. Render at the end of
        // the main world pass, while its framebuffer is still active; the
        // RenderTick END hook runs after that frame has already been presented.
        RenderSystem.matrixMode(GL11.GL_PROJECTION);
        RenderSystem.pushMatrix();
        RenderSystem.loadIdentity();
        double scale = mc.getWindow().getGuiScale();
        float farPlane = ForgeHooksClient.getGuiFarPlane();
        RenderSystem.ortho(0, mc.getWindow().getWidth() / scale,
                mc.getWindow().getHeight() / scale, 0, 1000, farPlane);
        RenderSystem.matrixMode(GL11.GL_MODELVIEW);
        RenderSystem.pushMatrix();
        RenderSystem.loadIdentity();
        RenderSystem.translatef(0, 0, 1000 - farPlane);

        try {
            RenderSystem.disableDepthTest();
            RenderSystem.enableTexture();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.color4f(1, 1, 1, 1);
            renderMotoGPHud(new MatrixStack(), event.getPartialTicks());
        } finally {
            RenderSystem.color4f(1, 1, 1, 1);
            RenderSystem.disableBlend();
            RenderSystem.enableDepthTest();
            RenderSystem.popMatrix();
            RenderSystem.matrixMode(GL11.GL_PROJECTION);
            RenderSystem.popMatrix();
            RenderSystem.matrixMode(GL11.GL_MODELVIEW);
        }
    }

    private void renderMotoGPHud(MatrixStack ms, float partialTicks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || (!ClientRaceData.hudVisible && !HudAnimationController.isVisible())) return;

        FontRenderer font = mc.font;

        boolean resultsActive = ClientRaceData.hudVisible && SessionResultsHud.isResultsActive();

        // En pré-départ, seules les informations de procédure doivent être affichées.
        // Empêche la barre de suivi live (chronos/secteurs) de rester visible
        // pendant le Sighting Lap et le Warm-up Lap, y compris après un restart.
        boolean preRaceProcedure =
                com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData.phase
                        == com.creepergreg.mmcustomservermod.motogp.logic.RacePhase.SIGHTING_LAP
                        || com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData.phase
                        == com.creepergreg.mmcustomservermod.motogp.logic.RacePhase.WARMUP_LAP;

        float hudScale = com.creepergreg.mmcustomservermod.motogp.client.MotoGPHudScaleSettings.getScale();
        boolean pauseMenu = mc.screen instanceof IngameMenuScreen;
        boolean procedureVisible = pauseMenu && !resultsActive && procedureBanner.isVisible();
        int guiW = mc.getWindow().getGuiScaledWidth();
        int guiH = mc.getWindow().getGuiScaledHeight();
        for (IHudComponent component : components) {
            if (!ClientRaceData.hudVisible && !(component instanceof WatermarkHud)
                    && !(component instanceof TimingTowerHud) && !(component instanceof SessionBadgeHud)) continue;
            if (resultsActive && !(component instanceof SessionResultsHud) && !(component instanceof WatermarkHud) && !(component instanceof com.creepergreg.mmcustomservermod.motogp.hud.status.PitReturnHud)) {
                continue;
            }
            if (preRaceProcedure && (component instanceof LiveSectorTrackerHud
                    || component instanceof PilotLiveStatusHud)) {
                continue;
            }
            if (!component.isVisible()) continue;

            if (component instanceof SessionResultsHud) {
                ms.pushPose();
                component.render(ms, mc, font, partialTicks);
                ms.popPose();
                continue;
            }

            float anchorX = 0f;
            float anchorY = 0f;
            float componentScale = hudScale;
            if (component instanceof FlagBannerHud || component instanceof ProcedureBannerHud
                    || component instanceof RaceDirectionBannerHud || component instanceof com.creepergreg.mmcustomservermod.motogp.hud.status.PitReturnHud) {
                anchorX = guiW / 2f;
                if (pauseMenu) {
                    // Leave a gap before the vanilla pause title at y=40.
                    float maxScale = component instanceof FlagBannerHud && !procedureVisible
                            ? 1f : 36f / ProcedureBannerHud.maxBottomY(font);
                    componentScale = Math.min(hudScale, maxScale);
                }
            } else if (component instanceof PitlaneProcedureHud || component instanceof PilotPenaltyHud) {
                anchorX = guiW;
                anchorY = guiH / 2f;
            } else if (component instanceof LiveSectorTrackerHud) {
                anchorX = guiW;
                anchorY = 0f;
            } else if (component instanceof PilotLiveStatusHud) {
                anchorX = guiW / 2f;
                anchorY = guiH;
            } else if (component instanceof WatermarkHud) {
                anchorX = guiW;
                anchorY = guiH;
            }

            ms.pushPose();
            ms.translate(anchorX * (1f - componentScale), anchorY * (1f - componentScale), 0f);
            ms.scale(componentScale, componentScale, 1f);
            component.render(ms, mc, font, partialTicks);
            ms.popPose();
        }
        MotoGPSpeedometerHud.INSTANCE.render(ms, mc, font, partialTicks);
    }
}
