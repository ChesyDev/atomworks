package com.chesy.atomworks.content.gas;

import net.minecraft.util.Mth;

/** Angle in degrees that follows a speed, smooth between ticks. It is wrapped now and then, so it stays exact on machines that run for days. */
final class Spin {
    private static final float WRAP = 3600;

    private final float follow;
    private float speed;
    private float angle;
    private float previous;

    /** Follow is the share of the speed change per tick, 1 has no inertia. */
    Spin(float follow) {
        this.follow = follow;
    }

    void tick(float target) {
        previous = angle;
        speed = Mth.lerp(follow, speed, target);
        angle += speed;
        if (Math.abs(angle) > WRAP) {
            float turns = Math.round(angle / 360) * 360f;
            angle -= turns;
            previous -= turns;
        }
    }

    float angle(float partialTicks) {
        return Mth.lerp(partialTicks, previous, angle);
    }
}
