package com.creepergreg.mmcustomservermod.motogp.logic;
public final class RaceSafetyRules {
 private RaceSafetyRules() {}
 public static boolean hudEnabled(boolean global,boolean accepted){return global && accepted;}
 public static boolean lapsEditable(RacePhase phase,boolean red){return !red && phase!=RacePhase.RACE && phase!=RacePhase.FINISH;}
 public static boolean canRestart(int done,int distance) { return distance>0 && (long)done*4 < (long)distance*3; }
 public static boolean halfPoints(int done,int distance) { return canRestart(done,distance) && (long)done*3 >= (long)distance*2; }
 public static boolean mustFinish(int done,int distance) { return distance>0 && (long)done*4 >= (long)distance*3; }
 public static int offTrackStage(long elapsed) { return elapsed>=30000?2:elapsed>=15000?1:0; }
 public static int secondsLeft(long deadline,long now) { return (int)Math.max(0,Math.min(150,(deadline-now+999)/1000)); }
 public static boolean crossed(double before,double after,double plane) { return (before<plane && after>plane)||(before>plane && after<plane); }
 public static boolean outsideAfterContact(boolean wasOutside,boolean crossed) { return wasOutside ^ crossed; }
}
