package com.creepergreg.mmcustomservermod.motogp.blocks;
import net.minecraft.block.*;
import net.minecraft.state.*;
import net.minecraft.item.DyeColor;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import net.minecraft.util.text.StringTextComponent;
/** Boundary marker. Crossing detection is centralized; changing its colour does not change sporting state. */
public class TrackLimitBlock extends Block {
 public static final EnumProperty<DyeColor> COLOR=EnumProperty.create("color",DyeColor.class);
 private static final DyeColor[] PALETTE={DyeColor.WHITE,DyeColor.RED,DyeColor.GREEN,DyeColor.BLUE,DyeColor.YELLOW,DyeColor.ORANGE,DyeColor.PURPLE,DyeColor.BLACK,DyeColor.LIGHT_BLUE,DyeColor.LIME,DyeColor.PINK,DyeColor.CYAN,DyeColor.MAGENTA,DyeColor.BROWN,DyeColor.GRAY,DyeColor.LIGHT_GRAY};
 public TrackLimitBlock(Properties props){super(props);registerDefaultState(stateDefinition.any().setValue(COLOR,DyeColor.WHITE));}
 protected void createBlockStateDefinition(StateContainer.Builder<Block,BlockState> builder){builder.add(COLOR);}
 public ActionResultType use(BlockState state,World world,BlockPos pos,PlayerEntity player,Hand hand,BlockRayTraceResult hit){
  if(hand!=Hand.MAIN_HAND)return ActionResultType.PASS;if(!player.hasPermissions(2))return ActionResultType.FAIL;
  if(!world.isClientSide){int index=java.util.Arrays.asList(PALETTE).indexOf(state.getValue(COLOR));DyeColor next=PALETTE[Math.floorMod(index+(player.isShiftKeyDown()?-1:1),PALETTE.length)];world.setBlock(pos,state.setValue(COLOR,next),3);player.displayClientMessage(new StringTextComponent("Track limits : "+next.getName()),true);}
  return ActionResultType.sidedSuccess(world.isClientSide);
 }
}
