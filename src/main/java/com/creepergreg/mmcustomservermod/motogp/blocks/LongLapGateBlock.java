package com.creepergreg.mmcustomservermod.motogp.blocks;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import java.util.Random;

/** A swept-crossing checkpoint that serves one pending Long Lap Penalty. */
public final class LongLapGateBlock extends Block {
    private static final VoxelShape PLATE = Block.box(0, 0, 0, 16, 1, 16);

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        return PLATE;
    }

    public LongLapGateBlock(AbstractBlock.Properties properties) { super(properties); }
    @Override public void onPlace(BlockState state, World world, BlockPos pos, BlockState oldState, boolean moving) {
        if (!world.isClientSide) {
            GateSweepDetector.registerLongLap((ServerWorld) world, pos);
            world.getBlockTicks().scheduleTick(pos, this, 1);
        }
    }
    @Override public void tick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        GateSweepDetector.registerLongLap(world, pos);
        world.getBlockTicks().scheduleTick(pos, this, 1);
    }
}
