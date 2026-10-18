package com.creepergreg.mmcustomservermod.motogp.logic;

import com.creepergreg.mmcustomservermod.motogp.network.PacketTriggerProtocol;
import com.creepergreg.mmcustomservermod.network.ModNetwork;
import net.minecraftforge.fml.network.PacketDistributor;

public class RaceSessionManager {

    /**
     * Lance le protocole d'affichage TV de début de séance pour tous les joueurs
     */
    public static void startProtocol(int seconds, String session) {
        ModNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new PacketTriggerProtocol(seconds, session));
    }

    /**
     * Lance une séance chronométrée officielle (FP1, PR, FP2, Q1, Q2, WUP)
     * @param sessionType Nom officiel de la séance
     * @param waitBeforeOpenSec Temps avant l'ouverture de la pitlane (ex: 15s ou 30s)
     * @param durationMinutes Durée de la séance en minutes (ex: 15 pour Q1/Q2, 45 pour FP1)
     */
    public static void startTimedSession(String sessionType, int waitBeforeOpenSec, int durationMinutes) {
        GPManager.setSession(sessionType.toUpperCase());
        int durationSec = Math.max(60, durationMinutes * 60);
        RaceStateManager.INSTANCE.startTimedSession(waitBeforeOpenSec, durationSec);
    }

    /**
     * Lance un Grand Prix ou une Sprint Race
     */
    public static void startRaceSession(String sessionType, int totalLaps, boolean fullProcedure) {
        GPManager.setSession(sessionType.toUpperCase());
        if (fullProcedure) {
            // Procédure TV complète : Reconnaissance ➔ Grille ➔ Warm-up ➔ Départ
            RaceStateManager.INSTANCE.startPlanning(
                    GPManager.getCurrentCategory(),
                    GPManager.getCurrentHashtag(),
                    totalLaps,
                    60, // 60s pour la sortie des stands
                    60  // 60s sur la grille
            );
        } else {
            // Départ direct (pour tests ou courses rapides)
            RaceStateManager.INSTANCE.startDirectRace(totalLaps, sessionType);
        }
    }
}