package com.creepergreg.mmcustomservermod.block;

import net.minecraft.block.*;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.util.Direction;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.world.IBlockReader;

public class RoubaixCityClosedBlock extends HorizontalBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    // Conversion des coordonnées MCreator en pixels (0.40625 * 16 = 6.5, etc.)
    private static final VoxelShape POLE = Block.box(6.5, 0, 5, 9.5, 22, 8);
    private static final VoxelShape PANEL = Block.box(-12, 15, 4, 28, 25, 6);
    private static final VoxelShape SHAPE_NORTH = VoxelShapes.or(POLE, PANEL);

    public RoubaixCityClosedBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        // Logique simplifiée de rotation de hitbox
        switch (state.getValue(FACING)) {
            case SOUTH: return SHAPE_NORTH; // À ajuster selon le modèle exporté
            case EAST:
            case WEST:
            default: return SHAPE_NORTH;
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