package com.chesy.atomworks.content.fusion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Outlines and collision of the finished ring, the round body in steps of a quarter block. */
final class FusionShapes {
    private static final int STEP = 4;
    private static final float BASE = 13;
    private static final float SIDE = 33;
    private static final float ROOF = 37;
    private static final float COIL = 48;
    private static final float INNER = 29;
    private static final float OUTER = 66;
    private static final float LIMB = 72;
    private static final float SOLENOID = 15;

    private FusionShapes() {
    }

    static VoxelShape of(FusionPattern.Kind kind, int part, Direction direction) {
        FusionPattern.Spot spot = FusionPattern.spot(kind, part);
        BlockPos offset = spot.offset(direction);
        boolean coil = kind == FusionPattern.Kind.COIL;
        VoxelShape shape = Shapes.empty();
        for (int x = 0; x < 16; x += STEP) {
            for (int z = 0; z < 16; z += STEP) {
                double radius = Math.hypot(offset.getX() * 16 - 8 + x + STEP / 2.0, offset.getZ() * 16 - 8 + z + STEP / 2.0);
                float low = 0;
                float high = 0;
                if (spot.out() == 0) {
                    high = radius < SOLENOID ? ROOF : 0;
                } else if (radius > INNER && radius < (coil ? LIMB + STEP : OUTER)) {
                    low = spot.up() == 0 ? 0 : BASE;
                    high = coil ? COIL : radius > OUTER - STEP || radius < INNER + STEP ? SIDE : ROOF;
                } else if (spot.up() == 0) {
                    high = BASE;
                }
                double bottom = Math.max(low - spot.up() * 16, 0);
                double top = Math.min(high - spot.up() * 16, 16);
                if (top > bottom) {
                    shape = Shapes.or(shape, Shapes.box(x / 16.0, bottom / 16, z / 16.0, (x + STEP) / 16.0, top / 16, (z + STEP) / 16.0));
                }
            }
        }
        return shape.isEmpty() ? Shapes.box(0.25, 0, 0.25, 0.75, 0.25, 0.75) : shape.optimize();
    }
}
