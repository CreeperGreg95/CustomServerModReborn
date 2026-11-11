package com.creepergreg.mmcustomservermod.motogp.blocks;

import com.creepergreg.mmcustomservermod.motogp.tileentity.TrackLightTileEntity;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.IntegerProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public class TrackLightBlock extends ContainerBlock {

    public static final DirectionProperty FACING = HorizontalBlock.FACING;
    public static final IntegerProperty LIGHT_LEVEL = IntegerProperty.create("light_level", 0, 15);

    private static final VoxelShape SHAPE_NORTH = Block.box(0.5, 5.0, 5.0, 15.5, 11.0, 11.0);
    private static final VoxelShape SHAPE_SOUTH = Block.box(0.5, 5.0, 5.0, 15.5, 11.0, 11.0);
    private static final VoxelShape SHAPE_EAST  = Block.box(5.0, 5.0, 0.5, 11.0, 11.0, 15.5);
    private static final VoxelShape SHAPE_WEST  = Block.box(5.0, 5.0, 0.5, 11.0, 11.0, 15.5);

    public TrackLightBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIGHT_LEVEL, 0));
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(IBlockReader worldIn) {
        return new TrackLightTileEntity();
    }

    @Override
    public BlockRenderType getRenderShape(BlockState state) {
        return BlockRenderType.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        Direction dir = state.getValue(FACING);
        switch (dir) {
            case EAST:  return SHAPE_EAST;
            case WEST:  return SHAPE_WEST;
            case SOUTH: return SHAPE_SOUTH;
            case NORTH:
            default:    return SHAPE_NORTH;
        }
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIGHT_LEVEL);
    }

    // Les feux sont commandes par le gestionnaire de course, pas par clic droit.
    @Override
    public ActionResultType use(BlockState state, World world, BlockPos pos,
                                PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        return ActionResultType.PASS;
    }
}
