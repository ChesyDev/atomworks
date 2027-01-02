package com.chesy.atomworks.content.nuclear;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Thick steel and lead barrel for the last stop of nuclear waste. Nothing gets out once it is sealed. */
public class WasteCaskBlock extends Block implements IBE<WasteCaskBlockEntity>, IWrenchable {
    public static final BooleanProperty SEALED = BooleanProperty.create("sealed");
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");
    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 16, 15);

    public WasteCaskBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(SEALED, false).setValue(FILLED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(SEALED, FILLED));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean sealed = !WasteCaskItem.contents(context.getItemInHand()).isEmpty();
        return defaultBlockState().setValue(SEALED, sealed).setValue(FILLED, sealed);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return onBlockEntityUseItemOn(level, pos, cask -> cask.use(stack, player, hand) ? ItemInteractionResult.SUCCESS : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return onBlockEntityUse(context.getLevel(), context.getClickedPos(), cask -> cask.unseal(context.getPlayer()) ? InteractionResult.SUCCESS : InteractionResult.PASS);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return getBlockEntityOptional(level, pos).map(cask -> cask.contents().isEmpty() ? 0 : 1 + 14 * cask.contents().getCount() / WasteCaskBlockEntity.ROOM).orElse(0);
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
    public Class<WasteCaskBlockEntity> getBlockEntityClass() {
        return WasteCaskBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends WasteCaskBlockEntity> getBlockEntityType() {
        return NuclearContent.WASTE_CASK_ENTITY.get();
    }
}
