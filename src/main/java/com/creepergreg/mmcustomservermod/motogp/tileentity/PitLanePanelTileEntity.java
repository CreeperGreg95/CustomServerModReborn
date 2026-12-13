package com.creepergreg.mmcustomservermod.motogp.tileentity;
import com.creepergreg.mmcustomservermod.motogp.blocks.MotoGPBlocks;
import com.creepergreg.mmcustomservermod.motogp.logic.*;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
public final class PitLanePanelTileEntity extends FlagPanelTileEntity {
 public enum Mode { AUTO, RED, GREEN, BLUE, YELLOW, WHITE, OFF }
 private Mode mode=Mode.AUTO;
 private FlagState lastDesiredState=FlagState.OFF;
 private long greenStartedAt=-1L;
 private boolean greenExpired;
 public PitLanePanelTileEntity(){super(MotoGPBlocks.PIT_LANE_PANEL_TILE.get());}
 protected boolean managesCircuit(){return false;}
 public Mode getMode(){return mode;}
 public void cycle(){mode=Mode.values()[(mode.ordinal()+1)%Mode.values().length];refresh();setChanged();if(level!=null && !level.isClientSide)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}
 public void tick(){if(level!=null && !level.isClientSide && level.getGameTime()%10==0)refresh();else super.tick();}
 public boolean isBlinkOn(){return getFlagState()!=FlagState.OFF && (getFlagState()!=FlagState.BLUE_FLASHING || level==null || (level.getGameTime()/10)%2==0);}
 private void refresh(){
  FlagState state;
  if (CircuitFlagManager.isRedFlagActive()) {
   applyDisplayState(FlagState.RED_FLASHING);
   return;
  }
  // Les réglages manuels servent aux essais hors séance uniquement.
  switch(RaceStateManager.INSTANCE.getCurrentPhase()==RacePhase.IDLE ? mode : Mode.AUTO){
   case RED:state=FlagState.RED_FLASHING;break;case GREEN:state=FlagState.GREEN_FLASHING;break;case BLUE:state=FlagState.BLUE_FLASHING;break;
   case YELLOW:state=FlagState.YELLOW_FLASHING;break;case WHITE:state=FlagState.WHITE_FLASHING;break;case OFF:state=FlagState.OFF;break;
   default:
    if(!RaceStateManager.INSTANCE.pitLaneOpen()) state=FlagState.RED_FLASHING;
    else if(level instanceof net.minecraft.world.server.ServerWorld
            && SectorManager.nearPitExit((net.minecraft.world.server.ServerWorld)level)) state=FlagState.BLUE_FLASHING;
    else state=FlagState.GREEN_FLASHING;
  }
  applyDisplayState(state);

 }
 private void applyDisplayState(FlagState desired){
  if(desired!=lastDesiredState){
   lastDesiredState=desired;
   greenStartedAt=-1L;
   greenExpired=false;
  }
  if(desired==FlagState.GREEN_FLASHING){
   long now=level==null?0L:level.getGameTime();
   if(greenExpired){
    if(getFlagState()!=FlagState.OFF)setFlagState(FlagState.OFF);
    return;
   }
   if(greenStartedAt<0L)greenStartedAt=now;
   if(now-greenStartedAt>=100L){
    greenExpired=true;
    if(getFlagState()!=FlagState.OFF)setFlagState(FlagState.OFF);
    return;
   }
  }
  if(getFlagState()!=desired)setFlagState(desired);
 }
 public CompoundNBT save(CompoundNBT tag){super.save(tag);tag.putString("PitMode",mode.name());return tag;}
 public void load(BlockState state,CompoundNBT tag){super.load(state,tag);try{mode=Mode.valueOf(tag.getString("PitMode"));}catch(IllegalArgumentException ex){mode=Mode.AUTO;}}
}
