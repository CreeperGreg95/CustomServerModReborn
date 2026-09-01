package com.creepergreg.mmcustomservermod.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.IBlockReader;

public class PoteauPanneauBlock extends Block {

    // Coordonnées extraites de ton JSON : from [7, 0, 0] to [9, 16, 2]
    protected static final VoxelShape SHAPE = Block.box(7.0D, 0.0D, 0.0D, 9.0D, 16.0D, 2.0D);

    public PoteauPanneauBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader worldIn, BlockPos pos, ISelectionContext context) {
        return SHAPE;
    }
}