package com.creepergreg.mmcustomservermod.client;

import net.minecraft.network.PacketBuffer;

public class MotoGPConfig {
    public String category = "motogp";     // motogp, moto2, moto3
    public String gpName = "#SanMarinoGP";
    public String session = "PR";           // FP1, PR, FP2, Q1, Q2, WUP, SPR, RAC
    public int laps = 27;                  // Si RAC ou SPR
    public int sessionSeconds = 3600;       // Ex: 60 minutes = 3600s
    public int startsInSeconds = 10;        // Compte à rebours avant départ (0 si désactivé)
    public boolean active = true;

    public void encode(PacketBuffer buf) {
        buf.writeUtf(category);
        buf.writeUtf(gpName);
        buf.writeUtf(session);
        buf.writeInt(laps);
        buf.writeInt(sessionSeconds);
        buf.writeInt(startsInSeconds);
        buf.writeBoolean(active);
    }

    public static MotoGPConfig decode(PacketBuffer buf) {
        MotoGPConfig cfg = new MotoGPConfig();
        cfg.category = buf.readUtf(32767);
        cfg.gpName = buf.readUtf(32767);
        cfg.session = buf.readUtf(32767);
        cfg.laps = buf.readInt();
        cfg.sessionSeconds = buf.readInt();
        cfg.startsInSeconds = buf.readInt();
        cfg.active = buf.readBoolean();
        return cfg;
    }
}