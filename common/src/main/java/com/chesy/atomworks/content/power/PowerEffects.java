package com.chesy.atomworks.content.power;

import com.chesy.atomworks.client.MachineSounds;
import com.chesy.atomworks.registry.ModSounds;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Particles and sounds of the generators, client only. */
final class PowerEffects {
    private PowerEffects() {
    }

    static void tick(GasTurbineBlockEntity turbine) {
        float spool = turbine.spool(1);
        if (spool < 0.08f) {
            return;
        }
        MachineSounds.loop(turbine, ModSounds.TURBINE_LOOP, 0.5f * spool, 0.6f + 0.5f * spool);
        if (!turbine.isRunning() || spool < 0.4f) {
            return;
        }
        Level level = turbine.getLevel();
        RandomSource random = level.random;
        Direction back = turbine.exhaustSide();
        Vec3 along = Vec3.atLowerCornerOf(back.getNormal());
        Vec3 across = Vec3.atLowerCornerOf(back.getClockWise().getNormal());
        float angle = random.nextFloat() * Mth.TWO_PI;
        Vec3 ring = across.scale(Mth.cos(angle)).add(0, Mth.sin(angle), 0);
        Vec3 center = Vec3.atCenterOf(turbine.getBlockPos());
        if (random.nextInt(3) == 0) {
            HeatParticle.spark(level, center.add(along.scale(0.75)).add(ring.scale(0.22)), along.scale(0.12 + random.nextFloat() * 0.08).add(ring.scale(0.012)),
                0x9FD8FF, 0xFF7A1C, 0.05f, 8 + random.nextInt(6));
        }
        if (random.nextInt(4) == 0) {
            HeatParticle.haze(level, center.add(along.scale(1.05)).add(ring.scale(0.18)), along.scale(0.07).add(0, 0.012, 0), 0xFFE6C8, 0xD8DCE4, 0.13f, 0.26f, 18 + random.nextInt(10));
        }
    }

    static void tick(SteamTurbineBlockEntity stage) {
        SteamTurbineBlockEntity turbine = stage.first();
        if (turbine.output() <= 0) {
            return;
        }
        if (turbine == stage) {
            MachineSounds.loop(turbine, ModSounds.TURBINE_LOOP, 0.5f, 0.5f);
        }
        if (turbine.isVenting() && stage.getLevel().random.nextInt(3) == 0) {
            RandomSource random = stage.getLevel().random;
            Vec3 top = Vec3.atCenterOf(stage.getBlockPos()).add(random.nextDouble() * 0.5 - 0.25, 0.55, random.nextDouble() * 0.5 - 0.25);
            stage.getLevel().addParticle(ParticleTypes.CLOUD, top.x, top.y, top.z, 0, 0.12, 0);
        }
    }

    /** The white plume above a cooling tower. */
    static void tick(CoolingTowerBlockEntity tower) {
        if (!tower.isRunning() || !tower.getLevel().isEmptyBlock(tower.getBlockPos().above())) {
            return;
        }
        RandomSource random = tower.getLevel().random;
        if (random.nextInt(3) == 0) {
            Vec3 top = Vec3.atCenterOf(tower.getBlockPos()).add(random.nextDouble() * 0.5 - 0.25, 0.6, random.nextDouble() * 0.5 - 0.25);
            HeatParticle.haze(tower.getLevel(), top, new Vec3(0, 0.05 + random.nextFloat() * 0.03, 0), 0xF2F6F8, 0xFFFFFF, 0.25f, 0.9f, 50 + random.nextInt(30));
        }
    }

    static void tick(RadioisotopeGeneratorBlockEntity generator) {
        float glow = generator.glow(1);
        Level level = generator.getLevel();
        RandomSource random = level.random;
        if (glow < 0.2f || random.nextFloat() > 0.16f * glow) {
            return;
        }
        float angle = random.nextFloat() * Mth.TWO_PI;
        Vec3 ring = new Vec3(Mth.cos(angle), 0, Mth.sin(angle));
        Vec3 pos = Vec3.atBottomCenterOf(generator.getBlockPos()).add(ring.scale(0.42)).add(0, 0.3 + random.nextFloat() * 0.6, 0);
        Vec3 speed = ring.scale(0.004).add(0, 0.012 + random.nextFloat() * 0.01, 0);
        int color = RadioisotopeGeneratorRenderer.vivid(generator.glowColor());
        if (random.nextInt(3) == 0) {
            HeatParticle.haze(level, pos, speed, 0xFFE0C0, 0xE8E4E0, 0.09f, 0.2f, 24 + random.nextInt(12));
        } else {
            HeatParticle.spark(level, pos, speed, color, 0xFF8A3A, 0.028f, 24 + random.nextInt(16));
        }
    }
}
