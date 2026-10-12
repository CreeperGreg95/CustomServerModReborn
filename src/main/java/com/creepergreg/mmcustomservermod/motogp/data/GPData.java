package com.creepergreg.mmcustomservermod.motogp.data;

import com.creepergreg.mmcustomservermod.motogp.logic.GPManager;
import com.creepergreg.mmcustomservermod.motogp.logic.RacePhase;
import com.creepergreg.mmcustomservermod.motogp.logic.RaceStateManager;
import com.creepergreg.mmcustomservermod.motogp.logic.SectorManager;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.StringNBT;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.storage.WorldSavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class GPData extends WorldSavedData {
    private static final String DATA_NAME = "MotoGP_Data";

    public GPData() {
        super(DATA_NAME);
    }

    @Override
    public void load(CompoundNBT tag) {
        ListNBT list = tag.getList("GPs", 8);
        GPManager.getCreatedGPs().clear();
        for (int i = 0; i < list.size(); i++) {
            GPManager.getCreatedGPs().add(list.getString(i));
        }

        if (tag.contains("Category")) GPManager.setCategorySilent(tag.getString("Category"));
        if (tag.contains("Session"))  GPManager.setSessionSilent(tag.getString("Session"));
        if (tag.contains("Hashtag"))  GPManager.setHashtagSilent(tag.getString("Hashtag"));
        if (tag.contains("HudVisible")) GPManager.setHudVisibleSilent(tag.getBoolean("HudVisible"));

        // 3. Numéros personnalisés des pilotes (chargement silencieux sans réseau)
        if (tag.contains("CustomNumbers")) {
            CompoundNBT numTag = tag.getCompound("CustomNumbers");
            for (String pilot : numTag.getAllKeys()) {
                GPManager.setCustomPilotNumberSilent(pilot, numTag.getInt(pilot));
            }
        }

        if (tag.contains("OverallBest")) {
            SectorManager.setOverallSessionBest(tag.getLong("OverallBest"));
        }
        if (tag.contains("PilotBests")) {
            CompoundNBT bestTag = tag.getCompound("PilotBests");
            Map<UUID, Long> bests = new HashMap<>();
            for (String key : bestTag.getAllKeys()) {
                try { bests.put(UUID.fromString(key), bestTag.getLong(key)); } catch (IllegalArgumentException ignored) {}
            }
            SectorManager.restoreTotalBestTimes(bests);
        }

        if (tag.contains("Phase")) {
            try {
                RacePhase phase = RacePhase.valueOf(tag.getString("Phase"));
                int totalLaps   = tag.getInt("TotalLaps");
                int remLaps     = tag.getInt("LapsRemaining");
                int timeRem     = tag.getInt("TimeRemaining");
                int duration    = tag.getInt("SessionDuration");
                boolean paused  = tag.getBoolean("IsPaused");

                Map<UUID, Integer> lapsMap = new HashMap<>();
                if (tag.contains("LapsCompleted")) {
                    CompoundNBT lapsTag = tag.getCompound("LapsCompleted");
                    for (String key : lapsTag.getAllKeys()) {
                        try { lapsMap.put(UUID.fromString(key), lapsTag.getInt(key)); } catch (IllegalArgumentException ignored) {}
                    }
                }

                RaceStateManager.INSTANCE.restoreFullState(phase, totalLaps, remLaps, timeRem, duration, paused, lapsMap);
            } catch (IllegalArgumentException ignored) {}
        }
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        ListNBT list = new ListNBT();
        for (String s : GPManager.getCreatedGPs()) {
            list.add(StringNBT.valueOf(s));
        }
        tag.put("GPs", list);

        tag.putString("Category", GPManager.getCurrentCategory());
        tag.putString("Session",  GPManager.getCurrentSession());
        tag.putString("Hashtag",  GPManager.getCurrentHashtag());
        tag.putBoolean("HudVisible", GPManager.isHudVisible());

        CompoundNBT numTag = new CompoundNBT();
        for (Map.Entry<String, Integer> e : GPManager.getAllCustomPilotNumbers().entrySet()) {
            numTag.putInt(e.getKey(), e.getValue());
        }
        tag.put("CustomNumbers", numTag);

        tag.putLong("OverallBest", SectorManager.getOverallSessionBest());
        CompoundNBT bestTag = new CompoundNBT();
        for (Map.Entry<UUID, Long> e : SectorManager.getTotalBestTimeMap().entrySet()) {
            bestTag.putLong(e.getKey().toString(), e.getValue());
        }
        tag.put("PilotBests", bestTag);

        tag.putString("Phase", RaceStateManager.INSTANCE.getCurrentPhase().name());
        tag.putInt("TotalLaps", RaceStateManager.INSTANCE.getTotalLaps());
        tag.putInt("LapsRemaining", RaceStateManager.INSTANCE.getLapsRemaining());
        tag.putInt("TimeRemaining", RaceStateManager.INSTANCE.getPhaseTimeRemaining());
        tag.putInt("SessionDuration", RaceStateManager.INSTANCE.getSessionDurationSec());
        tag.putBoolean("IsPaused", RaceStateManager.INSTANCE.isPaused());

        CompoundNBT lapsTag = new CompoundNBT();
        for (Map.Entry<UUID, Integer> e : RaceStateManager.INSTANCE.getLapsCompletedMap().entrySet()) {
            lapsTag.putInt(e.getKey().toString(), e.getValue());
        }
        tag.put("LapsCompleted", lapsTag);

        return tag;
    }

    public static GPData get(ServerWorld world) {
        return world.getServer().overworld().getDataStorage().computeIfAbsent(GPData::new, DATA_NAME);
    }

    public static void markDirty(ServerWorld world) {
        if (world != null && world.getServer() != null) {
            get(world).setDirty();
        }
    }
}