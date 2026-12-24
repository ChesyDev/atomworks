package com.chesy.atomworks.content.fusion;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/** Window of the ring. It gives off the light of the plasma behind it. */
public class FusionGlassBlock extends TransparentBlock implements FusionPart {
    public static final MapCodec<FusionGlassBlock> CODEC = simpleCodec(FusionGlassBlock::new);
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, FusionPattern.parts(FusionPattern.Kind.GLASS));
    public static final IntegerProperty GLOW = IntegerProperty.create("glow", 0, 3);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private final Map<BlockState, VoxelShape> shapes;

    public FusionGlassBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(PART, 0).setValue(GLOW, 0).setValue(FACING, Direction.NORTH));
        shapes = getShapeForEachState(state -> state.getValue(PART) == 0 ? Shapes.block() : FusionShapes.of(kind(), state.getValue(PART), state.getValue(FACING)));
    }

    @Override
    protected MapCodec<FusionGlassBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, GLOW, FACING);
    }

    @Override
    public FusionPattern.Kind kind() {
        return FusionPattern.Kind.GLASS;
    }

    @Override
    public IntegerProperty partProperty() {
        return PART;
    }

    @Override
    public DirectionProperty directionProperty() {
        return FACING;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        removed(level, pos, state, newState);
        super.onRemove(state, level, pos, newState, moved);
    }

    /** Loose windows hide the faces between each other, the round parts of the finished ring never do. */
    @Override
    protected boolean skipRendering(BlockState state, BlockState neighbour, Direction direction) {
        return neighbour.is(this) && state.getValue(PART) == 0 && neighbour.getValue(PART) == 0;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
