package com.chesy.atomworks.content.accelerator;

import net.createmod.catnip.outliner.Outliner;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

/** Sounds, particles and outlines of the accelerator, client only. */
final class BeamEffects {
    private static final int WARNING = 0xFF5D6C;

    private BeamEffects() {
    }

    static void tick(IonInjectorBlockEntity injector) {
    }

    static void burst(CollisionChamberBlockEntity chamber) {
    }

    /** Red box around the place where the ring is not complete. */
    static void outline(BlockPos pos) {
        Outliner.getInstance().showAABB("atomworks_ring_problem", new AABB(pos)).colored(WARNING).lineWidth(1 / 16f);
    }
}
