package com.creepergreg.mmcustomservermod.motogp.client.network;

import com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData;
import com.creepergreg.mmcustomservermod.motogp.network.PacketSyncRaceState;
import com.creepergreg.mmcustomservermod.motogp.hud.tower.TimingTowerHud;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class MotoGPSyncPacketClientHandler {
    private MotoGPSyncPacketClientHandler() {}
    public static void apply(PacketSyncRaceState msg) {
        if (ClientRaceData.phase != com.creepergreg.mmcustomservermod.motogp.logic.RacePhase.IDLE
                && msg.phase == com.creepergreg.mmcustomservermod.motogp.logic.RacePhase.IDLE) {
            com.creepergreg.mmcustomservermod.broadcast.client.BroadcastEndScreenManager.start(
                    ClientRaceData.gpName, System.currentTimeMillis());
        } else if (ClientRaceData.phase == com.creepergreg.mmcustomservermod.motogp.logic.RacePhase.IDLE
                && msg.phase != com.creepergreg.mmcustomservermod.motogp.logic.RacePhase.IDLE
                && msg.phase != com.creepergreg.mmcustomservermod.motogp.logic.RacePhase.FINISH) {
            com.creepergreg.mmcustomservermod.broadcast.client.BroadcastEndScreenManager.clear(msg.gpName);
        }
        ClientRaceData.update(msg);
        if (msg.towerActive) {
            TimingTowerHud.showTower(0);
        }
    }
}
