package com.creepergreg.mmcustomservermod.motogp.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

import java.util.Random;

public class FinishLineBlock extends Block {

    public FinishLineBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void onPlace(BlockState state, World world, BlockPos pos, BlockState oldState, boolean isMoving) {
        if (!world.isClientSide) {
            GateSweepDetector.register((ServerWorld) world, pos, true);
            world.getBlockTicks().scheduleTick(pos, this, 1);
        }
    }

    @Override
    public void tick(BlockState state, ServerWorld world, BlockPos pos, Random rand) {
        GateSweepDetector.register(world, pos, true);
        world.getBlockTicks().scheduleTick(pos, this, 1);
    }
}
