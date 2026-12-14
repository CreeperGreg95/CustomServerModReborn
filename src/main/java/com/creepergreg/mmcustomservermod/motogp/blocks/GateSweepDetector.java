package com.creepergreg.mmcustomservermod.motogp.blocks;

import com.creepergreg.mmcustomservermod.motogp.logic.SectorManager;
import com.creepergreg.mmcustomservermod.motogp.logic.RaceSpeedometer;
import com.creepergreg.mmcustomservermod.motogp.logic.RaceSafetyManager;
import com.creepergreg.mmcustomservermod.motogp.tileentity.SectorGateTileEntity;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Detection centralisee a la FIN du tick monde : le deplacement du vehicule
 * est connu, et les passages dans un meme tick sont tries geometriquement.
 */
@Mod.EventBusSubscriber(modid = "minecraftmodde")
public final class GateSweepDetector {
    private GateSweepDetector() {}

    private enum Gate { SECTOR, FINISH, PIT, LONG_LAP }
    private static final Map<ServerWorld, Map<BlockPos, Gate>> GATES = new WeakHashMap<>();
    private static final Map<ServerWorld, Map<UUID, Sample>> SAMPLES = new WeakHashMap<>();

    private static final class Sample {
        long tick;
        int entityId;
        AxisAlignedBB box;
        final RaceSpeedometer speedometer;
        Sample(long tick, int entityId, AxisAlignedBB box, RaceSpeedometer speedometer) {
            this.tick = tick;
            this.entityId = entityId;
            this.box = box;
            this.speedometer = speedometer;
        }
    }

    private static final class Crossing {
        final double progress;
        final int sector;
        final boolean exit;
        final AxisAlignedBB target;
        Crossing(double progress, int sector, boolean exit, AxisAlignedBB target) {
            this.progress = progress;
            this.sector = sector;
            this.exit = exit;
            this.target = target;
        }
    }

    /** Appele par les blocs actifs; false = secteur, true = finish. */
    public static void register(ServerWorld world, BlockPos pos, boolean finish) {
        GATES.computeIfAbsent(world, w -> new HashMap<>()).put(pos.immutable(), finish ? Gate.FINISH : Gate.SECTOR);
    }

    public static void registerPit(ServerWorld world, BlockPos pos) {
        GATES.computeIfAbsent(world, w -> new HashMap<>()).put(pos.immutable(), Gate.PIT);
    }

