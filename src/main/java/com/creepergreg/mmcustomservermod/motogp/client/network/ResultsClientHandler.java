package com.creepergreg.mmcustomservermod.motogp.client.network;
public final class ResultsClientHandler {
 public static void apply(boolean show) {
  if(show && com.creepergreg.mmcustomservermod.motogp.network.ClientRaceData.hudVisible) com.creepergreg.mmcustomservermod.motogp.hud.results.SessionResultsHud.show();
  else com.creepergreg.mmcustomservermod.motogp.hud.results.SessionResultsHud.hide();
 }
}
