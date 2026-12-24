package com.chesy.atomworks.content.fusion;

import com.chesy.atomworks.client.MachineSounds;
import com.chesy.atomworks.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/** Sounds and particles of a finished reactor, client only. */
final class FusionEffects {
    private static final int COILS = 8;
    private static final float PIXEL = 1 / 16f;

    private FusionEffects() {
    }

    static void tick(FusionControllerBlockEntity entity) {
        FusionVisuals visuals = entity.visuals();
        float power = visuals.power(1);
        if (power > 0.01f) {
            MachineSounds.loop(entity, ModSounds.FUSION_LOOP, 0.25f + 0.75f * power, 0.6f + 0.4f * power + 0.15f * visuals.flash(1));
        }
        if (entity.phase() == FusionControllerBlockEntity.Phase.BURNING && entity.isUnstable()) {
            MachineSounds.loop(entity, ModSounds.REACTOR_ALARM, 0.8f, 1);
        }
        Level level = entity.getLevel();
        RandomSource random = level.random;
        if (visuals.takeIgnition()) {
            burst(entity, 60, ParticleTypes.ELECTRIC_SPARK, 0.5f);
            burst(entity, 24, ParticleTypes.END_ROD, 0.12f);
        }
        if (visuals.takeCollapse()) {
            burst(entity, 40, ParticleTypes.ELECTRIC_SPARK, 0.35f);
        }
        if (entity.phase() == FusionControllerBlockEntity.Phase.COOLDOWN && random.nextInt(4) == 0) {
            steam(entity, random);
        }
        if (power > 0.05f && random.nextFloat() < (entity.phase() == FusionControllerBlockEntity.Phase.HEATING ? 0.35f * power : 0.06f) + 0.5f * visuals.shake(1)) {
            spark(entity, random);
        }
    }

    /** Sparks that jump off one of the coils. */
    private static void spark(FusionControllerBlockEntity entity, RandomSource random) {
        float[] segment = FusionPattern.COIL[random.nextInt(FusionPattern.COIL.length)];
        double angle = random.nextInt(COILS) * Math.PI / 4;
        at(entity, ParticleTypes.ELECTRIC_SPARK, angle, segment[1] * PIXEL + 0.05, segment[3] * PIXEL + 0.05, 0.05, 0.1 * random.nextFloat());
    }

    private static void steam(FusionControllerBlockEntity entity, RandomSource random) {
        at(entity, ParticleTypes.CLOUD, random.nextInt(16) * Math.PI / 8, 3.9, 0.95, 0.03, 0.05);
    }

    /** Thrown outward all around the ring. */
    private static void burst(FusionControllerBlockEntity entity, int count, ParticleOptions particle, float speed) {
        for (int i = 0; i < count; i++) {
            at(entity, particle, i * 2 * Math.PI / count, 4.2, 1.7, speed, speed * 0.4);
        }
    }

    private static void at(FusionControllerBlockEntity entity, ParticleOptions particle, double angle, double radius, double height, double outward, double upward) {
        BlockPos center = entity.center();
        Direction front = entity.front();
        double turned = angle + Math.toRadians(front.toYRot() + 180);
        double x = Math.sin(turned);
        double z = -Math.cos(turned);
        entity.getLevel().addParticle(particle, center.getX() + 0.5 + x * radius, center.getY() + height, center.getZ() + 0.5 + z * radius, x * outward, upward, z * outward);
    }
}
