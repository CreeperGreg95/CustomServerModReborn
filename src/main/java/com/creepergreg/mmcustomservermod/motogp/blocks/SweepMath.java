package com.creepergreg.mmcustomservermod.motogp.blocks;
import net.minecraft.util.math.AxisAlignedBB;
public final class SweepMath {
    public static double entry(AxisAlignedBB from, AxisAlignedBB to, AxisAlignedBB target) {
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
