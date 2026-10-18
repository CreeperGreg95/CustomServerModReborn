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

        for (IHudComponent component : components) {
            if (resultsActive && !(component instanceof SessionResultsHud) && !(component instanceof WatermarkHud)) {
                continue;
            }

            if (component.isVisible()) {
                component.render(ms, mc, font, partialTicks);
            }
        }
    }
}