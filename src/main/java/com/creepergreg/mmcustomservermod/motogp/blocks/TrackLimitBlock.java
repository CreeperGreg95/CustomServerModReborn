package com.creepergreg.mmcustomservermod.motogp.blocks;

import com.creepergreg.mmcustomservermod.motogp.logic.TrackLimitManager;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class TrackLimitBlock extends Block {

    public TrackLimitBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void stepOn(World world, BlockPos pos, Entity entity) {
        super.stepOn(world, pos, entity);

        if (!world.isClientSide && entity instanceof ServerPlayerEntity) {
            TrackLimitManager.onPlayerTriggerTrackLimit((ServerPlayerEntity) entity);
        }
    }
}