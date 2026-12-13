package com.creepergreg.mmcustomservermod.motogp.client.network;
import com.creepergreg.mmcustomservermod.motogp.network.*;
public final class SafetyClientHandler {
 public static void apply(PacketSafetyState state){ClientRaceData.inPitLane=state.inPits;ClientRaceData.pitReturnSeconds=state.seconds;ClientRaceData.disqualified=state.disqualified;}
}
