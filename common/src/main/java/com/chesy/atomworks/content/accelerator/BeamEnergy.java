package com.chesy.atomworks.content.accelerator;

/** All numbers of the accelerator in one place. Energies are in MeV, docs/ACCELERATOR.md explains them. */
public final class BeamEnergy {
    public static final int FULL_SPEED = 256;
    public static final float PER_BLOCK = 1.5f;
    public static final float PER_MAGNET = 5;
    /** Helium in mB that one magnet uses per interval while the beam runs. */
    public static final int HELIUM_USE = 1;
    public static final int HELIUM_INTERVAL = 40;

    private BeamEnergy() {
    }

    /** Highest energy a ring can reach. Speed counts in both directions. */
    public static float strongest(float speed, int blocks, int coldMagnets) {
        return Math.min(Math.abs(speed), FULL_SPEED) / FULL_SPEED * (PER_BLOCK * blocks + PER_MAGNET * coldMagnets);
    }

    /** Energy the beam gains per tick. The duration of a recipe is the time a ring needs that is just strong enough. */
    public static float gain(float strongest, int duration) {
        return strongest / Math.max(1, duration);
    }

    /** Speed of the particle bunches in blocks per tick, only for the eyes. */
    public static float bunchSpeed(float energy) {
        return 0.3f + 2.1f * Math.min(1, energy / 220);
    }
}
