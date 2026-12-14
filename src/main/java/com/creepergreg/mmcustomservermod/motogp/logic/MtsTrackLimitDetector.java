package com.creepergreg.mmcustomservermod.motogp.logic;

import com.creepergreg.mmcustomservermod.motogp.blocks.MotoGPBlocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Détecteur de Track Limits côté serveur.
 * Fonctionne sur véhicule Immersive Vehicles / MTS si présent, ET à pied / entité vanilla en secours.
 */
@Mod.EventBusSubscriber(modid = "minecraftmodde", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MtsTrackLimitDetector {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final String MTS_MOD_ID = "mts";
    private static final int SCAN_INTERVAL_TICKS = 4;

    private static final Map<UUID, Contact> CONTACTS = new HashMap<>();
    private static final class Contact {
        final boolean wasOutside,wasInPits,xAxis; final double before,plane;
        Contact(boolean outside,boolean inPits,boolean xAxis,double before,double plane) {
            this.wasOutside=outside;this.wasInPits=inPits;this.xAxis=xAxis;this.before=before;this.plane=plane;
        }
    }
    private static final Map<UUID, double[]> LAST_POSITION = new HashMap<>();

    private static boolean mtsReflectionInitialized = false;
    private static boolean mtsReflectionAvailable = false;
    private static Method getWrapperForMethod;
    private static Method getEntityRidingMethod;
    private static Class<?> partSeatClass;
    private static Field vehicleOnField;
    private static Field positionField;
    private static Field posXField;
    private static Field posYField;
    private static Field posZField;

    private MtsTrackLimitDetector() {}
    public static void resetSamples(){CONTACTS.clear();LAST_POSITION.clear();}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayerEntity)) return;

        ServerPlayerEntity player = (ServerPlayerEntity) event.player;
        UUID id = player.getUUID();
        if (!(player.level instanceof ServerWorld) || !RaceSafetyManager.eligible(id)) {
            CONTACTS.remove(id);
            LAST_POSITION.remove(id);
            return;
        }
        if (RaceStateManager.INSTANCE.getCurrentPhase() != RacePhase.RACE) {
            CONTACTS.remove(id);
            LAST_POSITION.remove(id);
            return;
        }
        if (CircuitFlagManager.isRedFlagActive()) {
            CONTACTS.remove(id);
            LAST_POSITION.remove(id);
            return;
        }
        if (player.level.getGameTime() % SCAN_INTERVAL_TICKS != 0) return;

        double[] pos = null;
        if (ModList.get().isLoaded(MTS_MOD_ID)) {
            pos = getMtsVehiclePosition(player);
        }
        if (pos == null) {
            Entity target = player;
            while (target.getVehicle() != null) target = target.getVehicle();
            pos = new double[]{target.getX(), target.getY(), target.getZ()};
        }

        ServerWorld world = (ServerWorld) player.level;
        double x = pos[0];
        double y = pos[1];
        double z = pos[2];
        Entity root = player;
        while (root.getVehicle() != null) root = root.getVehicle();
        double radius = root == player ? 0.15D : Math.min(1.5D, root.getBbWidth() * 0.45D);
        double[] previous = LAST_POSITION.put(id, new double[]{x, y, z});
        double distance = previous == null ? 0 : Math.sqrt((x-previous[0])*(x-previous[0]) + (z-previous[2])*(z-previous[2]));
        // Bound teleport cost; sample the entire movement at quarter-block intervals.
        int steps = previous == null || distance > 32 ? 1 : Math.max(1, (int)Math.ceil(distance * 4));
        if(previous==null || distance>32D) {CONTACTS.remove(id);return;}
        BlockPos first=null;
        for(int step=0;step<=steps && first==null;step++) {
            double t=(double)step/steps;
            first=findLimit(world,previous[0]+(x-previous[0])*t,previous[1]+(y-previous[1])*t,previous[2]+(z-previous[2])*t,radius);
        }
        boolean touching=findLimit(world,x,y,z,radius)!=null;
        Contact contact=CONTACTS.get(id);
        if(contact==null && first!=null && distance>0.02D) {
            int alongX=(isLimit(world,first.east())?1:0)+(isLimit(world,first.west())?1:0);
            int alongZ=(isLimit(world,first.north())?1:0)+(isLimit(world,first.south())?1:0);
            boolean xAxis=alongZ>alongX || (alongX==alongZ && Math.abs(x-previous[0])>=Math.abs(z-previous[2]));
            double plane=xAxis?first.getX()+0.5D:first.getZ()+0.5D;
            double before=xAxis?previous[0]:previous[2];
            if(Math.abs(before-plane)<0.00001D) before=plane-Math.signum(xAxis?x-previous[0]:z-previous[2])*0.001D;
            // Touching/standing on the track-limit block is not an excursion.
            // Record the approach and decide only after the player clears it.
            contact=new Contact(RaceSafetyManager.isOutside(id),RaceSafetyManager.inPits(id),xAxis,before,plane);
            CONTACTS.put(id,contact);
        }
        if(contact!=null && !touching) {
            boolean crossed=RaceSafetyRules.crossed(contact.before,contact.xAxis?x:z,contact.plane);
            if (contact.wasInPits) {
                if (crossed) RaceSafetyManager.pitLaneTrackLimit(player);
            } else {
                RaceSafetyManager.outside(player,RaceSafetyRules.outsideAfterContact(contact.wasOutside,crossed));
            }
            CONTACTS.remove(id);
        }
    }

    private static boolean isLimit(ServerWorld world,BlockPos pos) { return world.hasChunkAt(pos) && world.getBlockState(pos).getBlock()==MotoGPBlocks.TRACK_LIMIT.get(); }
    private static BlockPos findLimit(ServerWorld world,double x,double y,double z,double radius) {
        for(double dx:new double[]{-radius,0,radius}) for(double dz:new double[]{-radius,0,radius}) for(int dy=-1;dy<=0;dy++) {
            BlockPos pos=new BlockPos(x+dx,y+dy,z+dz);if(isLimit(world,pos))return pos;
        }
        return null;
    }

    private static boolean ensureMtsReflection() {
        if (mtsReflectionInitialized) {
            return mtsReflectionAvailable;
        }
        mtsReflectionInitialized = true;
        try {
            Class<?> wrapperEntityClass = Class.forName("mcinterface1165.WrapperEntity");
            for (Method m : wrapperEntityClass.getMethods()) {
                if (Modifier.isStatic(m.getModifiers())
                        && m.getName().equals("getWrapperFor")
                        && m.getParameterCount() == 1
                        && m.getParameterTypes()[0].isAssignableFrom(ServerPlayerEntity.class)) {
                    getWrapperForMethod = m;
                    break;
                }
            }
            if (getWrapperForMethod == null) {
                throw new NoSuchMethodException("WrapperEntity.getWrapperFor compatible with ServerPlayerEntity not found");
            }

            getEntityRidingMethod = wrapperEntityClass.getMethod("getEntityRiding");
            partSeatClass = Class.forName("minecrafttransportsimulator.entities.instances.PartSeat");
            vehicleOnField = partSeatClass.getField("vehicleOn");

            Class<?> vehicleClass = Class.forName("minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics");
            positionField = vehicleClass.getField("position");

            Class<?> point3dClass = positionField.getType();
            posXField = point3dClass.getField("x");
            posYField = point3dClass.getField("y");
            posZField = point3dClass.getField("z");

            mtsReflectionAvailable = true;
        } catch (Throwable t) {
            LOGGER.warn("[MtsTrackLimitDetector] Impossible d'initialiser le pont MTS par réflexion, détection MTS désactivée.", t);
            mtsReflectionAvailable = false;
        }
        return mtsReflectionAvailable;
    }

    static double[] getMtsVehiclePosition(ServerPlayerEntity player) {
        if (!ensureMtsReflection()) {
            return null;
        }
        try {
            Object wrapper = getWrapperForMethod.invoke(null, player);
            if (wrapper == null) return null;

            Object ridden = getEntityRidingMethod.invoke(wrapper);
            if (ridden == null || !partSeatClass.isInstance(ridden)) return null;

            Object vehicle = vehicleOnField.get(ridden);
            if (vehicle == null) return null;

            Object position = positionField.get(vehicle);
            if (position == null) return null;

            double x = ((Number) posXField.get(position)).doubleValue();
            double y = ((Number) posYField.get(position)).doubleValue();
            double z = ((Number) posZField.get(position)).doubleValue();
            return new double[]{x, y, z};
        } catch (Throwable t) {
            LOGGER.warn("[MtsTrackLimitDetector] Erreur lors de la lecture de la position du véhicule MTS.", t);
            return null;
        }
    }
}
