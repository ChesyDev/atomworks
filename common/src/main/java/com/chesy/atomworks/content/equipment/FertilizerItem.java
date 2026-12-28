package com.chesy.atomworks.content.equipment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockSource;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/** Feeds a field of three by three blocks, every plant gets two rounds of bone meal. */
public class FertilizerItem extends Item {
    private static final int ROUNDS = 2;

    public static final DispenseItemBehavior DISPENSE = new OptionalDispenseItemBehavior() {
        @Override
        protected ItemStack execute(BlockSource source, ItemStack stack) {
            BlockPos pos = source.getPos().relative(source.getBlockState().getValue(DispenserBlock.FACING));
            setSuccess(feedField(source.getLevel(), pos));
            if (isSuccess()) {
                stack.shrink(1);
            }
            return stack;
        }
    };

    public FertilizerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!feedField(level, context.getClickedPos())) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            if (context.getPlayer() != null) {
                context.getPlayer().gameEvent(GameEvent.ITEM_INTERACT_FINISH);
            }
            if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
                context.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Plants may stand one block higher or lower than the block in the middle. */
    public static boolean feedField(Level level, BlockPos center) {
        boolean any = false;
        for (BlockPos column : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
            for (int height : new int[]{0, 1, -1}) {
                if (feed(level, column.above(height).immutable())) {
                    any = true;
                    break;
                }
            }
        }
        return any;
    }

    private static boolean feed(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BonemealableBlock plant) || !plant.isValidBonemealTarget(level, pos, state, level.isClientSide)) {
            return false;
        }
        if (level instanceof ServerLevel server) {
            for (int i = 0; i < ROUNDS; i++) {
                state = level.getBlockState(pos);
                if (state.getBlock() instanceof BonemealableBlock target && target.isValidBonemealTarget(level, pos, state, level.isClientSide) && target.isBonemealSuccess(level, level.random, pos, state)) {
                    target.performBonemeal(server, level.random, pos, state);
                }
            }
            level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, pos, 15);
        }
        return true;
    }
}
