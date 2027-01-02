package com.chesy.atomworks.content.nuclear;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** Bubbles in the water of a running vessel, client only. */
final class VesselEffects {
    private VesselEffects() {
    }

    static void tick(ReactorControllerBlockEntity controller) {
        if (!controller.isFormed() || controller.steamRate() < 5 || controller.water().isEmpty()) {
            return;
        }
        RandomSource random = controller.getLevel().random;
        float surface = controller.min().getY() + 1 + (controller.max().getY() - controller.min().getY() - 1) * controller.water().fill();
        int count = Math.min(4, 1 + Math.round(controller.steamRate() / 400));
        for (int i = 0; i < count; i++) {
            double x = Mth.lerp(random.nextDouble(), controller.min().getX() + 1.1, controller.max().getX() - 0.1);
            double z = Mth.lerp(random.nextDouble(), controller.min().getZ() + 1.1, controller.max().getZ() - 0.1);
            controller.getLevel().addParticle(random.nextInt(3) == 0 ? ParticleTypes.WHITE_SMOKE : ParticleTypes.BUBBLE_POP, x, surface + 0.05, z, 0, 0.02, 0);
        }
    }
}
