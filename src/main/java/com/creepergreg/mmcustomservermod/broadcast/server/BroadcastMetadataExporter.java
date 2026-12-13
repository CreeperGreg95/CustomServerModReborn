package com.creepergreg.mmcustomservermod.broadcast.server;

import com.creepergreg.mmcustomservermod.broadcast.tileentity.CameraTileEntity;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.server.MinecraftServer;
import org.apache.logging.log4j.LogManager;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

/** Local, versioned camera discovery for a future web consumer. No network or video encoding. */
public final class BroadcastMetadataExporter {
    private static final AtomicBoolean BUSY = new AtomicBoolean();
    private BroadcastMetadataExporter() {}
    public static void publish(MinecraftServer server, Map<String, Set<CameraTileEntity>> circuits, Map<String,String> liveIds) {
        if(server == null || !BUSY.compareAndSet(false,true)) return;
        JsonObject payload = new JsonObject();
        payload.addProperty("schema_version",1);
        payload.addProperty("generated_at",System.currentTimeMillis());
        payload.addProperty("expires_at",System.currentTimeMillis()+15000L);
        payload.addProperty("video_available",false);
        JsonArray list = new JsonArray();
        for(Map.Entry<String,Set<CameraTileEntity>> entry : circuits.entrySet()) {
            JsonObject circuit = new JsonObject(); circuit.addProperty("id",entry.getKey());
            circuit.addProperty("live_camera_id",liveIds.getOrDefault(entry.getKey(),""));
            JsonArray cameras = new JsonArray();
            for(CameraTileEntity cam : entry.getValue()) {
                if(cam.isRemoved() || cam.getLevel() == null) continue;
                JsonObject item = new JsonObject();
                item.addProperty("id",cam.getCameraId());
                item.addProperty("dimension",cam.getLevel().dimension().location().toString());
                item.addProperty("x",cam.getBlockPos().getX()); item.addProperty("y",cam.getBlockPos().getY()); item.addProperty("z",cam.getBlockPos().getZ());
                item.addProperty("yaw",cam.getDefaultYaw()); item.addProperty("pitch",cam.getDefaultPitch());
                item.addProperty("target_entity_id",cam.getTargetEntityId()); cameras.add(item);
            }
            circuit.add("cameras",cameras); list.add(circuit);
        }
        payload.add("circuits",list);
        byte[] bytes = payload.toString().getBytes(StandardCharsets.UTF_8);
        Path output = server.getFile("csm-broadcast.json").toPath();
        CompletableFuture.runAsync(() -> {
            try {
                Path temp = output.resolveSibling(output.getFileName()+".tmp");
                Files.write(temp,bytes);
                try { Files.move(temp,output,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE); }
                catch(java.nio.file.AtomicMoveNotSupportedException ignored) { Files.move(temp,output,StandardCopyOption.REPLACE_EXISTING); }
            } catch(Exception e) { LogManager.getLogger().warn("[CSM Broadcast] Export local impossible : {}", e.getClass().getSimpleName()); }
            finally { BUSY.set(false); }
        });
    }
}
