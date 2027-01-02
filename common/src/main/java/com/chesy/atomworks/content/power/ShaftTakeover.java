package com.chesy.atomworks.content.power;

import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;

/**
 * Tells a generator when to take over a shaft that lost its faster source. Create would do that in the next tick, but then a gearshift
 * that turns the line around meets the old direction and breaks something. After a short wait the generator has seen the new direction.
 */
public final class ShaftTakeover {
    private static final int DELAY = 4;

    private int ticks;

    public boolean isDue(GeneratingKineticBlockEntity entity) {
        if (Math.abs(entity.getTheoreticalSpeed()) >= Math.abs(entity.getGeneratedSpeed())) {
            ticks = 0;
            return false;
        }
        return ++ticks % DELAY == 0;
    }
}
