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
        ClientRaceData.update(msg);
        if (msg.towerActive) {
            TimingTowerHud.showTower(0);
        }
    }
}
