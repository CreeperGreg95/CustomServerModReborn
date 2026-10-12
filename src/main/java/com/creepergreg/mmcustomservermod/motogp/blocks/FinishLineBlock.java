package com.creepergreg.mmcustomservermod.motogp.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import java.util.*;

public class FinishLineBlock extends Block {

    public FinishLineBlock(Properties properties) { super(properties); }

    @Override
    public void onPlace(BlockState state, World world, BlockPos pos, BlockState oldState, boolean isMoving) {
        if (!world.isClientSide) world.getBlockTicks().scheduleTick(pos, this, 1);
    }

    @Override
    public void tick(BlockState state, ServerWorld world, BlockPos pos, Random rand) {
        // On ne fait plus rien ici, c'est désormais purement décoratif ou un repère physique.
        // La gestion du temps est 100% dans SectorManager via les SectorGateBlock.

        world.getBlockTicks().scheduleTick(pos, this, 20); // Augmenté à 20 (1 seconde) pour économiser les ressources serveur
    }
}