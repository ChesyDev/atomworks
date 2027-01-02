package com.chesy.atomworks.content.power;

import com.chesy.atomworks.platform.Services;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;

/** One stage of a steam turbine. Stages in a row join into one machine with a shaft through all of them. */
public class SteamTurbineBlock extends HorizontalAxisKineticBlock implements IBE<SteamTurbineBlockEntity> {
    /** True where the row ends on the side of the smaller and of the larger coordinate. */
    public static final BooleanProperty FIRST = BooleanProperty.create("first");
    public static final BooleanProperty LAST = BooleanProperty.create("last");

    public SteamTurbineBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FIRST, true).setValue(LAST, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(FIRST, LAST));
    }

    private boolean joins(LevelReader level, BlockPos pos, Direction.Axis axis) {
        BlockState other = level.getBlockState(pos);
        return other.is(this) && other.getValue(HORIZONTAL_AXIS) == axis;
    }

    private BlockState connect(BlockState state, LevelReader level, BlockPos pos) {
        Direction.Axis axis = state.getValue(HORIZONTAL_AXIS);
        return state.setValue(FIRST, !joins(level, pos.relative(axis, -1), axis)).setValue(LAST, !joins(level, pos.relative(axis, 1), axis));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState clicked = context.getLevel().getBlockState(context.getClickedPos().relative(context.getClickedFace().getOpposite()));
        BlockState state = clicked.is(this) && (context.getPlayer() == null || !context.getPlayer().isShiftKeyDown())
            ? defaultBlockState().setValue(HORIZONTAL_AXIS, clicked.getValue(HORIZONTAL_AXIS)) : super.getStateForPlacement(context);
        return state == null ? null : connect(state, context.getLevel(), context.getClickedPos());
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return direction.getAxis() == state.getValue(HORIZONTAL_AXIS) ? connect(state, level, pos) : state;
    }

    @Override
    protected boolean areStatesKineticallyEquivalent(BlockState oldState, BlockState newState) {
        return oldState.is(this) && newState.is(this) && oldState.getValue(HORIZONTAL_AXIS) == newState.getValue(HORIZONTAL_AXIS);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return Services.STORAGE.useFluidContainer(level, pos, player, hand, Direction.UP) ? ItemInteractionResult.SUCCESS : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public Class<SteamTurbineBlockEntity> getBlockEntityClass() {
        return SteamTurbineBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends SteamTurbineBlockEntity> getBlockEntityType() {
        return PowerContent.STEAM_TURBINE_ENTITY.get();
    }
}
