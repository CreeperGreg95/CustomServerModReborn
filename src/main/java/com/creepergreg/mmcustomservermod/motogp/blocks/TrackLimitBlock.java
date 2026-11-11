package com.creepergreg.mmcustomservermod.motogp.blocks;

import com.creepergreg.mmcustomservermod.motogp.logic.TrackLimitManager;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Détection par le véhicule, jamais par les pas d'un joueur. */
public class TrackLimitBlock extends Block {

    public TrackLimitBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void stepOn(World world, BlockPos pos, Entity entity) {
        super.stepOn(world, pos, entity);
        if (world.isClientSide || entity instanceof ServerPlayerEntity) return;

        // Si le véhicule est une Entity Minecraft et touche le bloc,
        // détecter son pilote sans compter les joueurs qui marchent à pied.
        for (Entity passenger : entity.getPassengers()) {
            if (passenger instanceof ServerPlayerEntity) {
                TrackLimitManager.onPlayerTriggerTrackLimit((ServerPlayerEntity) passenger);
            }
        }
    }
}
