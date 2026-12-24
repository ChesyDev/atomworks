package com.chesy.atomworks.machine;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Supplier;

/**
 * Two blocks tall machine with a front. The lower half has the machine, the shaft at the back and the whole model, the upper half is
 * invisible and forwards clicks, items and fluids to the lower one. Every tall block has to be added with UpperHalfBlockEntity.add.
 */
public class TallMachineBlock<T extends BlockEntity> extends HorizontalMachineBlock<T> {
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

    private final VoxelShape upperShape;

    public TallMachineBlock(Properties properties, Class<T> blockEntityClass, Supplier<? extends BlockEntityType<? extends T>> blockEntityType, VoxelShape lowerShape, VoxelShape upperShape) {
        super(properties, blockEntityClass, blockEntityType, lowerShape);
        this.upperShape = upperShape;
        registerDefaultState(defaultBlockState().setValue(HALF, DoubleBlockHalf.LOWER));
    }

    public static boolean isUpper(BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(HALF));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos above = context.getClickedPos().above();
        Level level = context.getLevel();
        return above.getY() < level.getMaxBuildHeight() && level.getBlockState(above).canBeReplaced(context) ? super.getStateForPlacement(context) : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        Direction other = isUpper(state) ? Direction.DOWN : Direction.UP;
        if (direction == other && (!neighbour.is(this) || neighbour.getValue(HALF) == state.getValue(HALF))) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }

    /** Turns both halves, no matter which one was clicked. */
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos lower = isUpper(state) ? context.getClickedPos().below() : context.getClickedPos();
        BlockState current = level.getBlockState(lower);
        if (!current.is(this)) {
            return InteractionResult.PASS;
        }
        BlockState turned = getRotatedBlockState(current, context.getClickedFace());
        if (turned == current) {
            return InteractionResult.PASS;
        }
        KineticBlockEntity.switchToBlockState(level, lower, turned);
        level.setBlock(lower.above(), turned.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
        IWrenchable.playRotateSound(level, lower);
        return InteractionResult.SUCCESS;
    }

    /** Picks up the whole machine. Only the lower half has the drop and the contents. */
    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        BlockPos lower = context.getClickedPos().below();
        if (!isUpper(state)) {
            return super.onSneakWrenched(state, context);
        }
        BlockState current = context.getLevel().getBlockState(lower);
        if (context.getPlayer() == null || !current.is(this)) {
            return InteractionResult.PASS;
        }
        return super.onSneakWrenched(current, new UseOnContext(context.getPlayer(), context.getHand(), new BlockHitResult(context.getClickLocation(), context.getClickedFace(), lower, context.isInside())));
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && isUpper(state)) {
            BlockPos below = pos.below();
            if (level.getBlockState(below).is(this)) {
                level.destroyBlock(below, !player.isCreative(), player);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return !isUpper(state) && super.hasShaftTowards(level, pos, state, face);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return super.useItemOn(stack, state, level, isUpper(state) ? pos.below() : pos, player, hand, hit);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return isUpper(state) ? upperShape : super.getShape(state, level, pos, context);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return isUpper(state) ? RenderShape.INVISIBLE : super.getRenderShape(state);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isUpper(state) ? UpperHalfBlockEntity.create(pos, state) : super.newBlockEntity(pos, state);
    }

    @Override
    public <S extends BlockEntity> BlockEntityTicker<S> getTicker(Level level, BlockState state, BlockEntityType<S> type) {
        return isUpper(state) ? null : super.getTicker(level, state, type);
    }
}
