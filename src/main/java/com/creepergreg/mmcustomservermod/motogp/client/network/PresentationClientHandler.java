package com.creepergreg.mmcustomservermod.motogp.client.network;
import com.creepergreg.mmcustomservermod.motogp.network.PacketPresentationState;
import com.creepergreg.mmcustomservermod.motogp.hud.tower.TimingTowerHud;
import com.creepergreg.mmcustomservermod.motogp.hud.results.SessionResultsHud;
import com.creepergreg.mmcustomservermod.motogp.hud.common.PilotIdentityHud;
public final class PresentationClientHandler {
    public static void apply(PacketPresentationState state) {
        com.creepergreg.mmcustomservermod.broadcast.client.BroadcastEndScreenManager.synchronizeStop(
                state.broadcastEndedAt, state.broadcastEndElapsed);
        if(state.towerMode==1) TimingTowerHud.showTower(state.remaining);
        else if(state.towerMode==0) TimingTowerHud.hideTower();
        else TimingTowerHud.automatic(state.remaining);
        SessionResultsHud.synchronize(state.results && com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData.hudVisible, state.resultsElapsed);
        PilotIdentityHud.setColours(state.colours);
    }
}
