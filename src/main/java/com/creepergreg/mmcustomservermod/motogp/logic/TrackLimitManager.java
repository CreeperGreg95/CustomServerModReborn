package com.creepergreg.mmcustomservermod.motogp.logic;

import net.minecraft.entity.player.ServerPlayerEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TrackLimitManager {
    // 5 secondes de délai minimum entre 2 enregistrements pour éviter les déclenchements multiples sur la même sortie
    private static final long COOLDOWN_TICKS = 5L * 20L;
    private static final Map<UUID, Long> lastWarningTick = new HashMap<>();

    public static void onPlayerTriggerTrackLimit(ServerPlayerEntity player) {
        if (player == null || player.level == null) return;

        UUID id = player.getUUID();
        long now = player.level.getGameTime();
        if (lastWarningTick.getOrDefault(id, 0L) + COOLDOWN_TICKS > now) return;

        lastWarningTick.put(id, now);
        PenaltyManager.addWarning(player);
    }

    public static void resetAll() {
        lastWarningTick.clear();
    }
}