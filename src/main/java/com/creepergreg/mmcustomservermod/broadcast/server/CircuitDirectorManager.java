package com.creepergreg.mmcustomservermod.broadcast.server;

import com.creepergreg.mmcustomservermod.broadcast.BroadcastRegistries;
import com.creepergreg.mmcustomservermod.broadcast.network.BroadcastNetwork;
import com.creepergreg.mmcustomservermod.broadcast.network.PacketSyncCircuitCameras;
import com.creepergreg.mmcustomservermod.broadcast.tileentity.CameraTileEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.item.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.server.FMLServerStoppingEvent;
import net.minecraftforge.fml.network.PacketDistributor;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = "minecraftmodde")
public class CircuitDirectorManager {

    public static boolean trackAllLiving = false;

    private static final Map<String, Set<CameraTileEntity>> CAMERAS_BY_CIRCUIT = new ConcurrentHashMap<>();
    private static final Map<String, DirectorState> DIRECTOR_STATES = new ConcurrentHashMap<>();
    private static int tickCounter = 0;

    private static final long MIN_SHOT_MS = 2500L;
    private static final long MAX_SHOT_MS = 7000L;
    private static final long COOLDOWN_MS = 12000L;

    private static class DirectorState {
        String liveCameraId = "";
        long liveStartMs = 0L;
        final Map<String, Long> recentCameras = new HashMap<>();
        final Map<Integer, Long> recentDrivers = new HashMap<>();
    }

    public static void registerCamera(CameraTileEntity cam) {
        if (!BroadcastRegistries.LIVE_SCREENS_ENABLED) return;
        if (cam.getCircuitId() == null || cam.getCircuitId().isEmpty()) return;
        CAMERAS_BY_CIRCUIT.computeIfAbsent(cam.getCircuitId(), k -> ConcurrentHashMap.newKeySet()).add(cam);
    }

