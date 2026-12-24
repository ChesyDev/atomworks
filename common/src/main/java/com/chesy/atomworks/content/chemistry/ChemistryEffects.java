package com.chesy.atomworks.content.chemistry;

import com.chesy.atomworks.client.MachineSounds;
import com.chesy.atomworks.content.equipment.GasParticleOptions;
import com.chesy.atomworks.registry.ModSounds;
import com.chesy.atomworks.storage.MachineTank;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

/** Sounds and particles of running chemistry machines, called every tick on the client only. */
final class ChemistryEffects {
    private static final int STEAM = 0xF0F4F6;
    private static final int VENT_PERIOD = 170;
    private static final int VENT_TIME = 26;
    private static final double PARTICLE_RANGE = 24;

    private ChemistryEffects() {
    }

    static void electrolyzer(ElectrolyzerBlockEntity entity) {
        MachineSounds.loop(entity, ModSounds.ELECTROLYZER_HUM, 0.35f, 0.9f + speed(entity) * 0.2f);
        Level level = entity.getLevel();
        RandomSource random = level.random;
        if (random.nextFloat() < 0.04f + 0.1f * speed(entity)) {
            boolean brush = random.nextInt(3) == 0;
            double x = brush ? (random.nextBoolean() ? 3 : 13) : 8 + (random.nextBoolean() ? 1.3 : -1.3);
            Vec3 at = place(entity, x, brush ? 13.2 : 14.7, brush ? 12 + random.nextFloat() * 2 : 4 + random.nextFloat() * 3);
            for (int i = 0; i < 1 + random.nextInt(3); i++) {
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, random.nextGaussian() * 0.25, 0.1 + random.nextFloat() * 0.3, random.nextGaussian() * 0.25);
            }
        }
    }

    /** The relief valve lets a little steam out all the time and opens with a hiss now and then. */
    static void reactor(ChemicalReactorBlockEntity entity) {
        Level level = entity.getLevel();
        RandomSource random = level.random;
        long clock = Math.floorMod(level.getGameTime() + entity.getBlockPos().asLong() * 31, VENT_PERIOD);
        boolean open = clock < VENT_TIME;
        Vec3 valve = place(entity, 3.75, 30.4, 4.5);
        if (clock == 0) {
            level.playLocalSound(valve.x, valve.y, valve.z, ModSounds.GAS_HISS.get(), SoundSource.BLOCKS, 0.22f, 1 + random.nextFloat() * 0.2f, false);
        }
        if (open ? random.nextInt(2) == 0 : random.nextInt(14) == 0) {
            int color = entity.gases().main() == Fluids.EMPTY ? STEAM : ChemistryRendering.mix(STEAM, entity.gases().color(), 0.45f);
            double push = open ? 0.12 : 0.03;
            level.addParticle(new GasParticleOptions(color, open ? 0.75f : 0.45f, 0.002f), valve.x, valve.y, valve.z,
                random.nextGaussian() * 0.008, push * (0.7 + random.nextFloat() * 0.6), random.nextGaussian() * 0.008);
        }
    }

    static void centrifuge(CentrifugeBlockEntity entity) {
        MachineSounds.loop(entity, ModSounds.CENTRIFUGE_SPIN, 0.35f, 0.7f + 0.6f * speed(entity));
        Level level = entity.getLevel();
        RandomSource random = level.random;
        if (random.nextInt(16) != 0) {
            return;
        }
        MachineTank tank = entity.tanks().get(random.nextInt(entity.tanks().size()));
        Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        if (tank.isEmpty() || !level.getBlockState(entity.getBlockPos().relative(side)).getCollisionShape(level, entity.getBlockPos().relative(side)).isEmpty()) {
            return;
        }
        double along = (random.nextFloat() - 0.5) * 0.2;
        Vec3 at = Vec3.atBottomCenterOf(entity.getBlockPos())
            .add(side.getStepX() * 0.52 + side.getStepZ() * along, 0.31, side.getStepZ() * 0.52 + side.getStepX() * along);
        drip(level, at, Mixture.color(tank.fluid()));
    }

    /** Falling drop in any colour. Vanilla has no option for that, so the particle is tinted after it was made. */
    private static void drip(Level level, Vec3 at, int color) {
        Minecraft minecraft = Minecraft.getInstance();
        if (level != minecraft.level || minecraft.options.particles().get() == ParticleStatus.MINIMAL
            || minecraft.gameRenderer.getMainCamera().getPosition().distanceToSqr(at) > PARTICLE_RANGE * PARTICLE_RANGE) {
            return;
        }
        Particle drop = minecraft.particleEngine.createParticle(ParticleTypes.FALLING_NECTAR, at.x, at.y, at.z, 0, 0, 0);
        if (drop != null) {
            drop.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f);
            drop.setParticleSpeed(0, -0.05, 0);
        }
    }

    /** Speed from 0 to 1. */
    private static float speed(KineticBlockEntity entity) {
        return Math.min(1, Math.abs(entity.getSpeed()) / 256f);
    }

    /** Place in the world of a point in the model, which is in pixels and looks north. */
    private static Vec3 place(BlockEntity entity, double x, double y, double z) {
        BlockPos pos = entity.getBlockPos();
        double dx = x / 16 - 0.5;
        double dz = z / 16 - 0.5;
        Vec3 turned = switch (entity.getBlockState().getValue(HorizontalKineticBlock.HORIZONTAL_FACING)) {
            case EAST -> new Vec3(-dz, 0, dx);
            case SOUTH -> new Vec3(-dx, 0, -dz);
            case WEST -> new Vec3(dz, 0, -dx);
            default -> new Vec3(dx, 0, dz);
        };
        return turned.add(pos.getX() + 0.5, pos.getY() + y / 16, pos.getZ() + 0.5);
    }
}
