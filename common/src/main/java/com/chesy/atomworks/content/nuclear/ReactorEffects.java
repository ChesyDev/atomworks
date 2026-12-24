package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.client.MachineSounds;
import com.chesy.atomworks.registry.ModSounds;
import com.simibubi.create.content.kinetics.steamEngine.SteamJetParticleData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Sounds and particles of the reactor, client only. */
final class ReactorEffects {
    private static final Direction[] FIRST_SIDES = {Direction.WEST, Direction.NORTH, Direction.DOWN};

    private ReactorEffects() {
    }

    static void tick(FissionCoreBlockEntity core) {
        float flux = core.flux();
        float temperature = core.temperature();
        if (flux > 0.03f) {
            MachineSounds.loop(core, ModSounds.REACTOR_HUM, 0.15f + 0.45f * Math.min(1, flux), 0.85f + 0.25f * Math.min(1, flux));
        }
        if (temperature >= ReactorRules.ALARM && soundsAlarm(core)) {
            MachineSounds.loop(core, ModSounds.REACTOR_ALARM, core.countdown() > 0 ? 1 : 0.65f, 1);
        }
        RandomSource random = core.getLevel().random;
        if (core.isBoiling() && random.nextInt(4) == 0) {
            vent(core, random, ParticleTypes.WHITE_SMOKE, 0.02);
        }
        if (temperature >= ReactorRules.HOT && random.nextInt(core.countdown() > 0 ? 2 : 6) == 0) {
            vent(core, random, ParticleTypes.LARGE_SMOKE, 0.03);
        }
        if (core.countdown() > 0) {
            vent(core, random, new SteamJetParticleData(1), 0.3);
            if (random.nextInt(3) == 0) {
                vent(core, random, ParticleTypes.LAVA, 0.1);
            }
        }
    }

    /** One alarm per group of hot cores is loud enough. */
    private static boolean soundsAlarm(FissionCoreBlockEntity core) {
        for (Direction direction : FIRST_SIDES) {
            if (core.getLevel().getBlockEntity(core.getBlockPos().relative(direction)) instanceof FissionCoreBlockEntity other && other.temperature() >= ReactorRules.ALARM) {
                return false;
            }
        }
        return true;
    }

    /** Lets something out at the top, or at a free side when a boiler covers the top. */
    private static void vent(FissionCoreBlockEntity core, RandomSource random, ParticleOptions particle, double speed) {
        Level level = core.getLevel();
        BlockPos pos = core.getBlockPos();
        Direction side = level.isEmptyBlock(pos.above()) ? Direction.UP : Direction.Plane.HORIZONTAL.getRandomDirection(random);
        if (!level.getBlockState(pos.relative(side)).getCollisionShape(level, pos.relative(side)).isEmpty()) {
            return;
        }
        Vec3 out = Vec3.atLowerCornerOf(side.getNormal());
        Vec3 along = side == Direction.UP
            ? new Vec3(random.nextDouble() * 0.5 - 0.25, 0, random.nextDouble() * 0.5 - 0.25)
            : Vec3.atLowerCornerOf(side.getClockWise().getNormal()).scale(random.nextDouble() * 0.6 - 0.3).add(0, random.nextDouble() * 0.5 - 0.15, 0);
        Vec3 from = Vec3.atCenterOf(pos).add(out.scale(0.55)).add(along);
        level.addParticle(particle, from.x, from.y, from.z, out.x * speed, out.y * speed + 0.02, out.z * speed);
    }
}
