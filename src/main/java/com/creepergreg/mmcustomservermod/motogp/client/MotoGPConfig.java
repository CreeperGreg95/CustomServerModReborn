package com.creepergreg.mmcustomservermod.motogp.client;

import net.minecraft.network.PacketBuffer;

public class MotoGPConfig {
    public boolean active = true;
    public String category = "MotoGP";
    public String gpName = "#BritishGP";
    public String session = "RAC";
    public int laps = 20;
    public int sessionSeconds = 3600;
    public int startsInSeconds = 0;
    public String fullName = "RED BULL GRAND PRIX OF SAN MARINO";

    // --- ENCODER POUR LE RÉSEAU ---
    public void encode(PacketBuffer buf) {
        buf.writeBoolean(active);
        buf.writeUtf(category);
        buf.writeUtf(gpName);
        buf.writeUtf(session);
        buf.writeInt(laps);
        buf.writeInt(sessionSeconds);
        buf.writeInt(startsInSeconds);
        buf.writeUtf(fullName);
    }

    // --- DECODER POUR LE RÉSEAU ---
    public static MotoGPConfig decode(PacketBuffer buf) {
        MotoGPConfig config = new MotoGPConfig();
        config.active = buf.readBoolean();
        config.category = buf.readUtf(32767);
        config.gpName = buf.readUtf(32767);
        config.session = buf.readUtf(32767);
        config.laps = buf.readInt();
        config.sessionSeconds = buf.readInt();
        config.startsInSeconds = buf.readInt();
        config.fullName = buf.readUtf(32767);
        return config;
    }
}