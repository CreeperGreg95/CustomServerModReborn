package com.creepergreg.mmcustomservermod.motogp.blocks;
import com.creepergreg.mmcustomservermod.motogp.tileentity.PitLanePanelTileEntity;
import net.minecraft.block.BlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.text.StringTextComponent;
public final class PitLanePanelBlock extends FlagPanelBlock {
 public PitLanePanelBlock(Properties props){super(props);}
 public TileEntity newBlockEntity(IBlockReader world){return new PitLanePanelTileEntity();}
 public ActionResultType use(BlockState state,World world,BlockPos pos,PlayerEntity player,Hand hand,BlockRayTraceResult hit){
  if(hand!=Hand.MAIN_HAND)return ActionResultType.PASS;if(!player.hasPermissions(2))return ActionResultType.FAIL;
  TileEntity raw=world.getBlockEntity(pos);
  if(!world.isClientSide && raw instanceof PitLanePanelTileEntity){PitLanePanelTileEntity tile=(PitLanePanelTileEntity)raw;if(player.isShiftKeyDown())tile.setMastHeight(tile.getMastHeight()>=5F?0.5F:tile.getMastHeight()+0.5F);else tile.cycle();player.displayClientMessage(new StringTextComponent("Pit lane : "+tile.getMode()+" | mât "+tile.getMastHeight()),true);}
  return ActionResultType.sidedSuccess(world.isClientSide);
 }
}
