package com.chesy.atomworks.content.heat;

import com.chesy.atomworks.machine.HorizontalMachineBlock;
import com.chesy.atomworks.registry.ModSounds;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Movement of the cutting head on the client. It draws the item line by line, all positions are in pixels from the middle of a machine
 * that faces north, heights are above the lower edge of the block two blocks below.
 */
final class LaserHead {
    static final int TRAIL = 18;
    private static final int LINES = 5;
    private static final float REACH = 2.5f;
    private static final float FLAT_ITEM = 13.8f;
    private static final float BLOCK_ITEM = 17;
    private static final float DROPPED_ITEM = 20;
    private static final int WARM_UP = 2;
    private static final int SOUND_LENGTH = 24;

    private final float[] trail = new float[TRAIL * 2];
    private int trailLength;
    private float x;
    private float z;
    private float previousX;
    private float previousZ;
    private float centerX;
    private float centerZ;
    private float height = FLAT_ITEM;
    private int burning;
    private int silence;

    void tick(LaserEtcherBlockEntity etcher) {
        previousX = x;
        previousZ = z;
        boolean working = etcher.isRunning() && etcher.getSpeed() != 0;
        burning = working ? burning + 1 : 0;
        if (working) {
            aim(etcher);
        }
        float line = Mth.clamp(etcher.progressFraction(0), 0, 0.999f) * LINES;
        int row = (int) line;
        float along = (line - row) * 2 - 1;
        x = Mth.lerp(working ? 0.7f : 0.2f, x, working ? centerX + (row % 2 == 0 ? along : -along) * REACH : 0);
        z = Mth.lerp(working ? 0.7f : 0.2f, z, working ? centerZ + (row / (LINES - 1f) * 2 - 1) * REACH : 0);
        silence--;
        if (!isBurning()) {
            trailLength = 0;
            return;
        }
        System.arraycopy(trail, 0, trail, 2, trail.length - 2);
        trail[0] = x;
        trail[1] = z;
        trailLength = Math.min(TRAIL, trailLength + 1);
        Vec3 spot = new Vec3(x, 0, z).yRot(angle(etcher)).scale(1 / 16d).add(Vec3.atBottomCenterOf(etcher.getBlockPos().below(2))).add(0, height / 16, 0);
        emitParticles(etcher.getLevel(), spot, LaserLens.of(etcher.lens()));
        if (silence <= 0) {
            silence = SOUND_LENGTH;
            etcher.getLevel().playLocalSound(spot.x, spot.y, spot.z, ModSounds.LASER_ETCH.get(), SoundSource.BLOCKS, 0.4f, 0.94f + etcher.getLevel().random.nextFloat() * 0.12f, false);
        }
    }

    private static float angle(LaserEtcherBlockEntity etcher) {
        return Mth.DEG_TO_RAD * (180 - etcher.getBlockState().getValue(HorizontalMachineBlock.HORIZONTAL_FACING).toYRot());
    }

    private static void emitParticles(Level level, Vec3 spot, LaserLens lens) {
        RandomSource random = level.random;
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.SMOKE, spot.x, spot.y + 0.03, spot.z, random.nextGaussian() * 0.004, 0.015, random.nextGaussian() * 0.004);
        }
        if (random.nextInt(3) == 0) {
            Vec3 color = Vec3.fromRGB24(lens.color);
            level.addParticle(new DustParticleOptions(color.toVector3f(), 0.35f), spot.x + random.nextGaussian() * 0.03, spot.y + 0.04, spot.z + random.nextGaussian() * 0.03, 0, 0, 0);
        }
    }

    /** Finds the item below. Items on a belt do not always lie in the middle. */
    private void aim(LaserEtcherBlockEntity etcher) {
        centerX = 0;
        centerZ = 0;
        height = DROPPED_ITEM;
        BlockPos target = etcher.getBlockPos().below(2);
        TransportedItemStackHandlerBehaviour handler = BlockEntityBehaviour.get(etcher.getLevel(), target, TransportedItemStackHandlerBehaviour.TYPE);
        if (handler != null) {
            height = FLAT_ITEM;
            BlockState below = etcher.getLevel().getBlockState(target);
            handler.handleProcessingOnAllItems(item -> {
                follow(item, below.getBlock() instanceof BeltBlock ? below.getValue(BeltBlock.HORIZONTAL_FACING) : item.insertedFrom, angle(etcher));
                return TransportedResult.doNothing();
            });
        }
    }

    private void follow(TransportedItemStack item, Direction moving, float angle) {
        height = item.stack.getItem() instanceof BlockItem ? BLOCK_ITEM : FLAT_ITEM + Mth.log2(item.stack.getCount()) / 2;
        if (moving.getAxis().isHorizontal()) {
            float side = item.sideOffset * 16;
            Vec3 offset = (moving.getClockWise().getAxis() == Direction.Axis.X ? new Vec3(side, 0, 0) : new Vec3(0, 0, -side)).yRot(-angle);
            centerX = (float) offset.x;
            centerZ = (float) offset.z;
        }
    }

    boolean isBurning() {
        return burning > WARM_UP;
    }

    float x(float partialTicks) {
        return Mth.lerp(partialTicks, previousX, x);
    }

    float z(float partialTicks) {
        return Mth.lerp(partialTicks, previousZ, z);
    }

    float height() {
        return height;
    }

    int trailLength() {
        return trailLength;
    }

    float trailX(int index) {
        return trail[index * 2];
    }

    float trailZ(int index) {
        return trail[index * 2 + 1];
    }
}
