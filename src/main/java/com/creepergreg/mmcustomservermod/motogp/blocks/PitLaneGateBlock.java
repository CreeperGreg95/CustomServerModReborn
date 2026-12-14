package com.creepergreg.mmcustomservermod.motogp.blocks;
import net.minecraft.block.*;
import net.minecraft.state.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import java.util.Random;
/** Configurable entry/exit marker, detected by swept vehicle movement like sector gates. */
public final class PitLaneGateBlock extends Block {
 public static final BooleanProperty ENTRY=BooleanProperty.create("entry");
 private static final VoxelShape PLATE = Block.box(0, 0, 0, 16, 1, 16);

 @Override
 public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
  return PLATE;
 }

 public PitLaneGateBlock(Properties props){super(props);registerDefaultState(stateDefinition.any().setValue(ENTRY,true));}
 protected void createBlockStateDefinition(StateContainer.Builder<Block,BlockState> builder){builder.add(ENTRY);}
 public void onPlace(BlockState state,World world,BlockPos pos,BlockState old,boolean moving){if(!world.isClientSide){GateSweepDetector.registerPit((ServerWorld)world,pos);world.getBlockTicks().scheduleTick(pos,this,1);}}
 public void tick(BlockState state,ServerWorld world,BlockPos pos,Random random){GateSweepDetector.registerPit(world,pos);world.getBlockTicks().scheduleTick(pos,this,10);}
 public ActionResultType use(BlockState state,World world,BlockPos pos,PlayerEntity player,Hand hand,BlockRayTraceResult hit){
  if(hand!=Hand.MAIN_HAND)return ActionResultType.PASS;if(!player.hasPermissions(2))return ActionResultType.FAIL;
  if(!world.isClientSide){boolean entry=!state.getValue(ENTRY);world.setBlock(pos,state.setValue(ENTRY,entry),3);player.displayClientMessage(new StringTextComponent(entry?"§aPit lane — ENTRÉE":"§bPit lane — SORTIE"),true);}
  return ActionResultType.sidedSuccess(world.isClientSide);
 }
}
