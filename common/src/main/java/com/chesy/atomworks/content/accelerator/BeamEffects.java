package com.chesy.atomworks.content.accelerator;

import com.chesy.atomworks.client.MachineSounds;
import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.registry.ModSounds;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Sounds, particles and outlines of the accelerator, client only. */
final class BeamEffects {
    private static final int WARNING = 0xFF5D6C;
    private static final double HEARING_RANGE = 20;
    private static final double SPARK_RANGE = 14;
    private static final int BURST_SPARKS = 36;

    private BeamEffects() {
    }

    static void tick(IonInjectorBlockEntity injector) {
        Level level = injector.getLevel();
        if (level != Minecraft.getInstance().level || !injector.isRunning()) {
            return;
        }
        MachineSounds.loop(injector, ModSounds.ELECTROLYZER_HUM, 0.35f, 0.6f + 0.5f * injector.energyFraction());
        Vec3 ear = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        if (injector.nextPulse()) {
            pulse(injector, level, ear);
        }
        bendSparks(injector, level, ear);
    }

    /** The pulse is heard at the closest part of the ring, it gets higher with the energy. */
    private static void pulse(IonInjectorBlockEntity injector, Level level, Vec3 ear) {
        BeamRing ring = injector.ring();
        BlockPos closest = null;
        double best = HEARING_RANGE * HEARING_RANGE;
        for (int i = 0; i < ring.size(); i++) {
            double distance = ring.pos(i).distToCenterSqr(ear);
            if (distance < best) {
                best = distance;
                closest = ring.pos(i);
            }
        }
        if (closest != null) {
            float pitch = Mth.lerp(Math.min(1, injector.energy() / 250), 0.8f, 1.6f);
            level.playLocalSound(closest, ModSounds.ACCELERATOR_PULSE.get(), SoundSource.BLOCKS, 0.4f, pitch, false);
        }
    }

    /** Particles lose light where the ring bends, small sparks leave the pipe there. */
    private static void bendSparks(IonInjectorBlockEntity injector, Level level, Vec3 ear) {
        BeamTrack track = injector.track();
        if (track == null) {
            return;
        }
        BeamLight light = null;
        for (int cell : track.bends) {
            BlockPos pos = track.ring.pos(cell);
            if (pos.distToCenterSqr(ear) > SPARK_RANGE * SPARK_RANGE) {
                continue;
            }
            light = light == null ? injector.light(1) : light;
            light.at(cell + 0.5f);
            if (light.core < 0.45f || level.random.nextFloat() > 0.6f) {
                continue;
            }
            int at = BeamTrack.index(cell, BeamTrack.STEPS / 2);
            float out = -track.turn[cell];
            double nx = track.dz[at] * out;
            double nz = -track.dx[at] * out;
            BlockPos start = injector.getBlockPos();
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, start.getX() + track.x[at] + nx * 0.25, start.getY() + track.y[at], start.getZ() + track.z[at] + nz * 0.25,
                nx * 0.5 + track.dx[at] * 0.4, level.random.nextGaussian() * 0.12, nz * 0.5 + track.dz[at] * 0.4);
        }
    }

    /** Two rings of sparks and a cloud in the colour of the new element. */
    static void burst(CollisionChamberBlockEntity chamber) {
        Level level = chamber.getLevel();
        RandomSource random = level.random;
        Vec3 center = Vec3.atCenterOf(chamber.getBlockPos());
        boolean alongX = chamber.getBlockState().getValue(CollisionChamberBlock.AXIS) == Direction.Axis.X;
        Element element = chamber.burstElement();
        for (int i = 0; i < BURST_SPARKS; i++) {
            float angle = i * Mth.TWO_PI / BURST_SPARKS;
            double a = Mth.cos(angle);
            double b = Mth.sin(angle);
            level.addParticle(ParticleTypes.END_ROD, center.x + a * 0.6, center.y, center.z + b * 0.6, a * 0.28, 0.01, b * 0.28);
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, center.x + (alongX ? 0 : a * 0.6), center.y + b * 0.6, center.z + (alongX ? a * 0.6 : 0),
                alongX ? 0 : a * 1.6, b * 1.6, alongX ? a * 1.6 : 0);
        }
        if (element == null) {
            return;
        }
        DustParticleOptions dust = new DustParticleOptions(Vec3.fromRGB24(element.color).toVector3f(), 1.3f);
        for (int i = 0; i < BURST_SPARKS; i++) {
            Vec3 way = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            Vec3 from = center.add(way.scale(0.5 + random.nextFloat() * 0.4));
            level.addParticle(dust, from.x, from.y, from.z, way.x * 2, way.y * 2, way.z * 2);
        }
        level.playLocalSound(chamber.getBlockPos(), ModSounds.CRYSTAL_CHIME.get(), SoundSource.BLOCKS, 0.8f, 1.2f, false);
    }

    /** Red box around the place where the ring is not complete. */
    static void outline(BlockPos pos) {
        Outliner.getInstance().showAABB("atomworks_ring_problem", new AABB(pos)).colored(WARNING).lineWidth(1 / 16f);
    }
}
