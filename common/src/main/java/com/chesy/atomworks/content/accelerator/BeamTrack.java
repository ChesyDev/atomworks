package com.chesy.atomworks.content.accelerator;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;

import java.util.stream.IntStream;

/** The way of the beam as a list of points, relative to the injector. One unit of length is one block of the ring, corners are quarter circles. */
final class BeamTrack {
    static final int STEPS = 4;

    final BeamRing ring;
    /** Points and directions, STEPS for every block plus one at the end. */
    final float[] x;
    final float[] y;
    final float[] z;
    final float[] dx;
    final float[] dz;
    /** 0 on straight blocks, 1 where the ring turns left and minus 1 where it turns right. */
    final byte[] turn;
    /** Numbers of all corner blocks. */
    final int[] bends;
    /** True where light can fall on the floor below. */
    final boolean[] floor;

    BeamTrack(BeamRing ring, LevelReader level) {
        this.ring = ring;
        int size = ring.size();
        int points = size * (STEPS + 1);
        x = new float[points];
        y = new float[points];
        z = new float[points];
        dx = new float[points];
        dz = new float[points];
        turn = new byte[size];
        floor = new boolean[size];
        BlockPos start = ring.pos(0);
        for (int i = 0; i < size; i++) {
            BlockPos pos = ring.pos(i);
            BlockPos below = pos.below();
            floor[i] = level.hasChunkAt(below) && Block.canSupportCenter(level, below, Direction.UP);
            Direction in = ring.direction((i + size - 1) % size);
            Direction out = ring.direction(i);
            turn[i] = (byte) (in == out ? 0 : in.getCounterClockWise() == out ? 1 : -1);
            for (int j = 0; j <= STEPS; j++) {
                place(index(i, j), pos.getX() - start.getX() + 0.5f, pos.getY() - start.getY() + 0.5f, pos.getZ() - start.getZ() + 0.5f, in, out, j / (float) STEPS);
            }
        }
        bends = IntStream.range(0, size).filter(i -> turn[i] != 0).toArray();
    }

    /** Number of the block with the collision chamber, minus one without a chamber. */
    int chamber() {
        for (int i = 0; i < ring.size(); i++) {
            if (ring.kind(i) == BeamRing.Kind.CHAMBER) {
                return i;
            }
        }
        return -1;
    }

    static int index(int cell, int step) {
        return cell * (STEPS + 1) + step;
    }

    private void place(int at, float centerX, float centerY, float centerZ, Direction in, Direction out, float t) {
        y[at] = centerY;
        if (in == out) {
            x[at] = centerX + in.getStepX() * (t - 0.5f);
            z[at] = centerZ + in.getStepZ() * (t - 0.5f);
            dx[at] = in.getStepX();
            dz[at] = in.getStepZ();
            return;
        }
        float sin = (float) Math.sin(t * Math.PI / 2);
        float cos = (float) Math.cos(t * Math.PI / 2);
        x[at] = centerX + (in.getStepX() * (sin - 1) + out.getStepX() * (1 - cos)) * 0.5f;
        z[at] = centerZ + (in.getStepZ() * (sin - 1) + out.getStepZ() * (1 - cos)) * 0.5f;
        dx[at] = in.getStepX() * cos + out.getStepX() * sin;
        dz[at] = in.getStepZ() * cos + out.getStepZ() * sin;
    }
}
