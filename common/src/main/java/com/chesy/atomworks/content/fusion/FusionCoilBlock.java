package com.chesy.atomworks.content.fusion;

import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/** Superconducting magnet of the ring and of the middle column. The upper end of the finished column turns the output shaft. */
public class FusionCoilBlock extends KineticBlock implements IBE<FusionOutputBlockEntity>, FusionPart {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, FusionPattern.parts(FusionPattern.Kind.COIL));
    /** Axis of the winding for a loose coil, direction of the quarter in the finished ring. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    private static final int OUTPUT = FusionPattern.outputPart();

    private final Map<BlockState, VoxelShape> shapes;

    public FusionCoilBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(PART, 0).setValue(FACING, Direction.UP));
        shapes = getShapeForEachState(state -> state.getValue(PART) == 0 || state.getValue(FACING).getAxis().isVertical() ? Shapes.block()
            : FusionShapes.of(kind(), state.getValue(PART), state.getValue(FACING)));
    }

    static boolean isOutput(BlockState state) {
        return state.getBlock() instanceof FusionCoilBlock && state.getValue(PART) == OUTPUT;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(PART, FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    public FusionPattern.Kind kind() {
        return FusionPattern.Kind.COIL;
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
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == Direction.UP && isOutput(state);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return Direction.Axis.Y;
    }

    @Override
    public BlockPos getInformationSource(Level level, BlockPos pos, BlockState state) {
        return isOutput(state) ? pos : FusionPart.super.getInformationSource(level, pos, state);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return state.getValue(PART) > 0 ? InteractionResult.PASS : super.onWrenched(state, context);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        removed(level, pos, state, newState);
        super.onRemove(state, level, pos, newState, moved);
        // Minecraft only removes the block entity when the block itself changes, not for a state without one.
        if (newState.is(this) && newBlockEntity(pos, newState) == null) {
            level.removeBlockEntity(pos);
        }
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state);
    }

    @Override
    public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return false;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isOutput(state) ? IBE.super.newBlockEntity(pos, state) : null;
    }

    @Override
    public Class<FusionOutputBlockEntity> getBlockEntityClass() {
        return FusionOutputBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends FusionOutputBlockEntity> getBlockEntityType() {
        return FusionContent.OUTPUT_ENTITY.get();
    }
}
