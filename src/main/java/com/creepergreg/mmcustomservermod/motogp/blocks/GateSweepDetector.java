package com.creepergreg.mmcustomservermod.motogp.blocks;

import com.creepergreg.mmcustomservermod.motogp.logic.SectorManager;
import com.creepergreg.mmcustomservermod.motogp.tileentity.SectorGateTileEntity;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

import java.util.*;

/**
 * Detection centralisee a la FIN du tick monde : le deplacement du vehicule
 * est connu, et les passages dans un meme tick sont tries geometriquement.
 */
public final class GateSweepDetector {
    private GateSweepDetector() {}

    private static final Map<ServerWorld, Map<BlockPos, Boolean>> GATES = new WeakHashMap<>();
    private static final Map<ServerWorld, Map<UUID, Sample>> SAMPLES = new WeakHashMap<>();

    static {
        MinecraftForge.EVENT_BUS.addListener(GateSweepDetector::onWorldTick);
    }

    private static final class Sample {
        long tick;
        int entityId;
        AxisAlignedBB box;
        Sample(long tick, int entityId, AxisAlignedBB box) {
            this.tick = tick;
            this.entityId = entityId;
            this.box = box;
        }
    }

    private static final class Crossing {
        final double progress;
        final int sector;
        final boolean exit;
        Crossing(double progress, int sector, boolean exit) {
            this.progress = progress;
            this.sector = sector;
            this.exit = exit;
        }
    }

    /** Appele par les blocs actifs; false = secteur, true = finish. */
    public static void register(ServerWorld world, BlockPos pos, boolean finish) {
        GATES.computeIfAbsent(world, w -> new HashMap<>()).put(pos.immutable(), finish);
    }

    private static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.world instanceof ServerWorld)) return;
        ServerWorld world = (ServerWorld) event.world;
        long tick = world.getGameTime();
        Map<BlockPos, Boolean> gates = GATES.get(world);
        if (gates == null || gates.isEmpty()) return;
        Map<UUID, Sample> samples = SAMPLES.computeIfAbsent(world, w -> new HashMap<>());
        Set<UUID> online = new HashSet<>();

        for (PlayerEntity candidate : world.players()) {
            if (!(candidate instanceof ServerPlayerEntity)) continue;
            ServerPlayerEntity player = (ServerPlayerEntity) candidate;
            UUID uuid = player.getUUID();
            online.add(uuid);
            Entity moving = player;
            while (moving.getVehicle() != null) moving = moving.getVehicle();
            AxisAlignedBB current = moving.getBoundingBox();
            int entityId = moving.getId();
            Sample last = samples.get(uuid);
            if (last != null && last.entityId == entityId && last.tick == tick - 1) {
                List<Crossing> found = new ArrayList<>();
                Iterator<Map.Entry<BlockPos, Boolean>> it = gates.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<BlockPos, Boolean> entry = it.next();
                    BlockPos pos = entry.getKey();
                    // Ne pas charger de chunk pour un portique enregistre auparavant.
                    if (!world.hasChunkAt(pos)) continue;
                    BlockState state = world.getBlockState(pos);
                    boolean finish = entry.getValue();
                    if (finish ? !(state.getBlock() instanceof FinishLineBlock)
                            : !(state.getBlock() instanceof SectorGateBlock)) {
                        it.remove();
                        continue;
                    }
                    int sector;
                    boolean exit;
                    AxisAlignedBB target;
                    if (finish) {
                        sector = 4;
                        exit = true;
                        target = new AxisAlignedBB(pos.getX() - 0.5, pos.getY(), pos.getZ() - 0.5,
                                pos.getX() + 1.5, pos.getY() + 5.0, pos.getZ() + 1.5);
                    } else {
                        TileEntity te = world.getBlockEntity(pos);
                        if (!(te instanceof SectorGateTileEntity)) continue;
                        SectorGateTileEntity gate = (SectorGateTileEntity) te;
                        sector = gate.getSectorId();
                        exit = gate.isExit();
                        target = new AxisAlignedBB(pos.getX() - 0.8, pos.getY() - 0.5, pos.getZ() - 0.8,
                                pos.getX() + 1.8, pos.getY() + 4.5, pos.getZ() + 1.8);
                    }
                    // Declenchement a l'entree du volume uniquement, non a chaque tick de contact.
                    if (last.box.intersects(target)) continue;
                    double progress = sweptEntry(last.box, current, target);
                    if (!Double.isNaN(progress)) found.add(new Crossing(progress, sector, exit));
                }
                found.sort(Comparator.comparingDouble(c -> c.progress));
                Set<String> emitted = new HashSet<>();
                for (Crossing crossing : found) {
                    // La finish line et une sortie S4 peuvent occuper le meme emplacement.
                    String key = crossing.sector + ":" + crossing.exit;
                    if (emitted.add(key)) {
                        SectorManager.onPlayerPassGate(player, crossing.sector, crossing.exit);
                    }
                }
            }
            samples.put(uuid, new Sample(tick, entityId, current));
        }
        samples.keySet().retainAll(online);
    }

    /** Temps de premier contact d'un AABB translate avec un AABB fixe, [0,1]. */
    private static double sweptEntry(AxisAlignedBB from, AxisAlignedBB to, AxisAlignedBB target) {
        double[] starts = {from.minX, from.minY, from.minZ};
        double[] ends = {to.minX, to.minY, to.minZ};
        double[] min = {target.minX, target.minY, target.minZ};
        double[] max = {target.maxX, target.maxY, target.maxZ};
        double[] sizes = {from.maxX - from.minX, from.maxY - from.minY, from.maxZ - from.minZ};
        double t0 = 0.0, t1 = 1.0;
        for (int axis = 0; axis < 3; axis++) {
            double delta = ends[axis] - starts[axis];
            double low = min[axis] - sizes[axis];
            double high = max[axis];
            if (Math.abs(delta) < 1e-9) {
                if (starts[axis] > high || starts[axis] < low) return Double.NaN;
            } else {
                double a = (low - starts[axis]) / delta;
                double b = (high - starts[axis]) / delta;
                t0 = Math.max(t0, Math.min(a, b));
                t1 = Math.min(t1, Math.max(a, b));
                if (t0 > t1) return Double.NaN;
            }
        }
        return t0 >= 0.0 && t0 <= 1.0 ? t0 : Double.NaN;
    }
}
