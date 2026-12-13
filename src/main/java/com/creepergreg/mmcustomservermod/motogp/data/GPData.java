package com.creepergreg.mmcustomservermod.motogp.data;

import com.creepergreg.mmcustomservermod.motogp.logic.GPManager;
import com.creepergreg.mmcustomservermod.motogp.logic.CircuitFlagManager;
import com.creepergreg.mmcustomservermod.motogp.tileentity.FlagPanelTileEntity;
import com.creepergreg.mmcustomservermod.motogp.logic.RacePhase;
import com.creepergreg.mmcustomservermod.motogp.logic.RaceStateManager;
import com.creepergreg.mmcustomservermod.motogp.logic.RaceDirectionManager;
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
        com.creepergreg.mmcustomservermod.motogp.logic.BroadcastPresentation.colours().clear();
        CompoundNBT palette = tag.getCompound("NumberColours");
        for (String key : palette.getAllKeys()) {
            try { com.creepergreg.mmcustomservermod.motogp.logic.BroadcastPresentation.colours().put(Integer.parseInt(key), palette.getInt(key)); }
            catch (NumberFormatException ignored) {}
        }
        java.util.Set<UUID> participants = new java.util.HashSet<>();
        ListNBT participantTags = tag.getList("Participants", 8);
        for(int i=0;i<participantTags.size();i++) try { participants.add(UUID.fromString(participantTags.getString(i))); } catch(IllegalArgumentException ignored) {}
        GPManager.restoreParticipants(participants);
        com.creepergreg.mmcustomservermod.motogp.logic.RaceSafetyManager.load(tag.getCompound("RaceSafety"));
        ListNBT list = tag.getList("GPs", 8);
        GPManager.getCreatedGPs().clear();
        for (int i = 0; i < list.size(); i++) {
            GPManager.getCreatedGPs().add(list.getString(i));
        }

        if (tag.contains("Category")) GPManager.setCategorySilent(tag.getString("Category"));
        if (tag.contains("Session"))  GPManager.setSessionSilent(tag.getString("Session"));
        if (tag.contains("Hashtag"))  GPManager.setHashtagSilent(tag.getString("Hashtag"));
        if (tag.contains("HudVisible")) GPManager.setHudVisibleSilent(tag.getBoolean("HudVisible"));

        // 3. NumÃ©ros personnalisÃ©s des pilotes (chargement silencieux sans rÃ©seau)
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

        // Etat persistant des drapeaux, indexe par circuit (pas par joueur/client).
        // Les anciennes sauvegardes sans cette cle repartent avec OFF.
        Map<String, FlagPanelTileEntity.FlagState> savedFlags = new HashMap<>();
        if (tag.contains("CircuitFlags", 10)) {
            CompoundNBT flagsTag = tag.getCompound("CircuitFlags");
            for (String circuit : flagsTag.getAllKeys()) {
                try {
                    savedFlags.put(CircuitFlagManager.normalizeCircuitId(circuit),
                            FlagPanelTileEntity.FlagState.valueOf(flagsTag.getString(circuit)));
                } catch (IllegalArgumentException ignored) {
                    // Ignore une valeur inconnue provenant d'une ancienne version.
                }
            }
        }
        CircuitFlagManager.restoreAllFlags(savedFlags);
        RaceDirectionManager.get().load(tag.getCompound("RaceDirection"));
        // V19: reglages des prochaines courses, independants de la distance live.
        RaceStateManager.INSTANCE.restoreLapsConfiguration(
                tag.contains("ConfiguredRaceLaps", 3) ? tag.getInt("ConfiguredRaceLaps") : 20,
                tag.contains("ConfiguredSprintLaps", 3) ? tag.getInt("ConfiguredSprintLaps") : 20);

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
                RaceStateManager.INSTANCE.restoreSupplementalState(
                        tag.contains("WaitingSightingSec", 3) ? tag.getInt("WaitingSightingSec") : 60,
                        tag.contains("AdminLapOffset", 3) ? tag.getInt("AdminLapOffset") : 0);
                // Cohesion persistante des deux gestionnaires (retrocompatibilite V20).
                UUID loadedRaceId = null;
                if (tag.contains("ActiveRaceId", 8)) {
                    try { loadedRaceId = UUID.fromString(tag.getString("ActiveRaceId")); }
                    catch (IllegalArgumentException ignored) { }
                }
                RaceStateManager.INSTANCE.restoreActiveRaceId(loadedRaceId);
                RaceDirectionManager.get().reconcileMissingDistance(RaceStateManager.INSTANCE);
                if (RaceDirectionManager.get().reconcileLoadedRace(RaceStateManager.INSTANCE)) setDirty();
            } catch (IllegalArgumentException ignored) {}
        }
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        CompoundNBT palette = new CompoundNBT();
        com.creepergreg.mmcustomservermod.motogp.logic.BroadcastPresentation.colours().forEach((n,c) -> palette.putInt(Integer.toString(n), c));
        tag.put("NumberColours", palette);
        ListNBT participants = new ListNBT();
        for(UUID id : GPManager.participants()) participants.add(StringNBT.valueOf(id.toString()));
        tag.put("Participants", participants);
        tag.put("RaceSafety",com.creepergreg.mmcustomservermod.motogp.logic.RaceSafetyManager.save());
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

        CompoundNBT flagsTag = new CompoundNBT();
        for (Map.Entry<String, FlagPanelTileEntity.FlagState> entry : CircuitFlagManager.getAllFlags().entrySet()) {
            if (entry.getValue() != null) {
                flagsTag.putString(entry.getKey(), entry.getValue().name());
            }
        }
        tag.put("CircuitFlags", flagsTag);
        tag.put("RaceDirection", RaceDirectionManager.get().save());
        if (RaceStateManager.INSTANCE.getActiveRaceId() != null) {
            tag.putString("ActiveRaceId", RaceStateManager.INSTANCE.getActiveRaceId().toString());
        } else {
            tag.remove("ActiveRaceId");
        }
        tag.putInt("ConfiguredRaceLaps", RaceStateManager.INSTANCE.getConfiguredRaceLaps());
        tag.putInt("ConfiguredSprintLaps", RaceStateManager.INSTANCE.getConfiguredSprintLaps());

        tag.putString("Phase", RaceStateManager.INSTANCE.getCurrentPhase().name());
        tag.putInt("TotalLaps", RaceStateManager.INSTANCE.getTotalLaps());
        tag.putInt("LapsRemaining", RaceStateManager.INSTANCE.getLapsRemaining());
        tag.putInt("TimeRemaining", RaceStateManager.INSTANCE.getPhaseTimeRemaining());
        tag.putInt("SessionDuration", RaceStateManager.INSTANCE.getSessionDurationSec());
        tag.putBoolean("IsPaused", RaceStateManager.INSTANCE.isPaused());
        tag.putInt("WaitingSightingSec", RaceStateManager.INSTANCE.getWaitingSightingSec());
        tag.putInt("AdminLapOffset", RaceStateManager.INSTANCE.getAdminLapOffset());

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