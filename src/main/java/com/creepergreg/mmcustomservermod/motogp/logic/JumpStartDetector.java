package com.creepergreg.mmcustomservermod.motogp.logic;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.vector.Vector3d;
import java.util.*;

/** Server-side jump-start heuristic. First observation arms the rider; >0.75 blocks displacement before lights-out triggers a penalty. */
public final class JumpStartDetector {
    private JumpStartDetector() {}
    private static final Map<UUID, Vector3d> positions = new HashMap<>();
    private static final Set<UUID> penalized = new HashSet<>();
    private static boolean active;
    public static void arm() { positions.clear(); penalized.clear(); active = true; }
    public static void stop() { active = false; positions.clear(); penalized.clear(); }
    public static void tick(MinecraftServer server) {
        if (!active || server == null) return;
        for (ServerPlayerEntity p : server.getPlayerList().getPlayers()) {
            if (!GPManager.isParticipant(p.getUUID())) continue;
            Entity vehicle = p.getVehicle();
            Entity target = vehicle != null ? vehicle : p;
            UUID id = p.getUUID();
            Vector3d here = target.position();
            Vector3d previous = positions.putIfAbsent(id, here);
            if (previous == null || penalized.contains(id)) continue;
            // Use horizontal displacement only. A small tolerance avoids stationary jitter.
            double dx = here.x - previous.x, dz = here.z - previous.z;
            if (dx * dx + dz * dz > 0.75 * 0.75) {
                penalized.add(id);
                PenaltyManager.applyJumpStart(p);
            }
        }
    }
}
