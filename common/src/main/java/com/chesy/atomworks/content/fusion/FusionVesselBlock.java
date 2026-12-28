package com.chesy.atomworks.content.fusion;

import com.chesy.atomworks.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/** Heat shield of the ring. In the finished reactor every one of them takes fuel and coolant and gives the exhaust. */
public class FusionVesselBlock extends BaseEntityBlock implements FusionPart {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, FusionPattern.parts(FusionPattern.Kind.VESSEL));
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private final Map<BlockState, VoxelShape> shapes;

    public FusionVesselBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(PART, 0).setValue(FACING, Direction.NORTH));
        shapes = getShapeForEachState(state -> state.getValue(PART) == 0 ? Shapes.block() : FusionShapes.of(kind(), state.getValue(PART), state.getValue(FACING)));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, FACING);
    }

    @Override
    public FusionPattern.Kind kind() {
        return FusionPattern.Kind.VESSEL;
    }

    @Override
    public IntegerProperty partProperty() {
        return PART;
    }

    @Override
    public DirectionProperty directionProperty() {
        return FACING;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? null : FusionContent.VESSEL_ENTITY.get().create(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        return state.getValue(PART) > 0 && !stack.isEmpty() && Services.STORAGE.useFluidContainer(level, pos, player, hand, hit.getDirection())
            ? InteractionResult.SUCCESS : InteractionResult.PASS;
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
        return state.getValue(PART) == 0 ? Shapes.block() : Shapes.empty();
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(PART) == 0 ? super.getShadeBrightness(state, level, pos) : 1;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return false;
    }
}
