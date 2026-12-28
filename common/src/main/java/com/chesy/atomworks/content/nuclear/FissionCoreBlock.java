package com.chesy.atomworks.content.nuclear;

import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Fuel channel of the reactor. Put a boiler on top like on a Blaze Burner. */
public class FissionCoreBlock extends ReactorBlock implements IBE<FissionCoreBlockEntity> {
    /** Brightness steps of the blue glow. */
    public static final IntegerProperty GLOW = IntegerProperty.create("glow", 0, 3);

    public FissionCoreBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(GLOW, 0));
    }

    static int light(BlockState state) {
        return state.getValue(GLOW) * 4;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(GLOW));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        return onBlockEntityUse(level, pos, core -> core.use(stack, player, hand, hit.getDirection()));
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof FissionCoreBlockEntity core ? core.comparatorSignal() : 0;
    }

    @Override
    public Class<FissionCoreBlockEntity> getBlockEntityClass() {
        return FissionCoreBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends FissionCoreBlockEntity> getBlockEntityType() {
        return NuclearContent.FISSION_CORE_ENTITY.get();
    }
}
