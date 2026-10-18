package com.creepergreg.mmcustomservermod.motogp.logic;

import com.creepergreg.mmcustomservermod.motogp.tileentity.TrackLightTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.Random;

public class RaceStartLightingManager {

    private static final Set<BlockPos> registeredStartLights = new HashSet<>();
    private static final Random RAND = new Random();

    // Séquence : 5 secondes d'allumage progressif + Hold aléatoire entre 2 et 5 secondes
    private static int startSequenceTickCounter = 0;
    private static int randomHoldTicks = 60; // 3 secondes par défaut en ticks (20 t/s)
    private static boolean sequenceRunning = false;

    public static void registerLight(BlockPos pos) {
        registeredStartLights.add(pos.immutable());
    }

    public static void unregisterLight(BlockPos pos) {
        registeredStartLights.remove(pos);
    }

    /**
     * Initialise la séquence de départ MotoGP officielle
     */
    public static void initStartSequence() {
        startSequenceTickCounter = 0;
        // Hold aléatoire de 2 à 5 secondes inclus.
        randomHoldTicks = 40 + RAND.nextInt(61);
        sequenceRunning = true;
    }

    /**
     * À appeler chaque tick serveur (ou via la boucle de phase de course).
     * @return true tant que la procédure tourne, false dès que les feux s'éteignent (DÉPART !)
     */
    public static boolean tickStartSequence(World world) {
        if (!sequenceRunning) return false;

        // 1 seconde = 20 ticks
        TrackLightTileEntity.LightState state;

        if (startSequenceTickCounter < 20) {
            state = TrackLightTileEntity.LightState.START_1;
        } else if (startSequenceTickCounter < 40) {
            state = TrackLightTileEntity.LightState.START_2;
        } else if (startSequenceTickCounter < 60) {
            state = TrackLightTileEntity.LightState.START_3;
        } else if (startSequenceTickCounter < 80) {
            state = TrackLightTileEntity.LightState.START_4;
        } else if (startSequenceTickCounter < 100 + randomHoldTicks) {
            // Tous les feux sont allumés (START_5) pendant le Hold Time
            state = TrackLightTileEntity.LightState.START_5;
        } else {
            // LIGHTS OUT ! Extinction complète = DEPART !
            turnOffAllLights(world);
            sequenceRunning = false;
            return false;
        }

        applyStateToAll(world, state);
        startSequenceTickCounter++;
        return true;
    }

    /**
     * Alternative compatible avec un décompte en secondes (si appelé via timeRemainingSec)
     */
    public static void updateStartSequence(World world, int elapsedSec) {
        TrackLightTileEntity.LightState targetState;

        switch (elapsedSec) {
            case 1: targetState = TrackLightTileEntity.LightState.START_1; break;
            case 2: targetState = TrackLightTileEntity.LightState.START_2; break;
            case 3: targetState = TrackLightTileEntity.LightState.START_3; break;
            case 4: targetState = TrackLightTileEntity.LightState.START_4; break;
            case 5:
            default:
                targetState = TrackLightTileEntity.LightState.START_5;
                break;
        }

        applyStateToAll(world, targetState);
    }

    public static void applyStateToAll(World world, TrackLightTileEntity.LightState state) {
        if (world == null || world.isClientSide) return;
        Iterator<BlockPos> it = registeredStartLights.iterator();
        while (it.hasNext()) {
            BlockPos pos = it.next();
            if (world.isLoaded(pos)) {
                TileEntity te = world.getBlockEntity(pos);
                if (te instanceof TrackLightTileEntity) {
                    ((TrackLightTileEntity) te).setCurrentState(state);
                } else {
                    it.remove(); // Ancien bloc détruit/remplacé
                }
            }
        }
    }

    public static void turnOffAllLights(World world) {
        applyStateToAll(world, TrackLightTileEntity.LightState.OFF);
        sequenceRunning = false;
    }

    public static boolean isSequenceRunning() {
        return sequenceRunning;
    }
}