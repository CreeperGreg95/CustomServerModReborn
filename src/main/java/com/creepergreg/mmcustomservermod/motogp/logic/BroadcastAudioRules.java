package com.creepergreg.mmcustomservermod.motogp.logic;
/** Bounded envelopes and idempotent requests for broadcast background music. */
public final class BroadcastAudioRules {
 private BroadcastAudioRules() {}
 private static float unit(float value){return Float.isFinite(value)?Math.max(0F,Math.min(1F,value)):0F;}
 public static float step(float current,float target,float speed){current=unit(current);target=unit(target);speed=unit(speed);return current<target?Math.min(target,current+speed):Math.max(target,current-speed);}
 public static float gain(float envelope,float setting,boolean results){return unit(envelope)*unit(setting)*(results?0.35F:0.55F);}
 public static boolean newRequest(String playing,String queued,String requested){return requested!=null && !requested.equals(playing) && !requested.equals(queued);}
}
