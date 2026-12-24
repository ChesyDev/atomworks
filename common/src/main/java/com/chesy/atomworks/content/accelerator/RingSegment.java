package com.chesy.atomworks.content.accelerator;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Block of the accelerator ring. Every segment has exactly two open sides, both on the same level. */
public interface RingSegment {
    /** The side where the beam leaves after it came in from the given side, or null when that side is closed. */
    @Nullable
    Direction exit(BlockState state, Direction entry);

    @Nullable
    static Direction through(Direction.Axis axis, Direction entry) {
        return entry.getAxis() == axis ? entry.getOpposite() : null;
    }

    static boolean opensTo(BlockState state, Direction side) {
        return state.getBlock() instanceof RingSegment segment && segment.exit(state, side) != null;
    }

    /** True if the neighbour on that side is a segment with an opening toward this position. */
    static boolean isFacedFrom(LevelReader level, BlockPos pos, Direction side) {
        BlockPos neighbour = pos.relative(side);
        return level.hasChunkAt(neighbour) && opensTo(level.getBlockState(neighbour), side.getOpposite());
    }

    /** Axis that connects to a neighbour, or null without one. An axis with neighbours at both ends wins. */
    @Nullable
    static Direction.Axis wantedAxis(LevelReader level, BlockPos pos) {
        int x = (isFacedFrom(level, pos, Direction.EAST) ? 1 : 0) + (isFacedFrom(level, pos, Direction.WEST) ? 1 : 0);
        int z = (isFacedFrom(level, pos, Direction.NORTH) ? 1 : 0) + (isFacedFrom(level, pos, Direction.SOUTH) ? 1 : 0);
        return x == 0 && z == 0 ? null : x >= z ? Direction.Axis.X : Direction.Axis.Z;
    }
}
