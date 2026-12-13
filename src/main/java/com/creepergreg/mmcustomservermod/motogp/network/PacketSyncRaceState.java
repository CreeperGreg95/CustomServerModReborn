package com.creepergreg.mmcustomservermod.motogp.network;

import com.creepergreg.mmcustomservermod.motogp.logic.RacePhase;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class PacketSyncRaceState {

    public String category;
    public String session;
    public String gpName;
    public RacePhase phase;
    public int totalLaps;
    public int lapsRemaining;
    public int timeRemainingSec;
    public int sessionDurationSec;
    public boolean isPaused;
    public boolean hudVisible;
    public int hudAnimationId;
    public boolean towerActive;
    public List<String> pilotNames;
    public Map<String, Integer> customNumbers;
    public String activeFlag;
    public int restartCountdownSec;
    public boolean startConfirmed;
    public Map<String, Integer> pilotWarnings;
    public Map<String, Integer> pilotLlps;

    public PacketSyncRaceState() {}

    public PacketSyncRaceState(String category, String session, String gpName, RacePhase phase,
                               int totalLaps, int lapsRemaining, int timeRemainingSec, int sessionDurationSec,
                               boolean isPaused, boolean hudVisible, int hudAnimationId,
                               boolean towerActive, List<String> pilotNames,
                               Map<String, Integer> customNumbers, String activeFlag, int restartCountdownSec) {
        this(category, session, gpName, phase, totalLaps, lapsRemaining, timeRemainingSec, sessionDurationSec,
                isPaused, hudVisible, hudAnimationId, towerActive, pilotNames, customNumbers,
                activeFlag, restartCountdownSec, false, null, null);
    }

    public PacketSyncRaceState(String category, String session, String gpName, RacePhase phase,
                               int totalLaps, int lapsRemaining, int timeRemainingSec, int sessionDurationSec,
                               boolean isPaused, boolean hudVisible, int hudAnimationId,
                               boolean towerActive, List<String> pilotNames,
                               Map<String, Integer> customNumbers, String activeFlag, int restartCountdownSec,
                               boolean startConfirmed, Map<String, Integer> pilotWarnings,
                               Map<String, Integer> pilotLlps) {
        this.category = (category != null) ? category : "MotoGP";
        this.session = (session != null) ? session : "";
        this.gpName = (gpName != null) ? gpName : "#MotoGP";
        this.phase = (phase != null) ? phase : RacePhase.IDLE;
        this.totalLaps = totalLaps;
        this.lapsRemaining = lapsRemaining;
        this.timeRemainingSec = timeRemainingSec;
        this.sessionDurationSec = sessionDurationSec > 0 ? sessionDurationSec : 3600;
        this.isPaused = isPaused;
        this.hudVisible = hudVisible;
        this.hudAnimationId = hudAnimationId;
        this.towerActive = towerActive;
        this.pilotNames = (pilotNames != null) ? pilotNames : new ArrayList<>();
        this.customNumbers = (customNumbers != null) ? customNumbers : new HashMap<>();
        this.activeFlag = (activeFlag != null) ? activeFlag : "OFF";
        this.restartCountdownSec = restartCountdownSec;
        this.startConfirmed = startConfirmed;
        this.pilotWarnings = (pilotWarnings != null) ? pilotWarnings : new HashMap<>();
        this.pilotLlps = (pilotLlps != null) ? pilotLlps : new HashMap<>();
    }

    public static void encode(PacketSyncRaceState msg, PacketBuffer buf) {
        buf.writeUtf(msg.category != null ? msg.category : "MotoGP");
        buf.writeUtf(msg.session != null ? msg.session : "");
        buf.writeUtf(msg.gpName != null ? msg.gpName : "#MotoGP");
        buf.writeEnum(msg.phase != null ? msg.phase : RacePhase.IDLE);
        buf.writeInt(msg.totalLaps);
        buf.writeInt(msg.lapsRemaining);
        buf.writeInt(msg.timeRemainingSec);
        buf.writeInt(msg.sessionDurationSec);
        buf.writeBoolean(msg.isPaused);
        buf.writeBoolean(msg.hudVisible);
        buf.writeInt(msg.hudAnimationId);
        buf.writeBoolean(msg.towerActive);

        buf.writeInt(msg.pilotNames != null ? msg.pilotNames.size() : 0);
        if (msg.pilotNames != null) {
            for (String name : msg.pilotNames) {
                buf.writeUtf(name);
            }
        }

        buf.writeInt(msg.customNumbers != null ? msg.customNumbers.size() : 0);
        if (msg.customNumbers != null) {
            for (Map.Entry<String, Integer> e : msg.customNumbers.entrySet()) {
                buf.writeUtf(e.getKey());
                buf.writeInt(e.getValue());
            }
        }

        buf.writeUtf(msg.activeFlag != null ? msg.activeFlag : "OFF");
        buf.writeInt(msg.restartCountdownSec);
        buf.writeBoolean(msg.startConfirmed);

        buf.writeInt(msg.pilotWarnings != null ? msg.pilotWarnings.size() : 0);
        if (msg.pilotWarnings != null) {
            for (Map.Entry<String, Integer> e : msg.pilotWarnings.entrySet()) {
                buf.writeUtf(e.getKey());
                buf.writeInt(e.getValue());
            }
        }

        buf.writeInt(msg.pilotLlps != null ? msg.pilotLlps.size() : 0);
        if (msg.pilotLlps != null) {
            for (Map.Entry<String, Integer> e : msg.pilotLlps.entrySet()) {
                buf.writeUtf(e.getKey());
                buf.writeInt(e.getValue());
            }
        }
    }

    public static PacketSyncRaceState decode(PacketBuffer buf) {
        String cat      = buf.readUtf(32767);
        String sess     = buf.readUtf(32767);
        String gp       = buf.readUtf(32767);
        RacePhase ph    = buf.readEnum(RacePhase.class);
        int totLaps     = buf.readInt();
        int remLaps     = buf.readInt();
        int timeRem     = buf.readInt();
        int duration    = buf.readInt();
        boolean paused  = buf.readBoolean();
        boolean visible = buf.readBoolean();
        int animId      = buf.readInt();
        boolean tower   = buf.readBoolean();

        int size = buf.readInt();
        List<String> names = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            names.add(buf.readUtf(32767));
        }

        int numSize = buf.readInt();
        Map<String, Integer> numbers = new HashMap<>();
        for (int i = 0; i < numSize; i++) {
            numbers.put(buf.readUtf(32767), buf.readInt());
        }

        String flag = buf.readUtf(32767);
        int restart = buf.readInt();
        boolean confirmed = buf.readBoolean();

        int warnSize = buf.readInt();
        Map<String, Integer> warnings = new HashMap<>();
        for (int i = 0; i < warnSize; i++) {
            warnings.put(buf.readUtf(32767), buf.readInt());
        }

        int llpSize = buf.readInt();
        Map<String, Integer> llps = new HashMap<>();
        for (int i = 0; i < llpSize; i++) {
            llps.put(buf.readUtf(32767), buf.readInt());
        }

        return new PacketSyncRaceState(cat, sess, gp, ph, totLaps, remLaps, timeRem, duration,
                paused, visible, animId, tower, names, numbers, flag, restart, confirmed, warnings, llps);
    }

    public static void handle(PacketSyncRaceState msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.creepergreg.mmcustomservermod.motogp.client.network.MotoGPSyncPacketClientHandler.apply(msg));
        });
        ctx.get().setPacketHandled(true);
    }
}