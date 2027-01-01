package com.chesy.atomworks.content.gas;

import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.PipeConnection;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

/** The fan pushes gas through short pipes on its own. Pumps are stronger, so pipes that belong to one are left alone. */
final class IntakePressure {
    private static final int SHORTEST = 2;
    private static final int LONGEST = 10;

    /** How a pipe is reached. */
    private record Step(BlockPos pos, Direction entry, Step previous, int length) {
    }

    private record Exit(Step pipe, Direction side) {
    }

    private record Face(BlockPos pos, Direction side) {
    }

    private IntakePressure() {
    }

    /** Number of pipes the gas gets through. */
    static int reach(float speed) {
        return speed == 0 ? 0 : Mth.clamp(SHORTEST + (int) (Math.abs(speed) / 16), SHORTEST, LONGEST);
    }

    static void push(Level level, BlockPos intake, Direction.Axis fan, float speed) {
        Set<BlockPos> visited = new HashSet<>();
        for (Direction side : Direction.values()) {
            BlockPos first = intake.relative(side);
            if (side.getAxis() == fan || visited.contains(first) || !level.isLoaded(first)) {
                continue;
            }
            FluidTransportBehaviour pipe = FluidPropagator.getPipe(level, first);
            if (pipe == null || isPump(level, first) || !pipe.canHaveFlowToward(level.getBlockState(first), side.getOpposite())) {
                continue;
            }
            PipeConnection connection = pipe.getConnection(side.getOpposite());
            if (connection != null && !connection.hasPressure()) {
                press(level, findExits(level, first, side.getOpposite(), reach(speed), visited), Math.abs(speed));
            }
        }
    }

    /** Lets all pipes around forget their pressure, pumps add theirs again. */
    static void release(Level level, BlockPos intake, Direction.Axis fan) {
        for (Direction side : Direction.values()) {
            BlockPos first = intake.relative(side);
            if (side.getAxis() != fan && level.isLoaded(first) && !isPump(level, first) && FluidPropagator.getPipe(level, first) != null) {
                FluidPropagator.propagateChangedPipe(level, first, level.getBlockState(first));
            }
        }
    }

    private static List<Exit> findExits(Level level, BlockPos first, Direction entry, int reach, Set<BlockPos> visited) {
        List<Exit> exits = new ArrayList<>();
        Queue<Step> open = new ArrayDeque<>();
        open.add(new Step(first, entry, null, 1));
        visited.add(first);
        while (!open.isEmpty()) {
            Step step = open.remove();
            FluidTransportBehaviour pipe = FluidPropagator.getPipe(level, step.pos);
            if (pipe == null) {
                continue;
            }
            for (Direction side : FluidPropagator.getPipeConnections(level.getBlockState(step.pos), pipe)) {
                BlockPos next = step.pos.relative(side);
                if (side == step.entry || visited.contains(next) || !level.isLoaded(next)) {
                    continue;
                }
                BlockState state = level.getBlockState(next);
                FluidTransportBehaviour neighbour = FluidPropagator.getPipe(level, next);
                if (neighbour != null) {
                    if (step.length < reach && !isPump(level, next) && neighbour.canHaveFlowToward(state, side.getOpposite())) {
                        visited.add(next);
                        open.add(new Step(next, side.getOpposite(), step, step.length + 1));
                    }
                } else if (!(level.getBlockEntity(next) instanceof AtmosphericIntakeBlockEntity) && FluidPropagator.hasFluidCapability(level, next, side.getOpposite())) {
                    exits.add(new Exit(step, side));
                }
            }
        }
        return exits;
    }

    /** Every tank gets the same share of the pressure. */
    private static void press(Level level, List<Exit> exits, float pressure) {
        Map<Face, Float> inward = new HashMap<>();
        Map<Face, Float> outward = new HashMap<>();
        float share = pressure / Math.max(1, exits.size());
        for (Exit exit : exits) {
            Direction side = exit.side;
            for (Step step = exit.pipe; step != null; step = step.previous) {
                outward.merge(new Face(step.pos, side), share, Float::sum);
                inward.merge(new Face(step.pos, step.entry), share, Float::sum);
                side = step.entry.getOpposite();
            }
        }
        inward.forEach((face, value) -> add(level, face, true, value));
        outward.forEach((face, value) -> add(level, face, false, value));
    }

    private static void add(Level level, Face face, boolean inbound, float pressure) {
        FluidTransportBehaviour pipe = FluidPropagator.getPipe(level, face.pos);
        if (pipe != null) {
            pipe.addPressure(face.side, inbound, pressure);
        }
    }

    private static boolean isPump(Level level, BlockPos pos) {
        return PumpBlock.isPump(level.getBlockState(pos));
    }
}
