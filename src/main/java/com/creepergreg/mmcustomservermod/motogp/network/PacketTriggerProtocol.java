package com.creepergreg.mmcustomservermod.motogp.network;

import com.creepergreg.mmcustomservermod.motogp.logic.RacePhase;
import com.creepergreg.mmcustomservermod.motogp.client.MotoGPHudOverlay;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class PacketTriggerProtocol {
    private final int durationSeconds;
    private final String sessionType;

    public PacketTriggerProtocol(int durationSeconds, String sessionType) {
        this.durationSeconds = durationSeconds;
        this.sessionType = sessionType;
    }

    public static void encode(PacketTriggerProtocol msg, PacketBuffer buf) {
        buf.writeInt(msg.durationSeconds);
        buf.writeUtf(msg.sessionType);
    }

    public static PacketTriggerProtocol decode(PacketBuffer buf) {
        return new PacketTriggerProtocol(buf.readInt(), buf.readUtf(32767));
    }

    public static void handle(PacketTriggerProtocol msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            // Côté Client : On initialise le timer et on force l'affichage du HUD
            ClientRaceData.timeRemainingSec = msg.durationSeconds;
            ClientRaceData.phase = RacePhase.WAITING_SIGHTING; // Active le widget de décompte
            MotoGPHudOverlay.trigger("MotoGP", "#BritishGP", msg.sessionType);
        });
        ctx.get().setPacketHandled(true);
    }
}