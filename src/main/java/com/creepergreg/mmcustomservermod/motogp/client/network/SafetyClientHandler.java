package com.creepergreg.mmcustomservermod.motogp.client.network;
import com.creepergreg.mmcustomservermod.motogp.network.*;
public final class SafetyClientHandler {
 public static void apply(PacketSafetyState state){
  if (state.disqualified && !ClientRaceData.disqualified)
   ClientRaceData.blackFlagUntil = System.nanoTime() + 10_000_000_000L;
  if (state.disqualified || state.inPits) {
   ClientRaceData.currentLapStartTime = 0;
   ClientRaceData.currentLapTimeFormatted = "0:00.000";
  }
  ClientRaceData.inPitLane = state.inPits;
  ClientRaceData.pitReturnSeconds = state.seconds;
  ClientRaceData.disqualified = state.disqualified;
 }
}
