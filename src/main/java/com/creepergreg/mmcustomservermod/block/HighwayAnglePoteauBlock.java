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
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.world.IBlockReader;

public class HighwayAnglePoteauBlock extends Block {

    public static final DirectionProperty FACING = HorizontalBlock.FACING;

    private static final VoxelShape PILLAR = Block.box(3.0D, 0.0D, 3.0D, 13.0D, 16.0D, 13.0D);

    private static final VoxelShape ARM_NORTH = Block.box(2.0D, 2.0D, 0.0D, 14.0D, 14.0D, 4.0D);
    private static final VoxelShape ARM_EAST  = Block.box(12.0D, 2.0D, 2.0D, 16.0D, 14.0D, 14.0D);
    private static final VoxelShape ARM_SOUTH = Block.box(2.0D, 2.0D, 12.0D, 14.0D, 14.0D, 16.0D);
    private static final VoxelShape ARM_WEST  = Block.box(0.0D, 2.0D, 2.0D, 4.0D, 14.0D, 14.0D);

    private static final VoxelShape SHAPE_NORTH = VoxelShapes.or(PILLAR, ARM_NORTH);
    private static final VoxelShape SHAPE_EAST  = VoxelShapes.or(PILLAR, ARM_EAST);
    private static final VoxelShape SHAPE_SOUTH = VoxelShapes.or(PILLAR, ARM_SOUTH);
    private static final VoxelShape SHAPE_WEST  = VoxelShapes.or(PILLAR, ARM_WEST);

    public HighwayAnglePoteauBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader worldIn, BlockPos pos, ISelectionContext context) {
        switch (state.getValue(FACING)) {
            case EAST:  return SHAPE_EAST;
            case SOUTH: return SHAPE_SOUTH;
            case WEST:  return SHAPE_WEST;
            case NORTH:
            default:    return SHAPE_NORTH;
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }
}