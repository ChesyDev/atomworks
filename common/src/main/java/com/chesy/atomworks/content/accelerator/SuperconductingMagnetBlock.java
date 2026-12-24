package com.chesy.atomworks.content.accelerator;

import com.chesy.atomworks.platform.Services;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Straight ring segment that makes the beam a lot stronger while it is cooled with liquid helium. */
public class SuperconductingMagnetBlock extends Block implements RingSegment, IBE<SuperconductingMagnetBlockEntity>, IWrenchable {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final BooleanProperty COLD = BooleanProperty.create("cold");

    private static final VoxelShape ALONG_X = Shapes.or(box(2, 0, 1, 14, 16, 15), box(0, 3, 3, 16, 13, 13));
    private static final VoxelShape ALONG_Z = Shapes.or(box(1, 0, 2, 15, 16, 14), box(3, 3, 0, 13, 13, 16));

    public SuperconductingMagnetBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.Z).setValue(COLD, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(AXIS, COLD));
    }

    @Override
    @Nullable
    public Direction exit(BlockState state, Direction entry) {
        return RingSegment.through(state.getValue(AXIS), entry);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(AXIS, axisFor(context));
    }

    /** Follows the ring next to it, otherwise the view of the player. */
    static Direction.Axis axisFor(BlockPlaceContext context) {
        Direction.Axis axis = RingSegment.wantedAxis(context.getLevel(), context.getClickedPos());
        return axis == null || context.isSecondaryUseActive() ? context.getHorizontalDirection().getAxis() : axis;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return Services.STORAGE.useFluidContainer(level, pos, player, hand, Direction.UP) ? ItemInteractionResult.SUCCESS : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    public BlockState getRotatedBlockState(BlockState state, Direction face) {
        return rotate(state, Rotation.CLOCKWISE_90);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90 ? state.cycle(AXIS) : state;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (state != old) {
            RingChanges.mark(level);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!next.is(this)) {
            RingChanges.mark(level);
        }
        IBE.onRemove(state, level, pos, next);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public Class<SuperconductingMagnetBlockEntity> getBlockEntityClass() {
        return SuperconductingMagnetBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends SuperconductingMagnetBlockEntity> getBlockEntityType() {
        return AcceleratorContent.SUPERCONDUCTING_MAGNET_ENTITY.get();
    }
}
