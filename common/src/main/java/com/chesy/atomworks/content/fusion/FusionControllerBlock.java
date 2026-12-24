package com.chesy.atomworks.content.fusion;

import com.chesy.atomworks.machine.HorizontalMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;

/** Front of the reactor with the shaft for the start. An empty hand checks the ring and builds it when it is complete. */
public class FusionControllerBlock extends HorizontalMachineBlock<FusionControllerBlockEntity> {
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");

    public FusionControllerBlock(Properties properties) {
        super(properties, FusionControllerBlockEntity.class, () -> FusionContent.CONTROLLER_ENTITY.get(), Shapes.block());
        registerDefaultState(defaultBlockState().setValue(FORMED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(FORMED));
    }

    /** The front with the shaft looks at the player, or at a shaft that is already there. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction shaft = getPreferredHorizontalFacing(context);
        return defaultBlockState().setValue(HORIZONTAL_FACING, shaft != null ? shaft : context.getHorizontalDirection().getOpposite());
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(HORIZONTAL_FACING);
    }

    @Override
    protected boolean areStatesKineticallyEquivalent(BlockState oldState, BlockState newState) {
        return super.areStatesKineticallyEquivalent(oldState, newState) && oldState.getValue(HORIZONTAL_FACING) == newState.getValue(HORIZONTAL_FACING);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.isEmpty()) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof FusionControllerBlockEntity controller)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            FusionGhosts.inspect(controller, player);
        } else {
            controller.assemble();
        }
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return state.getValue(FORMED) ? InteractionResult.PASS : super.onWrenched(state, context);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!level.isClientSide && state.getValue(FORMED) && !newState.is(this) && level.getBlockEntity(pos) instanceof FusionControllerBlockEntity controller) {
            controller.breakUp();
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
