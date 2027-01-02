package com.chesy.atomworks.content.electric;

import com.chesy.atomworks.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** Numbers that the electric machines share. */
public final class Electricity {
    /** Stress units for one FE per tick when nothing is lost. */
    public static final int UNITS_PER_FE = 32;
    /** Share that is left after each change between rotation and electricity. */
    public static final float EFFICIENCY = 0.9f;
    /** Stress units per RPM of the generator and the motor. */
    public static final int LOAD = 128;

    private Electricity() {
    }

    /** FE per tick that a generator makes from this many stress units. */
    public static float fromUnits(float units) {
        return units / UNITS_PER_FE * EFFICIENCY;
    }

    /** FE per tick that a motor needs for this many stress units. */
    public static float forUnits(float units) {
        return units / UNITS_PER_FE / EFFICIENCY;
    }

    /** Sends energy into the block next to this one. */
    static int push(Level level, BlockPos pos, Direction side, EnergyBuffer from, int limit) {
        int offer = from.remove(limit, true);
        if (offer <= 0 || !level.isLoaded(pos.relative(side))) {
            return 0;
        }
        EnergyPort target = Services.STORAGE.energy(level, pos.relative(side), side.getOpposite());
        return target == null || !target.canInsert() ? 0 : from.remove(target.insert(offer, false), false);
    }

    public static String format(float amount) {
        return String.format("%,d FE", Math.round(amount));
    }

    public static String rate(float amount) {
        return format(amount) + "/t";
    }
}
