package com.creepergreg.mmcustomservermod.motogp.logic;

import com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData;
import com.creepergreg.mmcustomservermod.motogp.network.PacketTriggerProtocol;
import com.creepergreg.mmcustomservermod.network.ModNetwork;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.network.PacketDistributor;

public class RaceSessionManager {
    private static int activeTimer = -1;
    private static int tickCounter = 0;

    public static void startProtocol(int seconds, String session) {
        activeTimer = seconds;
        // Envoie le paquet à tous les joueurs pour afficher le widget immédiatement
        ModNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new PacketTriggerProtocol(seconds, session));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && activeTimer > 0) {
            tickCounter++;
            if (tickCounter >= 20) { // 20 ticks = 1 seconde
                tickCounter = 0;
                activeTimer--;

                // Met à jour la donnée globale pour la synchronisation
                ClientRaceData.timeRemainingSec = activeTimer;

                if (activeTimer <= 0) {
                    activeTimer = -1;
                    // Fin du décompte : Passage au tour de chauffe ou ouverture de piste
                }
            }
        }
    }
}