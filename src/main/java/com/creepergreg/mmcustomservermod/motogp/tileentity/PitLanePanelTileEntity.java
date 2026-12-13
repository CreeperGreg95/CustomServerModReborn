package com.creepergreg.mmcustomservermod.motogp.tileentity;
import com.creepergreg.mmcustomservermod.motogp.blocks.MotoGPBlocks;
import com.creepergreg.mmcustomservermod.motogp.logic.*;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
public final class PitLanePanelTileEntity extends FlagPanelTileEntity {
 public enum Mode { AUTO, RED, GREEN, BLUE, YELLOW, WHITE, OFF }
 private Mode mode=Mode.AUTO;
 public PitLanePanelTileEntity(){super(MotoGPBlocks.PIT_LANE_PANEL_TILE.get());}
 protected boolean managesCircuit(){return false;}
 public Mode getMode(){return mode;}
 public void cycle(){mode=Mode.values()[(mode.ordinal()+1)%Mode.values().length];refresh();setChanged();if(level!=null && !level.isClientSide)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}
 public void tick(){if(level!=null && !level.isClientSide && level.getGameTime()%10==0)refresh();else super.tick();}
 public boolean isBlinkOn(){return getFlagState()!=FlagState.OFF && (mode!=Mode.BLUE || level==null || (level.getGameTime()/10)%2==0);}
 private void refresh(){
  FlagState state;
  switch(mode){
   case RED:state=FlagState.RED_FLASHING;break;case GREEN:state=FlagState.GREEN_FLASHING;break;case BLUE:state=FlagState.BLUE_FLASHING;break;
   case YELLOW:state=FlagState.YELLOW_FLASHING;break;case WHITE:state=FlagState.WHITE_FLASHING;break;case OFF:state=FlagState.OFF;break;
   default:RacePhase phase=RaceStateManager.INSTANCE.getCurrentPhase();boolean open=!CircuitFlagManager.isRedFlagActive() && (phase==RacePhase.SIGHTING_LAP || (phase==RacePhase.RACE && RaceStateManager.isTimedSession(GPManager.getCurrentSession())));state=open?FlagState.GREEN_FLASHING:FlagState.RED_FLASHING;
  }
  if(getFlagState()!=state)setFlagState(state);

 }
 public CompoundNBT save(CompoundNBT tag){super.save(tag);tag.putString("PitMode",mode.name());return tag;}
 public void load(BlockState state,CompoundNBT tag){super.load(state,tag);try{mode=Mode.valueOf(tag.getString("PitMode"));}catch(IllegalArgumentException ex){mode=Mode.AUTO;}}
}
