package com.chesy.atomworks.content.control;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Supplier;

/** Gauge, light, siren or button. It sits on a surface and looks away from it. */
public class ControlBlock<T extends ControlBlockEntity> extends Block implements IBE<T>, IWrenchable {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    private final Class<T> type;
    private final Supplier<BlockEntityType<T>> entity;
    private final VoxelShaper shape;

    /** The shape is made for a block that stands on the floor. */
    public ControlBlock(Properties properties, Class<T> type, Supplier<BlockEntityType<T>> entity, VoxelShape shape) {
        super(properties);
        this.type = type;
        this.entity = entity;
        this.shape = VoxelShaper.forDirectional(shape, Direction.UP);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(FACING, ACTIVE));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape.get(state.getValue(FACING));
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return InteractionResult.PASS;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public Class<T> getBlockEntityClass() {
        return type;
    }

    @Override
    public BlockEntityType<? extends T> getBlockEntityType() {
        return entity.get();
    }

    /** Hangs on walls only, an empty hand switches to the next value. */
    public static class Gauge extends ControlBlock<GaugeBlockEntity> {
        public Gauge(Properties properties) {
            super(properties, GaugeBlockEntity.class, () -> ControlContent.GAUGE_ENTITY.get(), box(0, 0, 0, 16, 4, 16));
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            Direction side = context.getClickedFace();
            return defaultBlockState().setValue(FACING, side.getAxis().isVertical() ? context.getHorizontalDirection().getOpposite() : side);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            return onBlockEntityUse(level, pos, gauge -> gauge.next(player));
        }

        @Override
        protected boolean hasAnalogOutputSignal(BlockState state) {
            return true;
        }

        @Override
        protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
            return getBlockEntityOptional(level, pos).map(GaugeBlockEntity::comparator).orElse(0);
        }
    }

    /** Stays pressed until somebody pulls it out again. */
    public static class Button extends ControlBlock<EmergencyButtonBlockEntity> {
        public Button(Properties properties) {
            super(properties, EmergencyButtonBlockEntity.class, () -> ControlContent.BUTTON_ENTITY.get(), box(2, 0, 2, 14, 9, 14));
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            return onBlockEntityUse(level, pos, button -> button.press(player));
        }

        @Override
        protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
            super.onRemove(state, level, pos, newState, moved);
            if (state.getValue(ACTIVE) && !state.is(newState.getBlock())) {
                updateBehind(level, pos, state);
            }
        }

        void updateBehind(Level level, BlockPos pos, BlockState state) {
            level.updateNeighborsAt(pos, this);
            level.updateNeighborsAt(pos.relative(state.getValue(FACING).getOpposite()), this);
        }

        @Override
        protected boolean isSignalSource(BlockState state) {
            return true;
        }

        @Override
        protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
            return state.getValue(ACTIVE) ? 15 : 0;
        }

        @Override
        protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
            return side == state.getValue(FACING) ? getSignal(state, level, pos, side) : 0;
        }
    }
}
