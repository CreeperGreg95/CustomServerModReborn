package com.creepergreg.mmcustomservermod.motogp.network;

import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public class PacketPilotStatuses {

    private final Map<String, String> statuses;

    public PacketPilotStatuses(Map<String, String> statuses) {
        this.statuses = statuses;
    }

    // ── Encodage (côté serveur) ─────────────────────────────────────────────
    public static void encode(PacketPilotStatuses msg, PacketBuffer buf) {
        buf.writeInt(msg.statuses.size());
        for (Map.Entry<String, String> entry : msg.statuses.entrySet()) {
            buf.writeUtf(entry.getKey(),   64); // nom joueur max 64 chars
            buf.writeUtf(entry.getValue(), 16); // statut  max 16 chars
        }
    }

    // ── Décodage (côté client) ──────────────────────────────────────────────
    public static PacketPilotStatuses decode(PacketBuffer buf) {
        int size = buf.readInt();
        Map<String, String> map = new HashMap<>(size);
        for (int i = 0; i < size; i++) {
            String name   = buf.readUtf(64);
            String status = buf.readUtf(16);
            map.put(name, status);
        }
        return new PacketPilotStatuses(map);
    }

    // ── Handler (s'exécute sur le thread principal client) ──────────────────
    public static void handle(PacketPilotStatuses msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ClientRaceData.pilotStatuses.clear();
            ClientRaceData.pilotStatuses.putAll(msg.statuses);
        });
        ctx.get().setPacketHandled(true);
    }
}