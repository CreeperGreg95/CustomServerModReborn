package com.creepergreg.mmcustomservermod.motogp.logic;

import com.creepergreg.mmcustomservermod.motogp.tileentity.TrackLightTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Random;
import java.util.Set;

public class RaceStartLightingManager {

    private static final Set<BlockPos> registeredStartLights = new HashSet<>();
    private static final Random RAND = new Random();

    // Séquence : 5 secondes d'allumage progressif + Hold aléatoire entre 2 et 5 secondes (temps réel)
    private static long elapsedMs = 0L;
    private static long lastAnchorNano = 0L;
    private static long randomHoldMs = 3000L;
    private static boolean sequenceRunning = false;
    private static boolean paused = false;

    public static void registerLight(BlockPos pos) {
        registeredStartLights.add(pos.immutable());
    }

    public static void unregisterLight(BlockPos pos) {
        registeredStartLights.remove(pos);
    }

    /**
     * Initialise la séquence de départ MotoGP officielle (basée sur l'heure serveur)
     */
    public static void initStartSequence() {
        elapsedMs = 0L;
        lastAnchorNano = System.nanoTime();
        // Hold aléatoire de 2.000s à 5.000s inclus
        randomHoldMs = 2000L + RAND.nextInt(3001);
        sequenceRunning = true;
        paused = false;
    }

    /**
     * Met en pause la séquence des feux (ex: /gp pause)
     */
    public static void pauseSequence() {
        if (!sequenceRunning || paused) return;
        elapsedMs += Math.max(0L, (System.nanoTime() - lastAnchorNano) / 1_000_000L);
        paused = true;
    }

    /**
     * À appeler chaque tick serveur (ou via la boucle de phase de course).
     * @return true tant que la procédure tourne, false dès que les feux s'éteignent (DÉPART !)
     */
    public static boolean tickStartSequence(World world) {
        if (!sequenceRunning) return false;

        long nowNano = System.nanoTime();
        if (paused) {
            lastAnchorNano = nowNano;
            paused = false;
        }

        long currentElapsedMs = elapsedMs + Math.max(0L, (nowNano - lastAnchorNano) / 1_000_000L);
        TrackLightTileEntity.LightState state;

        if (currentElapsedMs < 1000L) {
            state = TrackLightTileEntity.LightState.START_1;
        } else if (currentElapsedMs < 2000L) {
            state = TrackLightTileEntity.LightState.START_2;
        } else if (currentElapsedMs < 3000L) {
            state = TrackLightTileEntity.LightState.START_3;
        } else if (currentElapsedMs < 4000L) {
            state = TrackLightTileEntity.LightState.START_4;
        } else if (currentElapsedMs < 5000L + randomHoldMs) {
            // Tous les feux sont allumés (START_5) pendant le Hold Time
            state = TrackLightTileEntity.LightState.START_5;
        } else {
            // LIGHTS OUT ! Extinction complète = DEPART !
            turnOffAllLights(world);
            return false;
        }

        applyStateToAll(world, state);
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
        paused = false;
        elapsedMs = 0L;
    }

    public static boolean isSequenceRunning() {
        return sequenceRunning;
    }
}