    public static void unregisterCamera(CameraTileEntity cam) {
        for (Map.Entry<String, Set<CameraTileEntity>> entry : CAMERAS_BY_CIRCUIT.entrySet()) {
            if (entry.getValue().remove(cam) && entry.getValue().isEmpty()) {
                DIRECTOR_STATES.remove(entry.getKey());
                // Envoi immédiat d'un paquet vide : l'écran bascule aussitôt en Hors Ligne
                BroadcastNetwork.INSTANCE.send(
                        PacketDistributor.ALL.noArg(),
                        new PacketSyncCircuitCameras(entry.getKey(), Collections.emptyList())
                );
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(FMLServerStoppingEvent event) {
        CAMERAS_BY_CIRCUIT.clear();
        DIRECTOR_STATES.clear();
        tickCounter = 0;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (!BroadcastRegistries.LIVE_SCREENS_ENABLED) return;
        if (event.phase != TickEvent.Phase.END) return;
        if (++tickCounter % 4 != 0) return;

        if (tickCounter % 100 == 0) {
            Map<String,String> liveIds = new HashMap<>();
            DIRECTOR_STATES.forEach((id,state) -> liveIds.put(id,state.liveCameraId));
            BroadcastMetadataExporter.publish(net.minecraftforge.fml.server.ServerLifecycleHooks.getCurrentServer(), CAMERAS_BY_CIRCUIT, liveIds);
        }
        long now = System.currentTimeMillis();

        for (Map.Entry<String, Set<CameraTileEntity>> entry : CAMERAS_BY_CIRCUIT.entrySet()) {
            String circuitId = entry.getKey();
            Set<CameraTileEntity> cameras = entry.getValue();

            if (cameras.isEmpty()) {
                if (DIRECTOR_STATES.containsKey(circuitId)) {
                    DIRECTOR_STATES.remove(circuitId);
                    BroadcastNetwork.INSTANCE.send(
                            PacketDistributor.ALL.noArg(),
                            new PacketSyncCircuitCameras(circuitId, Collections.emptyList())
                    );
                }
                continue;
            }

            DirectorState state = DIRECTOR_STATES.computeIfAbsent(circuitId, k -> new DirectorState());
            state.recentCameras.entrySet().removeIf(e -> now - e.getValue() > COOLDOWN_MS);
            state.recentDrivers.entrySet().removeIf(e -> now - e.getValue() > COOLDOWN_MS);

            World world = null;
            Map<String, Integer> camScores = new HashMap<>();

            for (CameraTileEntity cam : cameras) {
                if (cam.isRemoved() || cam.getLevel() == null) continue;
                world = cam.getLevel();

                BlockPos pos = cam.getBlockPos();
                double r = cam.getDetectionRadius();
                List<LivingEntity> nearbyTargets = world.getEntitiesOfClass(
                        trackAllLiving ? LivingEntity.class : PlayerEntity.class,
                        new AxisAlignedBB(pos).inflate(r),
                        e -> !e.isSpectator() && !(e instanceof ArmorStandEntity)
                                && (trackAllLiving || com.creepergreg.mmcustomservermod.motogp.logic.GPManager.isParticipant(e.getUUID()))
                );

                Entity chosenTarget = selectTargetForCamera(cam, nearbyTargets);
                int targetId = chosenTarget != null ? chosenTarget.getId() : -1;
                cam.setTargetEntityId(targetId);

                int score = 0;
                boolean battle = false;

                if (chosenTarget != null) {
                    score += 50;

                    if (nearbyTargets.size() >= 2) {
                        for (int i = 0; i < nearbyTargets.size(); i++) {
                            for (int j = i + 1; j < nearbyTargets.size(); j++) {
                                if (nearbyTargets.get(i).distanceToSqr(nearbyTargets.get(j)) <= 196.0D) {
                                    battle = true;
                                    break;
                                }
                            }
                            if (battle) break;
                        }
                    }

                    if (battle) {
                        score += 120;
                    } else if (state.recentDrivers.containsKey(targetId)) {
                        score -= 60;
                    }

                    if (state.recentCameras.containsKey(cam.getCameraId()) && !cam.getCameraId().equals(state.liveCameraId)) {
                        score -= 80;
                    }
                }

                camScores.put(cam.getCameraId(), score);
            }

            if (world == null) continue;

            updateLiveCamera(cameras, state, camScores, now);

            List<PacketSyncCircuitCameras.CameraSyncEntry> syncList = new ArrayList<>();
            for (CameraTileEntity cam : cameras) {
                if (cam.isRemoved()) continue;
                BlockPos p = cam.getBlockPos();
                syncList.add(new PacketSyncCircuitCameras.CameraSyncEntry(
                        cam.getCameraId(),
                        p.getX() + 0.5D,
                        p.getY() + 1.05D,
                        p.getZ() + 0.5D,
                        cam.getCameraId().equals(state.liveCameraId),
                        cam.getTargetEntityId(),
                        camScores.getOrDefault(cam.getCameraId(), 0),
                        cam.getDefaultYaw(),
                        cam.getDefaultPitch()
                ));
            }

            BroadcastNetwork.INSTANCE.send(
                    PacketDistributor.DIMENSION.with(world::dimension),
                    new PacketSyncCircuitCameras(circuitId, syncList)
            );
        }
    }

    private static Entity selectTargetForCamera(CameraTileEntity cam, List<LivingEntity> targets) {
        if (targets.isEmpty()) return null;

        int currentId = cam.getTargetEntityId();
        if (currentId != -1 && cam.getLevel() != null) {
            Entity existing = cam.getLevel().getEntity(currentId);
            if (existing != null && existing.isAlive()) {
                double maxLockSqr = Math.pow(cam.getDetectionRadius() * 0.80D, 2);
                if (existing.distanceToSqr(cam.getBlockPos().getX() + 0.5, cam.getBlockPos().getY() + 0.5, cam.getBlockPos().getZ() + 0.5) <= maxLockSqr) {
                    return resolveRootVehicle(existing);
                }
            }
        }

        LivingEntity closest = null;
        double bestDist = Double.MAX_VALUE;
        BlockPos pos = cam.getBlockPos();
        for (LivingEntity e : targets) {
            double d = e.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            if (d < bestDist) {
                bestDist = d;
                closest = e;
            }
        }

        if (closest == null) return null;
        return resolveRootVehicle(closest);
    }

    private static Entity resolveRootVehicle(Entity entity) {
        Entity root = entity;
        while (root.getVehicle() != null) {
            root = root.getVehicle();
        }
        return root;
    }

    private static void updateLiveCamera(Set<CameraTileEntity> cameras, DirectorState state,
                                         Map<String, Integer> scores, long now) {
        CameraTileEntity currentLive = null;
        for (CameraTileEntity c : cameras) {
            if (c.getCameraId().equals(state.liveCameraId)) {
                currentLive = c;
                break;
            }
        }

        long elapsed = now - state.liveStartMs;
        boolean currentHasTarget = currentLive != null && currentLive.getTargetEntityId() != -1;

        if (currentHasTarget && elapsed < MIN_SHOT_MS) {
            return;
        }

        CameraTileEntity best = null;
        int bestScore = Integer.MIN_VALUE;
        for (CameraTileEntity c : cameras) {
            if (c.getTargetEntityId() == -1) continue;
            int sc = scores.getOrDefault(c.getCameraId(), 0);
            if (c.getCameraId().equals(state.liveCameraId) && elapsed >= MAX_SHOT_MS) {
                sc -= 180;
            }
            if (sc > bestScore) {
                bestScore = sc;
                best = c;
            }
        }

        if (best != null && !best.getCameraId().equals(state.liveCameraId)) {
            if (currentLive != null) {
                state.recentCameras.put(currentLive.getCameraId(), now);
                if (currentLive.getTargetEntityId() != -1) {
                    state.recentDrivers.put(currentLive.getTargetEntityId(), now);
                }
            }
            state.liveCameraId = best.getCameraId();
            state.liveStartMs = now;
        }
    }
}