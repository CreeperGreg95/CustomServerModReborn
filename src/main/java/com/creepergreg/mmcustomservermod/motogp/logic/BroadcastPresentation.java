package com.creepergreg.mmcustomservermod.motogp.logic;

import com.creepergreg.mmcustomservermod.motogp.network.PacketPresentationState;
import com.creepergreg.mmcustomservermod.network.ModNetwork;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraftforge.fml.network.PacketDistributor;
import java.util.HashMap;
import java.util.Map;

/** Server-authoritative presentation shared by viewers, including late arrivals. */
public final class BroadcastPresentation {
    private static long towerUntil = -2;
    private static boolean results;
    private static long broadcastEndedAt;
    private static long resultsSince;
    private static long automaticTowerAt;
    private static final Map<Integer, Integer> colours = new HashMap<>();
    private BroadcastPresentation() {}
    public static void tower(long milliseconds) {
        towerUntil = milliseconds < 0 ? -1 : milliseconds == 0 ? Long.MAX_VALUE : System.currentTimeMillis() + milliseconds;
        sync();
    }
    public static void results(boolean visible) { results = visible; resultsSince = System.currentTimeMillis(); sync(); }
    public static void endBroadcast() {
        results = false;
        resultsSince = System.currentTimeMillis();
        towerUntil = -1;
        automaticTowerAt = 0;
        broadcastEndedAt = resultsSince;
        sync();
    }
    public static void resumeBroadcast() {
        if (broadcastEndedAt == 0) return;
        broadcastEndedAt = 0;
        sync();
    }

    public static void resetSession() { towerUntil = -2; automaticTowerAt = 0; results = false; sync(); }
    public static void raceStarted(long delay) { towerUntil = -2; automaticTowerAt = System.currentTimeMillis() + delay; sync(); }
    public static void colour(int number, int colour) { colours.put(number, 0xFF000000 | colour); sync(); }
    public static Map<Integer,Integer> colours() { return colours; }
    public static void reset() { towerUntil = -2; results = false; resultsSince = 0; automaticTowerAt = 0; broadcastEndedAt = 0; colours.clear(); }
    private static PacketPresentationState packet() {
        long remaining = towerUntil == Long.MAX_VALUE ? 0 : towerUntil - System.currentTimeMillis();
        int mode = towerUntil == -2 ? 2 : towerUntil > System.currentTimeMillis() ? 1 : 0;
        if (mode == 2) remaining = Math.max(0, automaticTowerAt - System.currentTimeMillis());
        long elapsed = Math.max(0, System.currentTimeMillis() - resultsSince);
        return new PacketPresentationState(mode, Math.max(0, remaining), results, elapsed, colours,
                broadcastEndedAt, broadcastEndedAt == 0 ? 0 : Math.max(0, System.currentTimeMillis() - broadcastEndedAt));
    }
    public static void sync() { ModNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), packet()); }
    public static void syncTo(ServerPlayerEntity player) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet());
    }
}
