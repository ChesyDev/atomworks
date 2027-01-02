package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.storage.MachineTank;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Lithium next to a running core turns into tritium. It can also be a part of the wall of a reactor vessel. */
public class BreedingBlanketBlock extends ReactorBlock implements IBE<BreedingBlanketBlockEntity> {
    public BreedingBlanketBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return onBlockEntityUseItemOn(level, pos, blanket -> blanket.use(stack, player, hand, hit.getDirection()) ? ItemInteractionResult.SUCCESS : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION);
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
        return level.getBlockEntity(pos) instanceof BreedingBlanketBlockEntity blanket ? MachineTank.comparator(blanket.tritium().fill()) : 0;
    }

    @Override
    public Class<BreedingBlanketBlockEntity> getBlockEntityClass() {
        return BreedingBlanketBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends BreedingBlanketBlockEntity> getBlockEntityType() {
        return NuclearContent.BREEDING_BLANKET_ENTITY.get();
    }
}
