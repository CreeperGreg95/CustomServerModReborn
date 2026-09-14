package com.creepergreg.mmcustomservermod.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalBlock;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.IBlockReader;

import javax.annotation.Nullable;

public class PoteauPanneauBlock extends HorizontalBlock {

    public static final DirectionProperty FACING = HorizontalBlock.FACING;

    // VoxelShapes pivotées selon l'orientation (from [7, 0, 0] to [9, 16, 2])
    protected static final VoxelShape SHAPE_NORTH = Block.box(7.0D, 0.0D, 0.0D, 9.0D, 16.0D, 2.0D);
    protected static final VoxelShape SHAPE_SOUTH = Block.box(7.0D, 0.0D, 14.0D, 9.0D, 16.0D, 16.0D);
    protected static final VoxelShape SHAPE_WEST  = Block.box(0.0D, 0.0D, 7.0D, 2.0D, 16.0D, 9.0D);
    protected static final VoxelShape SHAPE_EAST  = Block.box(14.0D, 0.0D, 7.0D, 16.0D, 16.0D, 9.0D);

    public PoteauPanneauBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        // Oriente le poteau face au joueur au moment de le poser
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader worldIn, BlockPos pos, ISelectionContext context) {
        switch (state.getValue(FACING)) {
            case SOUTH: return SHAPE_SOUTH;
            case WEST:  return SHAPE_WEST;
            case EAST:  return SHAPE_EAST;
            case NORTH:
            default:    return SHAPE_NORTH;
        }
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }
}