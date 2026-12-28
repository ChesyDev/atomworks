package com.chesy.atomworks.content.accelerator;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Vacuum tube, straight or a corner. It connects by itself like rails, a wrench picks another shape. */
public class BeamPipeBlock extends Block implements RingSegment, IWrenchable {
    public static final EnumProperty<BeamShape> SHAPE = EnumProperty.create("shape", BeamShape.class);
    /** Feet, only when there is something solid below. */
    public static final BooleanProperty LEGS = BooleanProperty.create("legs");

    private static final VoxelShape FEET = Shapes.or(box(4, 0, 4, 12, 1, 12), box(6, 1, 6, 10, 3, 10));
    private static final Map<BeamShape, VoxelShape> TUBES = new EnumMap<>(BeamShape.class);

    static {
        for (BeamShape shape : BeamShape.values()) {
            TUBES.put(shape, Shapes.or(arm(shape.first), arm(shape.second)));
        }
    }

    public BeamPipeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(SHAPE, BeamShape.NORTH_SOUTH).setValue(LEGS, false));
    }

    private static VoxelShape arm(Direction side) {
        return box(side == Direction.WEST ? 0 : 3, 3, side == Direction.NORTH ? 0 : 3, side == Direction.EAST ? 16 : 13, 13, side == Direction.SOUTH ? 16 : 13);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(SHAPE, LEGS));
    }

    @Override
    @Nullable
    public Direction exit(BlockState state, Direction entry) {
        BeamShape shape = state.getValue(SHAPE);
        return shape.has(entry) ? shape.other(entry) : null;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        return defaultBlockState()
            .setValue(SHAPE, fit(level, pos, BeamShape.straight(context.getHorizontalDirection().getAxis())))
            .setValue(LEGS, hasGround(level, pos));
    }

    private static boolean hasGround(LevelReader level, BlockPos pos) {
        return canSupportCenter(level, pos.below(), Direction.UP);
    }

    /** Sides that already point here come first, then pipes with a loose end that can still turn. */
    private static BeamShape fit(LevelReader level, BlockPos pos, BeamShape fallback) {
        List<Direction> sides = new ArrayList<>(4);
        for (Direction side : new Direction[]{fallback.first, fallback.second, fallback.first.getClockWise(), fallback.second.getClockWise()}) {
            if (RingSegment.isFacedFrom(level, pos, side)) {
                sides.add(side);
            }
        }
        if (sides.size() == 1) {
            Direction fixed = sides.get(0);
            if (canTurn(level, pos.relative(fixed.getOpposite()))) {
                return BeamShape.straight(fixed.getAxis());
            }
            for (Direction side : new Direction[]{fixed.getClockWise(), fixed.getCounterClockWise()}) {
                if (canTurn(level, pos.relative(side))) {
                    return BeamShape.of(fixed, side);
                }
            }
        }
        if (sides.isEmpty()) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (canTurn(level, pos.relative(side))) {
                    sides.add(side);
                }
            }
        }
        for (Direction side : sides) {
            if (sides.size() == 1 || sides.contains(side.getOpposite())) {
                return BeamShape.straight(side.getAxis());
            }
        }
        return sides.isEmpty() ? fallback : BeamShape.of(sides.get(0), sides.get(1));
    }

    /** A pipe with at least one end that leads nowhere. */
    private static boolean canTurn(LevelReader level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof BeamPipeBlock
            && !(RingSegment.isFacedFrom(level, pos, state.getValue(SHAPE).first) && RingSegment.isFacedFrom(level, pos, state.getValue(SHAPE).second));
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (direction == Direction.DOWN) {
            return state.setValue(LEGS, hasGround(level, pos));
        }
        return direction.getAxis().isHorizontal() ? state.setValue(SHAPE, turn(level, pos, state.getValue(SHAPE), direction, neighbour)) : state;
    }

    /** Turns a loose end to a neighbour that points here. Ends that are connected stay. */
    private static BeamShape turn(LevelReader level, BlockPos pos, BeamShape shape, Direction side, BlockState neighbour) {
        if (shape.has(side) || !RingSegment.opensTo(neighbour, side.getOpposite())) {
            return shape;
        }
        boolean first = RingSegment.isFacedFrom(level, pos, shape.first);
        boolean second = RingSegment.isFacedFrom(level, pos, shape.second);
        if (first && second) {
            return shape;
        }
        return BeamShape.of(first ? shape.first : second ? shape.second : side.getOpposite(), side);
    }

    @Override
    public BlockState getRotatedBlockState(BlockState state, Direction face) {
        return state.cycle(SHAPE);
    }

    /** The shape from the wrench stays, the neighbours adapt. */
    @Override
    public BlockState updateAfterWrenched(BlockState state, UseOnContext context) {
        return state;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this) || old.getValue(SHAPE) != state.getValue(SHAPE)) {
            RingChanges.mark(level);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!next.is(this)) {
            RingChanges.mark(level);
        }
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(SHAPE, state.getValue(SHAPE).rotate(rotation));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(SHAPE, state.getValue(SHAPE).mirror(mirror));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape tube = TUBES.get(state.getValue(SHAPE));
        return state.getValue(LEGS) ? Shapes.or(tube, FEET) : tube;
    }

    @Override
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return false;
    }
}
