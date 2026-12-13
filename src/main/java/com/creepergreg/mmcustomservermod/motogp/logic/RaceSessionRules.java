package com.creepergreg.mmcustomservermod.motogp.logic;
import java.util.Locale;
/** Shared canonical session vocabulary and server input boundaries. No game/client dependencies. */
public final class RaceSessionRules {
 private RaceSessionRules() {}
 public static String normalize(String session) {
  if(session==null) return "";
  String s=session.trim().toUpperCase(Locale.ROOT).replace(" ","_");
  switch(s) {
   case "GPRAC": case "RAC": case "GP": case "GRAND_PRIX": return "RACE";
   case "SPR": return "SPRINT";
   case "WUP": return "WARM_UP";
   case "NONE": case "CLEAR": return "";
   default: return s;
  }
 }
 public static String label(String session,String category) {
  String s=normalize(session);
  switch(s) {
   case "PR": case "PRACTICE": return "PRACTICE";
   case "Q1": return "QUALIFYING 1";
   case "Q2": return "QUALIFYING 2";
   case "WARM_UP": return "WUP";
   case "RACE": case "GRAND_PRIX": return "Moto2".equalsIgnoreCase(category)||"Moto3".equalsIgnoreCase(category) ? "RACE" : "GRAND PRIX";
   default: return s.replace('_',' ');
  }
 }
 public static boolean validPlanning(String category,String gp,int laps,int sighting,int grid) {
  return ("MotoGP".equals(category)||"Moto2".equals(category)||"Moto3".equals(category)) && gp!=null && !gp.trim().isEmpty() && gp.length()<=64
      && laps>=1 && laps<=100 && sighting>=0 && sighting<=300 && grid>=0 && grid<=600;
 }
 public static float dimension(float value) { return Float.isFinite(value) ? Math.max(1F,Math.min(50F,value)) : 1F; }
}