    public static void registerLongLap(ServerWorld world, BlockPos pos) {
        GATES.computeIfAbsent(world, w -> new HashMap<>()).put(pos.immutable(), Gate.LONG_LAP);
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.world instanceof ServerWorld)) return;
        ServerWorld world = (ServerWorld) event.world;
        long tick = world.getGameTime();
        Map<BlockPos, Gate> gates = GATES.getOrDefault(world, Collections.emptyMap());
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
            RaceSpeedometer speedometer = last == null ? new RaceSpeedometer() : last.speedometer;
            int speed = speedometer.sample(player, moving, tick);
            if (!gates.isEmpty() && last != null && last.entityId == entityId && last.tick == tick - 1
                    && current.getCenter().distanceToSqr(last.box.getCenter()) < 4096D) {
                List<Crossing> found = new ArrayList<>();
                Iterator<Map.Entry<BlockPos, Gate>> it = gates.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<BlockPos, Gate> entry = it.next();
                    BlockPos pos = entry.getKey();
                    // Ne pas charger de chunk pour un portique enregistre auparavant.
                    if (!world.hasChunkAt(pos)) continue;
                    BlockState state = world.getBlockState(pos);
                    Gate type = entry.getValue();
                    if ((type == Gate.FINISH && !(state.getBlock() instanceof FinishLineBlock))
                            || (type == Gate.SECTOR && !(state.getBlock() instanceof SectorGateBlock))
                            || (type == Gate.PIT && !(state.getBlock() instanceof PitLaneGateBlock))
                            || (type == Gate.LONG_LAP && !(state.getBlock() instanceof LongLapGateBlock))) {
                        it.remove();
                        continue;
                    }
                    int sector;
                    boolean exit;
                    AxisAlignedBB target;
                    if (type != Gate.PIT && !RaceSafetyManager.eligible(uuid)) continue;
                    if (type == Gate.LONG_LAP) {
                        sector = -1; exit = false;
                        target = new AxisAlignedBB(pos.getX() - 0.8, pos.getY() - 0.5, pos.getZ() - 0.8,
                                pos.getX() + 1.8, pos.getY() + 4.5, pos.getZ() + 1.8);
                    } else if (type == Gate.PIT) {
                        sector = 0; // Les stands et les secteurs partagent le même ordre de passage.
                        exit = !state.getValue(PitLaneGateBlock.ENTRY);
                        target = new AxisAlignedBB(pos.getX() - 0.8, pos.getY() - 0.5, pos.getZ() - 0.8,
                                pos.getX() + 1.8, pos.getY() + 4.5, pos.getZ() + 1.8);
                    } else if (type == Gate.FINISH) {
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
                    if (!Double.isNaN(progress)) found.add(new Crossing(progress, sector, exit, target));
                }
                found.sort(Comparator.comparingDouble((Crossing c) -> c.progress)
                        .thenComparingInt(c -> c.sector == 0 ? 0 : c.exit ? 1 : 2));
                normalizeOverlappingSectorBoundaries(found);
                Set<String> emitted = new HashSet<>();
                for (Crossing crossing : found) {
                    // La finish line et une sortie S4 peuvent occuper le meme emplacement.
                    String key = crossing.sector + ":" + crossing.exit;
                    if (emitted.add(key)) {
                        if (crossing.sector == 0) RaceSafetyManager.pit(player, !crossing.exit);
                        else if (crossing.sector == -1) com.creepergreg.mmcustomservermod.motogp.logic.PenaltyManager.validateLLP(player);
                        else SectorManager.onPlayerPassGate(player, crossing.sector, crossing.exit);
                    }
                }
            }
            // Check after applying the gate transitions so the exit tick is exempt.
            RaceSafetyManager.enforcePitLaneSpeed(player, speed);
            samples.put(uuid, new Sample(tick, entityId, current, speedometer));
        }
        samples.keySet().retainAll(online);
    }

    /** Temps de premier contact d'un AABB translate avec un AABB fixe, [0,1]. */
    public static double sweptEntry(AxisAlignedBB from,AxisAlignedBB to,AxisAlignedBB target) { return SweepMath.entry(from,to,target); }

    /**
     * Les portiques sont volontairement plus larges que leur bloc pour capter les
     * motos. Quand deux secteurs voisins se touchent, cette marge peut faire
     * détecter l'entrée du suivant avant la sortie du précédent. Le SectorManager
     * rejette alors l'entrée car il attend encore la sortie. Si les volumes se
     * chevauchent, on rétablit uniquement l'ordre logique de cette transition.
     */
    private static void normalizeOverlappingSectorBoundaries(List<Crossing> crossings) {
        for (int entryIndex = 0; entryIndex < crossings.size(); entryIndex++) {
            Crossing entry = crossings.get(entryIndex);
            if (entry.sector <= 1 || entry.sector > 4 || entry.exit) continue;
            int previousSector = entry.sector - 1;
            for (int previousIndex = entryIndex + 1; previousIndex < crossings.size(); previousIndex++) {
                Crossing previousExit = crossings.get(previousIndex);
                if (previousExit.sector == previousSector && previousExit.exit
                        && previousExit.target.intersects(entry.target)) {
                    crossings.remove(previousIndex);
                    crossings.add(entryIndex, previousExit);
                    entryIndex++;
                    break;
                }
            }
        }
    }
}
