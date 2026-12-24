package com.chesy.atomworks.content.gas;

import com.chesy.atomworks.platform.Services;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One floor of the column. It knows its number counted from the base, 0 means that there is no base below, and the top one has a cap. */
public class DistillationTrayBlock extends Block implements IBE<DistillationTrayBlockEntity>, IWrenchable {
    public static final int MAX_TRAYS = 6;
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, MAX_TRAYS);
    public static final BooleanProperty CAP = BooleanProperty.create("cap");
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0.5, 0, 0.5, 15.5, 1.25, 15.5), Block.box(1.5, 0, 1.5, 14.5, 16, 14.5));

    public DistillationTrayBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LEVEL, 0).setValue(CAP, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(LEVEL, CAP));
    }

    private int levelAbove(BlockState below) {
        if (below.is(GasContent.DISTILLATION_BASE.get())) {
            return 1;
        }
        int number = below.is(this) ? below.getValue(LEVEL) : 0;
        return number > 0 && number < MAX_TRAYS ? number + 1 : 0;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockState below = level.getBlockState(context.getClickedPos().below());
        if (below.is(this) && below.getValue(LEVEL) == MAX_TRAYS) {
            if (level.isClientSide && context.getPlayer() != null) {
                context.getPlayer().displayClientMessage(Component.translatable("message.atomworks.column_full", MAX_TRAYS), true);
            }
            return null;
        }
        return connect(defaultBlockState(), level, context.getClickedPos());
    }

    private BlockState connect(BlockState state, LevelReader level, BlockPos pos) {
        return state.setValue(LEVEL, levelAbove(level.getBlockState(pos.below()))).setValue(CAP, !level.getBlockState(pos.above()).is(this));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return direction.getAxis().isVertical() ? connect(state, level, pos) : state;
    }

    /** Commands, schematics and structures place the block without asking for its number. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);
        BlockState connected = connect(state, level, pos);
        if (connected != state) {
            level.setBlockAndUpdate(pos, connected);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return Services.STORAGE.useFluidContainer(level, pos, player, hand, Direction.NORTH) ? ItemInteractionResult.SUCCESS : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return getBlockEntityOptional(level, pos).map(tray -> Mth.lerpDiscrete(tray.tank().fill(), 0, 15)).orElse(0);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public Class<DistillationTrayBlockEntity> getBlockEntityClass() {
        return DistillationTrayBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends DistillationTrayBlockEntity> getBlockEntityType() {
        return GasContent.DISTILLATION_TRAY_ENTITY.get();
    }
}
