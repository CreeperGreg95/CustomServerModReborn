package com.creepergreg.mmcustomservermod.motogp.logic;

import com.creepergreg.mmcustomservermod.motogp.blocks.MotoGPBlocks;
import mcinterface1165.WrapperEntity;
import minecrafttransportsimulator.entities.components.AEntityB_Existing;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.entities.instances.PartSeat;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.TickEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Immersive Vehicles / Minecraft Transport Simulator 24.0.0 adapter.
 * Run only on the logical server. No client-only rendering classes are referenced.
 */
@Mod.EventBusSubscriber(modid = "minecraftmodde", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MtsTrackLimitDetector {
    private static final int SCAN_INTERVAL_TICKS = 4;
    // Check strictly under the vehicle's reference point rather than adjacent track blocks.
    private static final Map<UUID, Boolean> ON_LIMIT = new HashMap<>();
    private static final Map<UUID, double[]> LAST_POSITION = new HashMap<>();

    private MtsTrackLimitDetector() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayerEntity)) return;
        ServerPlayerEntity player = (ServerPlayerEntity) event.player;
        UUID id = player.getUUID();
        if (!(player.level instanceof ServerWorld) || !GPManager.isHudVisible()) {
            ON_LIMIT.remove(id); LAST_POSITION.remove(id);
            return;
        }
        if (RaceStateManager.INSTANCE.getCurrentPhase() != RacePhase.RACE) {
            ON_LIMIT.remove(id); LAST_POSITION.remove(id);
            return;
        }
        if (CircuitFlagManager.isRedFlagActive()) {
            ON_LIMIT.remove(id); LAST_POSITION.remove(id);
            return;
        }
        if (player.level.getGameTime() % SCAN_INTERVAL_TICKS != 0) return;

        // A MTS seat is not a vanilla riding entity: query MTS's wrapper instead.
        WrapperEntity wrapper = WrapperEntity.getWrapperFor(player);
        if (wrapper == null) { ON_LIMIT.remove(id); LAST_POSITION.remove(id); return; }
        AEntityB_Existing ridden = wrapper.getEntityRiding();
        if (!(ridden instanceof PartSeat)) { ON_LIMIT.remove(id); LAST_POSITION.remove(id); return; }
        EntityVehicleF_Physics vehicle = ((PartSeat) ridden).vehicleOn;
        if (vehicle == null || vehicle.position == null) { ON_LIMIT.remove(id); LAST_POSITION.remove(id); return; }

        ServerWorld world = (ServerWorld) player.level;
        double x = vehicle.position.x;
        double y = vehicle.position.y;
        double z = vehicle.position.z;
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        int by = (int) Math.floor(y);
        // Only the centre of the vehicle, on the two plausible ground levels.
        // Do not inspect neighbouring blocks: that caused false positives.
        boolean onLimit = false;
        for (int dy = -1; dy <= 0; dy++) {
            BlockPos pos = new BlockPos(bx, by + dy, bz);
            if (world.getBlockState(pos).getBlock() == MotoGPBlocks.TRACK_LIMIT.get()) {
                onLimit = true;
                break;
            }
        }

        double[] previous = LAST_POSITION.put(id, new double[]{x, z});
        boolean moving = previous != null &&
                ((x - previous[0]) * (x - previous[0]) + (z - previous[1]) * (z - previous[1])) > 0.0004D;
        boolean wasOnLimit = Boolean.TRUE.equals(ON_LIMIT.put(id, onLimit));
        // One warning only on a new crossing, never repeatedly while parked.
        if (onLimit && !wasOnLimit && moving) {
            TrackLimitManager.onPlayerTriggerTrackLimit(player);
        }
    }
}
