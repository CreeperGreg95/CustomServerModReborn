package com.creepergreg.mmcustomservermod.motogp.logic;

import com.creepergreg.mmcustomservermod.motogp.tileentity.TrackLightTileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.tileentity.TileEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class RaceStartLightingManager {

    private static final List<BlockPos> registeredStartLights = new ArrayList<>();
    private static int randomHoldTimeSec = 4; // Temps d'attente fixe calculé pour le départ
    private static boolean lightsAreOn = false;

    public static void registerLight(BlockPos pos) {
        if (!registeredStartLights.contains(pos)) {
            registeredStartLights.add(pos);
        }
    }

    public static void unregisterLight(BlockPos pos) {
        registeredStartLights.remove(pos);
    }

    /**
     * Appelée au début de la phase START_SEQUENCE pour définir un temps d'attente aléatoire (entre 3 et 5 secondes)
     */
    public static void initStartSequence() {
        Random rand = new Random();
        // Aléatoire entre 3 et 5 secondes (3, 4 ou 5)
        randomHoldTimeSec = 3 + rand.nextInt(3);
        lightsAreOn = true;
    }

    /**
     * Gère l'affichage des feux pendant la phase START_SEQUENCE
     */
    public static void updateStartSequence(World world, int timeRemainingSec) {
        TrackLightTileEntity.LightState targetState;

        // Si le temps restant est supérieur au délai aléatoire, les feux sont allumés (FIXES)
        // Dès que le temps atteint 0 (ou passe sous le seuil), c'est l'extinction (LIGHTS OUT)
        if (timeRemainingSec > 0) {
            targetState = TrackLightTileEntity.LightState.RED_FIXED; // Tous les feux rouges allumés d'un bloc
        } else {
            targetState = TrackLightTileEntity.LightState.OFF; // EXTINCTION DES FEUX !
            lightsAreOn = false;
        }

        // Applique l'état à tous les feux enregistrés sur la grille
        for (BlockPos pos : registeredStartLights) {
            TileEntity te = world.getBlockEntity(pos);
            if (te instanceof TrackLightTileEntity) {
                ((TrackLightTileEntity) te).setCurrentState(targetState);
            }
        }
    }

    public static void turnOffAllLights(World world) {
        for (BlockPos pos : registeredStartLights) {
            TileEntity te = world.getBlockEntity(pos);
            if (te instanceof TrackLightTileEntity) {
                ((TrackLightTileEntity) te).setCurrentState(TrackLightTileEntity.LightState.OFF);
            }
        }
        lightsAreOn = false;
    }
}