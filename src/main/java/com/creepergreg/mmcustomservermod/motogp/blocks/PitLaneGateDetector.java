package com.creepergreg.mmcustomservermod.motogp.blocks;
import com.creepergreg.mmcustomservermod.motogp.logic.RaceSafetyManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import java.util.*;
@Mod.EventBusSubscriber(modid="minecraftmodde")
public final class PitLaneGateDetector {
 private static final Map<ServerWorld,Set<BlockPos>> GATES=new WeakHashMap<>();
 private static final Map<ServerWorld,Map<UUID,Sample>> SAMPLES=new WeakHashMap<>();
 private static final class Sample {final long tick;final int entity;final AxisAlignedBB box;Sample(long tick,int entity,AxisAlignedBB box){this.tick=tick;this.entity=entity;this.box=box;}}
 public static void register(ServerWorld world,BlockPos pos){GATES.computeIfAbsent(world,w->new HashSet<>()).add(pos.immutable());}
 @SubscribeEvent public static void tick(TickEvent.WorldTickEvent event){
  if(event.phase!=TickEvent.Phase.END || !(event.world instanceof ServerWorld))return;
  ServerWorld world=(ServerWorld)event.world;Set<BlockPos> gates=GATES.get(world);if(gates==null||gates.isEmpty())return;
  Map<UUID,Sample> samples=SAMPLES.computeIfAbsent(world,w->new HashMap<>());Set<UUID> online=new HashSet<>();
  for(PlayerEntity candidate:world.players()){
   if(!(candidate instanceof ServerPlayerEntity))continue;ServerPlayerEntity player=(ServerPlayerEntity)candidate;UUID id=player.getUUID();online.add(id);
   Entity root=player;while(root.getVehicle()!=null)root=root.getVehicle();AxisAlignedBB box=root.getBoundingBox();Sample last=samples.get(id);
   if(last!=null && last.tick==world.getGameTime()-1 && last.entity==root.getId() && box.getCenter().distanceToSqr(last.box.getCenter())<1024D){
    List<Map.Entry<Double,Boolean>> crossed=new ArrayList<>();Iterator<BlockPos> iterator=gates.iterator();
    while(iterator.hasNext()){
     BlockPos pos=iterator.next();if(!world.hasChunkAt(pos))continue;
     net.minecraft.block.BlockState state=world.getBlockState(pos);if(!(state.getBlock() instanceof PitLaneGateBlock)){iterator.remove();continue;}
     AxisAlignedBB target=new AxisAlignedBB(pos.getX()-0.8,pos.getY()-0.5,pos.getZ()-0.8,pos.getX()+1.8,pos.getY()+4.5,pos.getZ()+1.8);
     if(last.box.intersects(target))continue;double t=SweepMath.entry(last.box,box,target);
     if(!Double.isNaN(t))crossed.add(new AbstractMap.SimpleImmutableEntry<>(t,state.getValue(PitLaneGateBlock.ENTRY)));
    }
    crossed.sort(Map.Entry.comparingByKey());Set<Boolean> emitted=new HashSet<>();
    for(Map.Entry<Double,Boolean> crossing:crossed)if(emitted.add(crossing.getValue()))RaceSafetyManager.pit(player,crossing.getValue());
   }
   samples.put(id,new Sample(world.getGameTime(),root.getId(),box));
  }
  samples.keySet().retainAll(online);
 }
}
