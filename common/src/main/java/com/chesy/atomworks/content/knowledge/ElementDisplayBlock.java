package com.chesy.atomworks.content.knowledge;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Thin panel for the sample of one element. On walls FACING is the side the glass looks to, on floors and ceilings it is the direction the
 * upper edge of the writing points to.
 */
public class ElementDisplayBlock extends Block implements IBE<ElementDisplayBlockEntity>, SimpleWaterloggedBlock, IWrenchable {
    public static final EnumProperty<AttachFace> FACE = BlockStateProperties.ATTACH_FACE;
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final int DEPTH = 3;
    private static final VoxelShape FLOOR = box(0, 0, 0, 16, DEPTH, 16);
    private static final VoxelShape CEILING = box(0, 16 - DEPTH, 0, 16, 16, 16);
    private static final VoxelShape NORTH = box(0, 0, 16 - DEPTH, 16, 16, 16);
    private static final VoxelShape SOUTH = box(0, 0, 0, 16, 16, DEPTH);
    private static final VoxelShape WEST = box(16 - DEPTH, 0, 0, 16, 16, 16);
    private static final VoxelShape EAST = box(0, 0, 0, DEPTH, 16, 16);

    public ElementDisplayBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACE, AttachFace.WALL).setValue(FACING, Direction.NORTH).setValue(LIT, false).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(FACE, FACING, LIT, WATERLOGGED));
    }

    /** Direction the glass looks to. */
    public static Direction front(BlockState state) {
        return switch (state.getValue(FACE)) {
            case FLOOR -> Direction.UP;
            case CEILING -> Direction.DOWN;
            case WALL -> state.getValue(FACING);
        };
    }

    /** Upper edge of the writing. */
    public static Direction top(BlockState state) {
        return state.getValue(FACE) == AttachFace.WALL ? Direction.UP : state.getValue(FACING);
    }

    /** Right hand side for somebody who looks at the glass. */
    public static Direction right(BlockState state) {
        return switch (state.getValue(FACE)) {
            case FLOOR -> state.getValue(FACING).getClockWise();
            case CEILING, WALL -> state.getValue(FACING).getCounterClockWise();
        };
    }

    public static boolean sameOrientation(BlockState a, BlockState b) {
        return a.getValue(FACE) == b.getValue(FACE) && a.getValue(FACING) == b.getValue(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        BlockState state = defaultBlockState().setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
        BlockState neighbour = context.getLevel().getBlockState(context.getClickedPos().relative(clicked.getOpposite()));
        if (neighbour.is(this) && front(neighbour).getAxis() != clicked.getAxis()) {
            return state.setValue(FACE, neighbour.getValue(FACE)).setValue(FACING, neighbour.getValue(FACING));
        }
        return switch (clicked) {
            case UP -> state.setValue(FACE, AttachFace.FLOOR).setValue(FACING, context.getHorizontalDirection());
            case DOWN -> state.setValue(FACE, AttachFace.CEILING).setValue(FACING, context.getHorizontalDirection().getOpposite());
            default -> state.setValue(FACE, AttachFace.WALL).setValue(FACING, clicked);
        };
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        InteractionResult result = useItem(player.getItemInHand(hand), state, level, pos, player, hand, hit);
        return result.consumesAction() || hand == InteractionHand.OFF_HAND ? result : useEmpty(state, level, pos, player, hit);
    }

    private InteractionResult useItem(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(asItem())) {
            return InteractionResult.PASS;
        }
        if (state.getValue(LIT) || Samples.elementOf(stack) == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            withBlockEntityDo(level, pos, display -> display.insert(stack, player));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private InteractionResult useEmpty(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!state.getValue(LIT)) {
            return InteractionResult.PASS;
        }
        if (player.isSecondaryUseActive()) {
            if (!level.isClientSide) {
                withBlockEntityDo(level, pos, display -> display.takeOut(player));
            }
        } else if (level.isClientSide) {
            withBlockEntityDo(level, pos, display -> KnowledgeClient.openHandbook(display.element()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        ElementWall.check(level, pos, state);
    }

    @Override
    public boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int gap) {
        if (level.isClientSide) {
            ElementWall.startWave(level, pos, state, gap);
        }
        return true;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock())) {
            withBlockEntityDo(level, pos, ElementDisplayBlockEntity::dropSample);
        }
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(LIT) ? 15 : 0;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (front(state)) {
            case UP -> FLOOR;
            case DOWN -> CEILING;
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
        };
    }

    @Override
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return false;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public Class<ElementDisplayBlockEntity> getBlockEntityClass() {
        return ElementDisplayBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ElementDisplayBlockEntity> getBlockEntityType() {
        return KnowledgeContent.ELEMENT_DISPLAY_ENTITY.get();
    }

    @Override
    public <S extends BlockEntity> BlockEntityTicker<S> getTicker(Level level, BlockState state, BlockEntityType<S> type) {
        return level.isClientSide && state.getValue(LIT) ? (tickLevel, pos, tickState, entity) -> ((ElementDisplayBlockEntity) entity).clientTick() : null;
    }
}
