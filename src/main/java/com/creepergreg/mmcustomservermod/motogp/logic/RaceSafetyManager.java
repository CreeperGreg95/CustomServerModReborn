package com.creepergreg.mmcustomservermod.motogp.logic;

import com.creepergreg.mmcustomservermod.motogp.data.GPData;
import com.creepergreg.mmcustomservermod.motogp.network.PacketSafetyState;
import com.creepergreg.mmcustomservermod.motogp.tileentity.FlagPanelTileEntity.FlagState;
import com.creepergreg.mmcustomservermod.network.ModNetwork;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.StringNBT;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.fml.server.ServerLifecycleHooks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import java.util.*;

/** Server-authoritative off-track episodes and red-flag return obligations. */
@Mod.EventBusSubscriber(modid="minecraftmodde")
public final class RaceSafetyManager {
 private static final Set<UUID> IN_PITS=new HashSet<>(), DISQUALIFIED=new HashSet<>(), WARNED=new HashSet<>(), SPEED_LIMIT_PENALTIED=new HashSet<>(), LLP_TRACK_LIMIT_REPORTED=new HashSet<>();
 private static final Map<UUID,Long> OFF_SINCE=new HashMap<>(), RETURN_BY=new HashMap<>();
 private static boolean lastRed, yellowOwned;
 private static long lastSyncSecond=-1;
 private RaceSafetyManager() {}
 public static boolean eligible(UUID id) { return GPManager.isParticipant(id) && !DISQUALIFIED.contains(id); }
 public static boolean isOutside(UUID id) { return OFF_SINCE.containsKey(id); }
 public static boolean isDisqualified(UUID id) { return DISQUALIFIED.contains(id); }
 public static boolean inPits(UUID id) { return IN_PITS.contains(id); }
 public static int returnSeconds(UUID id) { return IN_PITS.contains(id)?0:RaceSafetyRules.secondsLeft(RETURN_BY.getOrDefault(id,0L),System.currentTimeMillis()); }
 public static void enforcePitLaneSpeed(ServerPlayerEntity player, int speedBps) {
  UUID id=player.getUUID();
  if (speedBps <= RaceSpeedometer.PIT_LIMIT_BPS || !IN_PITS.contains(id)
          || !eligible(id) || SPEED_LIMIT_PENALTIED.contains(id)) return;
  if (PenaltyManager.addSpeedLimitLLP(player, speedBps)) SPEED_LIMIT_PENALTIED.add(id);
 }
 public static void disqualify(ServerPlayerEntity player, String reason) {
  if(player==null) return;
  UUID id=player.getUUID(); if(!eligible(id)) return;
  DISQUALIFIED.add(id); OFF_SINCE.remove(id); RETURN_BY.remove(id); WARNED.remove(id);
  SectorManager.removePilotTiming(id);
  player.sendMessage(new StringTextComponent("§8§lBLACK FLAG §c— Disqualification : " + reason), id);
  RaceDirectionAnnouncements.blackFlag(player.getName().getString(), reason);
  dirty(player.getServer()); sync(player); RaceStateManager.INSTANCE.syncToAll();
 }
 public static void pitLaneTrackLimit(ServerPlayerEntity player) {
  if(player==null || !eligible(player.getUUID()) || !IN_PITS.contains(player.getUUID())) return;
  PenaltyManager.addPitLaneIrregularityLLP(player);
 }
 public static void outside(ServerPlayerEntity player,boolean outside) {
  UUID id=player.getUUID(); if(!eligible(id) || IN_PITS.contains(id)) return;
  boolean servingRace=RaceStateManager.INSTANCE.getCurrentPhase()==RacePhase.RACE
          && PenaltyManager.isRaceSessionType();
  if(servingRace && PenaltyManager.getPendingLLP(id)>0) {
   if(outside) {
    OFF_SINCE.putIfAbsent(id,System.currentTimeMillis());
    if(LLP_TRACK_LIMIT_REPORTED.add(id)) PenaltyManager.trackLimitDuringLLP(player);
   } else { OFF_SINCE.remove(id); LLP_TRACK_LIMIT_REPORTED.remove(id); WARNED.remove(id); }
   updateTrackFlag(player.getServer()); dirty(player.getServer());
   return;
  }
  boolean timedSession=RaceStateManager.isTimedSession(GPManager.getCurrentSession());
  if(outside) OFF_SINCE.putIfAbsent(id,System.currentTimeMillis());
  else { OFF_SINCE.remove(id); WARNED.remove(id); }
  updateTrackFlag(player.getServer()); dirty(player.getServer());
  if(timedSession) {
   if(outside && !CircuitFlagManager.isRedFlagActive()) SectorManager.invalidateLap(player);
   return;
  }
 }
 public static void pit(ServerPlayerEntity player,boolean inside) {
  UUID id=player.getUUID();
  if(inside==inPits(id)) return;
  if(inside) { IN_PITS.add(id); LLP_TRACK_LIMIT_REPORTED.remove(id); SectorManager.enterPits(player); OFF_SINCE.remove(id); WARNED.remove(id); RETURN_BY.remove(id); SPEED_LIMIT_PENALTIED.remove(id); }
  else { IN_PITS.remove(id); SPEED_LIMIT_PENALTIED.remove(id); }
  dirty(player.getServer()); updateTrackFlag(player.getServer()); sync(player);
  RaceStateManager.INSTANCE.syncToAll();
  if(GPManager.isParticipant(id)) player.displayClientMessage(new StringTextComponent(inside?"§aPIT LANE — entrée":"§bPIT LANE — sortie"),true);
 }
 private static void updateTrackFlag(MinecraftServer server) {
  if(server==null || CircuitFlagManager.isRedFlagActive()) return;
  boolean any=OFF_SINCE.keySet().stream().anyMatch(RaceSafetyManager::eligible);
  FlagState flag=CircuitFlagManager.getCircuitFlag(GPManager.getCurrentHashtag());
  if(any && flag!=FlagState.YELLOW_FLASHING) { yellowOwned=true; CircuitFlagManager.setCircuitFlag(server.overworld(),GPManager.getCurrentHashtag(),FlagState.YELLOW_FLASHING); }
  else if(!any && yellowOwned) { yellowOwned=false; if(flag==FlagState.YELLOW_FLASHING) CircuitFlagManager.replaceCircuitFlag(server.overworld(),GPManager.getCurrentHashtag(),FlagState.YELLOW_FLASHING,FlagState.GREEN_FLASHING); }
 }
 @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
  if(event.phase!=TickEvent.Phase.END) return;
  MinecraftServer server=ServerLifecycleHooks.getCurrentServer(); if(server==null) return;
  long now=System.currentTimeMillis();
  if(RaceStateManager.INSTANCE.getCurrentPhase()==RacePhase.RACE && !CircuitFlagManager.isRedFlagActive()) {
   boolean timedSession=RaceStateManager.isTimedSession(GPManager.getCurrentSession());
   for(UUID id:new HashSet<>(OFF_SINCE.keySet())) {
    if(!eligible(id)) {OFF_SINCE.remove(id);continue;}
    int stage=RaceSafetyRules.offTrackStage(Math.max(0,now-OFF_SINCE.get(id)));
    // En seance chronometree, l'incident hors piste ne donne ni avertissement
    // ni LLP, mais un pilote immobilise 30s declenche quand meme le rouge.
    // En course, une LLP en attente suspend cette escalade comme auparavant.
    if(!timedSession && PenaltyManager.getPendingLLP(id)>0) continue;
    ServerPlayerEntity player=server.getPlayerList().getPlayer(id);
    if(!timedSession && stage>=1 && WARNED.add(id)) { if(player!=null) PenaltyManager.addWarning(player); dirty(server); }
    if(stage>=2) { CircuitFlagManager.setCircuitFlag(server.overworld(),GPManager.getCurrentHashtag(),FlagState.RED_FLASHING); break; }
   }
  }
  boolean red=CircuitFlagManager.isRedFlagActive();
  if(red) {
   boolean added=false;
   for(UUID id:GPManager.participants()) if(eligible(id) && !IN_PITS.contains(id) && !RETURN_BY.containsKey(id)) {RETURN_BY.put(id,now+150000L);added=true;}
   if(added)dirty(server);
  }
  lastRed=red;
  for(UUID id:new HashSet<>(RETURN_BY.keySet())) {
   if(!eligible(id) || IN_PITS.contains(id)) { RETURN_BY.remove(id);continue; }
   if(now>=RETURN_BY.get(id)) {
    DISQUALIFIED.add(id); RETURN_BY.remove(id); OFF_SINCE.remove(id); WARNED.remove(id); SectorManager.removePilotTiming(id);
    ServerPlayerEntity player=server.getPlayerList().getPlayer(id);
    if(player!=null) sync(player);
    if(player!=null) player.sendMessage(new StringTextComponent("§8§lDRAPEAU NOIR §c— disqualification : retour aux pits non effectué en 2 min 30."),id);
    dirty(server); RaceStateManager.INSTANCE.syncToAll();
   }
  }
  if(now/1000!=lastSyncSecond) {lastSyncSecond=now/1000;for(ServerPlayerEntity player:server.getPlayerList().getPlayers())sync(player);}
 }
 public static void sync(ServerPlayerEntity player) {
  UUID id=player.getUUID();
  ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),new PacketSafetyState(IN_PITS.contains(id),returnSeconds(id),DISQUALIFIED.contains(id)));
 }
 public static void resetForRace() {LLP_TRACK_LIMIT_REPORTED.clear();SPEED_LIMIT_PENALTIED.clear();OFF_SINCE.clear();RETURN_BY.clear();WARNED.clear();DISQUALIFIED.clear();lastRed=false;yellowOwned=false;MtsTrackLimitDetector.resetSamples();}
 public static void clearAll() {resetForRace();IN_PITS.clear();lastSyncSecond=-1;}
 private static void dirty(MinecraftServer server) {if(server!=null)GPData.markDirty(server.overworld());}
 private static void saveSet(CompoundNBT tag,String key,Set<UUID> values) {ListNBT list=new ListNBT();for(UUID id:values)list.add(StringNBT.valueOf(id.toString()));tag.put(key,list);}
 private static void loadSet(CompoundNBT tag,String key,Set<UUID> values) {values.clear();ListNBT list=tag.getList(key,8);for(int i=0;i<list.size();i++)try{values.add(UUID.fromString(list.getString(i)));}catch(IllegalArgumentException ignored){}}
 private static void saveMap(CompoundNBT tag,String key,Map<UUID,Long> values) {CompoundNBT map=new CompoundNBT();values.forEach((id,time)->map.putLong(id.toString(),time));tag.put(key,map);}
 private static void loadMap(CompoundNBT tag,String key,Map<UUID,Long> values) {values.clear();CompoundNBT map=tag.getCompound(key);for(String id:map.getAllKeys())try{values.put(UUID.fromString(id),map.getLong(id));}catch(IllegalArgumentException ignored){}}
 public static CompoundNBT save() {CompoundNBT tag=new CompoundNBT();saveSet(tag,"InPits",IN_PITS);saveSet(tag,"Disqualified",DISQUALIFIED);saveSet(tag,"Warned",WARNED);saveMap(tag,"OffSince",OFF_SINCE);saveMap(tag,"ReturnBy",RETURN_BY);tag.putBoolean("LastRed",lastRed);tag.putBoolean("YellowOwned",yellowOwned);return tag;}
 public static void load(CompoundNBT tag) {loadSet(tag,"InPits",IN_PITS);loadSet(tag,"Disqualified",DISQUALIFIED);loadSet(tag,"Warned",WARNED);loadMap(tag,"OffSince",OFF_SINCE);loadMap(tag,"ReturnBy",RETURN_BY);lastRed=tag.getBoolean("LastRed");yellowOwned=tag.getBoolean("YellowOwned");}
}
