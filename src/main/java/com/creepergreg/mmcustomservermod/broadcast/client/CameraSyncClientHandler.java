package com.creepergreg.mmcustomservermod.broadcast.client;
import com.creepergreg.mmcustomservermod.broadcast.network.PacketSyncCircuitCameras;
import java.util.List;
import java.util.ArrayList;
public final class CameraSyncClientHandler {
    public static void apply(PacketSyncCircuitCameras msg) {
        List<CameraRenderManager.ClientCameraData> existing = CameraRenderManager.CIRCUIT_CAMERAS.get(msg.circuitId);
        List<CameraRenderManager.ClientCameraData> updated = new ArrayList<>(msg.entries.size());

        for (PacketSyncCircuitCameras.CameraSyncEntry e : msg.entries) {
            float yaw = e.defaultYaw;
            float pitch = e.defaultPitch;

            // Conserve l'angle actuel interpolé pour éviter un saut brutal de caméra à chaque synchro
            if (existing != null) {
                for (CameraRenderManager.ClientCameraData old : existing) {
                    if (old.cameraId.equals(e.cameraId)) {
                        yaw = old.currentYaw;
                        pitch = old.currentPitch;
                        break;
                    }
                }
            }

            updated.add(new CameraRenderManager.ClientCameraData(
                    e.cameraId, e.x, e.y, e.z, e.isLiveRegie, e.targetEntityId, e.interestScore, yaw, pitch
            ));
        }
        CameraRenderManager.CIRCUIT_CAMERAS.put(msg.circuitId, updated);
    }
}
