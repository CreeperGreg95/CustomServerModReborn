package com.creepergreg.mmcustomservermod.motogp.hud;

import com.creepergreg.mmcustomservermod.motogp.hud.banner.FlagBannerHud;
import com.creepergreg.mmcustomservermod.motogp.hud.banner.ProcedureBannerHud;
import com.creepergreg.mmcustomservermod.motogp.hud.banner.RaceDirectionBannerHud;
import com.creepergreg.mmcustomservermod.motogp.hud.procedure.PitlaneProcedureHud;
import com.creepergreg.mmcustomservermod.motogp.hud.results.SessionResultsHud;
import com.creepergreg.mmcustomservermod.motogp.hud.session.SessionBadgeHud;
import com.creepergreg.mmcustomservermod.motogp.hud.status.PilotLiveStatusHud;
import com.creepergreg.mmcustomservermod.motogp.hud.tower.TimingTowerHud;
import com.creepergreg.mmcustomservermod.motogp.hud.tracker.LiveSectorTrackerHud;
import com.creepergreg.mmcustomservermod.motogp.hud.watermark.WatermarkHud;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

public class MotoGPHudManager {

    private final List<IHudComponent> components = new ArrayList<>();

    public MotoGPHudManager() {
        components.add(new SessionBadgeHud());
        components.add(new TimingTowerHud());
        components.add(new SessionResultsHud());
        components.add(new FlagBannerHud());
        components.add(new LiveSectorTrackerHud());
        components.add(new PilotLiveStatusHud());
        components.add(new ProcedureBannerHud());
        components.add(new PitlaneProcedureHud());
        components.add(new WatermarkHud());
        components.add(new RaceDirectionBannerHud());
    }

    // ── MASQUE LE CHAT PENDANT L'ÉCRAN DES RÉSULTATS ─────────────────────────────
    @SubscribeEvent
    public void onRenderOverlayPre(RenderGameOverlayEvent.Pre event) {
        if (event.getType() == RenderGameOverlayEvent.ElementType.CHAT) {
            if (SessionResultsHud.isResultsActive()) {
                event.setCanceled(true); // Bloque complètement l'affichage du chat
            }
        }
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        FontRenderer font = mc.font;
        MatrixStack ms = event.getMatrixStack();
        float partialTicks = event.getPartialTicks();

        boolean resultsActive = SessionResultsHud.isResultsActive();

        // En pré-départ, seules les informations de procédure doivent être affichées.
        // Empêche la barre de suivi live (chronos/secteurs) de rester visible
        // pendant le Sighting Lap et le Warm-up Lap, y compris après un restart.
        boolean preRaceProcedure =
                com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData.phase
                        == com.creepergreg.mmcustomservermod.motogp.logic.RacePhase.SIGHTING_LAP
                || com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData.phase
                        == com.creepergreg.mmcustomservermod.motogp.logic.RacePhase.WARMUP_LAP;

        // Chaque famille de HUD garde son point d'ancrage à l'écran.
        // La matrice est isolée par composant pour ne pas déplacer les autres.
        float hudScale = com.creepergreg.mmcustomservermod.motogp.client.MotoGPHudScaleSettings.getScale();
        int guiW = mc.getWindow().getGuiScaledWidth();
        int guiH = mc.getWindow().getGuiScaledHeight();
        for (IHudComponent component : components) {
            if (resultsActive && !(component instanceof SessionResultsHud) && !(component instanceof WatermarkHud)) {
                continue;
            }
            if (preRaceProcedure && (component instanceof LiveSectorTrackerHud
                    || component instanceof PilotLiveStatusHud)) {
                continue;
            }
            if (!component.isVisible()) continue;

            // SessionResultsHud dessine un écran plein format (fond, bordures et panneaux).
            // Le mettre à l'échelle autour d'un point d'ancrage découpe son fond et
            // déplace ses ornements hors des limites de la fenêtre. Sa mise en page
            // doit toujours rester dans les coordonnées réelles du viewport.
            if (component instanceof SessionResultsHud) {
                ms.pushPose();
                component.render(ms, mc, font, partialTicks);
                ms.popPose();
                continue;
            }

            // Coordonnées des ancrages dans l'espace GUI d'origine.
            // Haut gauche : session badge et timing tower.
            // Haut centre : drapeaux, procédure et Race Direction.
            // Droite centre : pitlane.
            // Haut droite : suivi chronométrique des secteurs.
            // Bas centre : carte de suivi du pilote.
            // Bas droite : watermark (le speedometer a son propre événement).
            float anchorX = 0f;
            float anchorY = 0f;
            if (component instanceof FlagBannerHud || component instanceof ProcedureBannerHud
                    || component instanceof RaceDirectionBannerHud) {
                anchorX = guiW / 2f;
            } else if (component instanceof PitlaneProcedureHud) {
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
            ms.translate(anchorX * (1f - hudScale), anchorY * (1f - hudScale), 0f);
            ms.scale(hudScale, hudScale, 1f);
            component.render(ms, mc, font, partialTicks);
            ms.popPose();
        }
    }
}