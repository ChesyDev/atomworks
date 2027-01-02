package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.storage.MachineTank;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Opening in the wall of a reactor vessel for pipes, funnels and hands. */
public class ReactorPortBlock extends Block implements IBE<ReactorPortBlockEntity>, IWrenchable {
    public static final BooleanProperty CONNECTED = BooleanProperty.create("connected");

    public ReactorPortBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(CONNECTED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(CONNECTED));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return onBlockEntityUseItemOn(level, pos, port -> port.use(stack, player, hand, hit.getDirection()) ? ItemInteractionResult.SUCCESS : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ReactorPortBlockEntity port && port.controller() != null ? MachineTank.comparator(port.controller().steam().fill()) : 0;
    }

    @Override
    public Class<ReactorPortBlockEntity> getBlockEntityClass() {
        return ReactorPortBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ReactorPortBlockEntity> getBlockEntityType() {
        return NuclearContent.REACTOR_PORT_ENTITY.get();
    }
}
