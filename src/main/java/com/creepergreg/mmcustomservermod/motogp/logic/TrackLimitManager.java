package com.creepergreg.mmcustomservermod.motogp.logic;
import net.minecraft.entity.player.ServerPlayerEntity;
public final class TrackLimitManager {
 public static void onPlayerTriggerTrackLimit(ServerPlayerEntity player){if(player!=null && RaceStateManager.INSTANCE.getCurrentPhase()==RacePhase.RACE && !CircuitFlagManager.isRedFlagActive())RaceSafetyManager.outside(player,true);}
 public static void resetAll() {}
}
