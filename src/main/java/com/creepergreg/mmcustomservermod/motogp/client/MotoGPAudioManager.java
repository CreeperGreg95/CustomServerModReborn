package com.creepergreg.mmcustomservermod.motogp.client;

import com.creepergreg.mmcustomservermod.MMCustomMod;
import com.creepergreg.mmcustomservermod.motogp.logic.BroadcastAudioRules;
import com.creepergreg.mmcustomservermod.motogp.hud.results.SessionResultsHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.TickableSound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Owns exactly one ticking sound instance, whose real gain follows the envelope. */
@Mod.EventBusSubscriber(modid=MMCustomMod.MOD_ID,bus=Mod.EventBusSubscriber.Bus.FORGE,value=Dist.CLIENT)
public final class MotoGPAudioManager {
 public static final ResourceLocation SOUND_NO_LIVE=new ResourceLocation("minecraftmodde","mgp_no_live");
 public static final ResourceLocation SOUND_OPENING=new ResourceLocation("minecraftmodde","mgp_opening_sequence");
 private static ManagedMusic activeTrack;
 private static ResourceLocation currentTrackId,nextTrackAfterFade;
 private static float currentVolume,targetVolume,fadeSpeed=0.05F;
 private static boolean allowBroadcastMusic,observedPlaying;
 private static int loadingTicks;
 private MotoGPAudioManager() {}
 @SubscribeEvent public static void onClientLoggedIn(ClientPlayerNetworkEvent.LoggedInEvent event){allowBroadcastMusic=false;stopActiveTrackInstant();}
 @SubscribeEvent public static void onClientLoggedOut(ClientPlayerNetworkEvent.LoggedOutEvent event){allowBroadcastMusic=false;stopActiveTrackInstant();}
 @SubscribeEvent public static void onPlaySound(PlaySoundEvent event){
  ISound sound=event.getResultSound();
  if(sound==null || !SessionResultsHud.isResultsActive() || sound instanceof ManagedMusic)return;
  SoundCategory source=sound.getSource();
  if(source!=SoundCategory.MASTER && source!=SoundCategory.RECORDS)event.setResultSound(null);
 }
 @SubscribeEvent public static void onClientTick(TickEvent.ClientTickEvent event){
  if(event.phase!=TickEvent.Phase.END)return;Minecraft mc=Minecraft.getInstance();if(mc.isPaused())return;
  if(!allowBroadcastMusic && mc.level!=null && mc.player!=null && mc.player.tickCount>40)allowBroadcastMusic=true;
  if(activeTrack!=null){
   boolean playing=mc.getSoundManager().isActive(activeTrack);
   observedPlaying|=playing;
   if(!playing && (observedPlaying || ++loadingTicks>100)) {
    ResourceLocation queued=nextTrackAfterFade;stopActiveTrackInstant();nextTrackAfterFade=queued;
   }
  }
  if(activeTrack==null){
   if(allowBroadcastMusic && nextTrackAfterFade!=null){ResourceLocation queued=nextTrackAfterFade;nextTrackAfterFade=null;playTrackInstant(queued);}
   return;
  }
  currentVolume=BroadcastAudioRules.step(currentVolume,targetVolume,fadeSpeed);
  if(targetVolume==0F && currentVolume==0F){
   ResourceLocation queued=nextTrackAfterFade;stopActiveTrackInstant();
   if(queued!=null && allowBroadcastMusic)playTrackInstant(queued);
  }
 }
 public static void playNoLive(){crossFadeTo(SOUND_NO_LIVE,0.06F);}
 public static void playOpeningSequence(){crossFadeTo(SOUND_OPENING,0.05F);}
 public static void crossFadeTo(ResourceLocation track,float speed){
  if(track==null)return;fadeSpeed=Math.max(0.01F,Math.min(1F,speed));
  if(track.equals(currentTrackId)){nextTrackAfterFade=null;targetVolume=1F;return;}
  if(!BroadcastAudioRules.newRequest(currentTrackId==null?null:currentTrackId.toString(),nextTrackAfterFade==null?null:nextTrackAfterFade.toString(),track.toString()))return;
  if(!allowBroadcastMusic || activeTrack!=null){nextTrackAfterFade=track;targetVolume=0F;}
  else playTrackInstant(track);
 }
 public static void stopAll(float speed){nextTrackAfterFade=null;fadeSpeed=Math.max(0.01F,Math.min(1F,speed));targetVolume=0F;}
 private static void playTrackInstant(ResourceLocation track){
  stopActiveTrackInstant();Minecraft mc=Minecraft.getInstance();mc.getMusicManager().stopPlaying();
  if(SOUND_NO_LIVE.equals(track))for(SoundCategory category:new SoundCategory[]{SoundCategory.AMBIENT,SoundCategory.WEATHER,SoundCategory.NEUTRAL,SoundCategory.PLAYERS,SoundCategory.HOSTILE,SoundCategory.BLOCKS})mc.getSoundManager().stop(null,category);
  currentTrackId=track;currentVolume=0.02F;targetVolume=1F;observedPlaying=false;loadingTicks=0;
  activeTrack=new ManagedMusic(track);mc.getSoundManager().play(activeTrack);
 }
 public static void stopActiveTrackInstant(){
  Minecraft mc=Minecraft.getInstance();
  if(activeTrack!=null){activeTrack.finish();mc.getSoundManager().stop(activeTrack);}
  // Also clean up any instance left by an older wrapper or a resource reload.
  mc.getSoundManager().stop(SOUND_NO_LIVE,SoundCategory.RECORDS);mc.getSoundManager().stop(SOUND_OPENING,SoundCategory.RECORDS);
  activeTrack=null;currentTrackId=null;nextTrackAfterFade=null;currentVolume=0F;targetVolume=0F;observedPlaying=false;loadingTicks=0;
 }
 public static boolean isPlayingTrack(ResourceLocation track){return track!=null && track.equals(currentTrackId) && activeTrack!=null;}
 public static void enableMusicAfterExplicitAction(){allowBroadcastMusic=true;}
 /** Not wrapped by MotoGPSoundVolumeHandler: playback/stop must retain this exact identity. */
 public static final class ManagedMusic extends TickableSound {
  private final boolean results;
  ManagedMusic(ResourceLocation track){super(new SoundEvent(track),SoundCategory.RECORDS);results=SOUND_NO_LIVE.equals(track);looping=false;relative=true;attenuation=ISound.AttenuationType.NONE;pitch=1F;}
  public void tick(){if(this!=activeTrack)stop();}
  public boolean canStartSilent(){return true;}
  public float getVolume(){return BroadcastAudioRules.gain(currentVolume,MotoGPSoundVolumeSettings.getVolume(),results)*(sound==null?1F:sound.getVolume());}
  void finish(){stop();}
 }
}
