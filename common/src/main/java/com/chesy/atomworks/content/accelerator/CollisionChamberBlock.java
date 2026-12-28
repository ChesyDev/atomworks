package com.chesy.atomworks.content.accelerator;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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

/** Target vessel of the ring, new elements are made here. */
public class CollisionChamberBlock extends Block implements RingSegment, IBE<CollisionChamberBlockEntity>, IWrenchable {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private static final VoxelShape SPHERE = Shapes.or(box(0, 0, 0, 16, 2, 16), box(1.25, 2, 4, 14.75, 12, 12), box(4, 2, 1.25, 12, 12, 14.75), box(4, 12, 4, 12, 14.75, 12));
    private static final VoxelShape ALONG_X = Shapes.or(SPHERE, box(0, 3, 3, 16, 13, 13));
    private static final VoxelShape ALONG_Z = Shapes.or(SPHERE, box(3, 3, 0, 13, 13, 16));

    public CollisionChamberBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.Z).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(AXIS, LIT));
    }

    @Override
    @Nullable
    public Direction exit(BlockState state, Direction entry) {
        return RingSegment.through(state.getValue(AXIS), entry);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(AXIS, SuperconductingMagnetBlock.axisFor(context));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        return onBlockEntityUse(level, pos, chamber -> chamber.use(stack, player, hand));
    }

    @Override
    public BlockState getRotatedBlockState(BlockState state, Direction face) {
        return rotate(state, Rotation.CLOCKWISE_90);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90 ? state.cycle(AXIS) : state;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this) || old.getValue(AXIS) != state.getValue(AXIS)) {
            RingChanges.mark(level);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!next.is(this)) {
            RingChanges.mark(level);
        }
        IBE.onRemove(state, level, pos, next);
    }

    @Override
    public boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int parameter) {
        return level.getBlockEntity(pos) instanceof CollisionChamberBlockEntity chamber && chamber.triggerEvent(id, parameter);
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** How far the beam is on its way to the next collision. */
    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CollisionChamberBlockEntity chamber ? chamber.comparatorSignal() : 0;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
    }

    @Override
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return false;
    }

    @Override
    public Class<CollisionChamberBlockEntity> getBlockEntityClass() {
        return CollisionChamberBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CollisionChamberBlockEntity> getBlockEntityType() {
        return AcceleratorContent.COLLISION_CHAMBER_ENTITY.get();
    }
}
