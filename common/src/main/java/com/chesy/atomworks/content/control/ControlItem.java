package com.chesy.atomworks.content.control;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** First click the machine, then place the block somewhere else. The item remembers the machine for the next blocks. */
public class ControlItem extends BlockItem {
    public ControlItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static boolean isHeldBy(Player player) {
        return player.getMainHandItem().getItem() instanceof ControlItem || player.getOffhandItem().getItem() instanceof ControlItem;
    }

    @Nullable
    static GlobalPos target(ItemStack stack) {
        return stack.get(ControlContent.TARGET.get());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        if (player == null || player.isShiftKeyDown() || !(level.getBlockEntity(pos) instanceof Monitored machine)) {
            return super.useOn(context);
        }
        if (getBlock() instanceof ControlBlock.Button && !machine.canStop()) {
            player.displayClientMessage(Component.translatable("message.atomworks.control_cannot_stop").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            context.getItemInHand().set(ControlContent.TARGET.get(), GlobalPos.of(level.dimension(), pos));
            player.displayClientMessage(Component.translatable("message.atomworks.control_selected", level.getBlockState(pos).getBlock().getName()).withStyle(ChatFormatting.GREEN), true);
            level.playSound(null, pos, SoundEvents.COPPER_BULB_TURN_ON, SoundSource.BLOCKS, 0.7f, 1.4f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown() || target(stack) == null) {
            return super.use(level, player, hand);
        }
        stack.remove(ControlContent.TARGET.get());
        player.displayClientMessage(Component.translatable("message.atomworks.control_cleared"), true);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        GlobalPos target = target(context.getItemInHand());
        if (target != null && (!target.dimension().equals(context.getLevel().dimension()) || !ControlBlockEntity.inRange(context.getLevel(), context.getClickedPos(), target.pos()))) {
            if (context.getPlayer() != null) {
                context.getPlayer().displayClientMessage(Component.translatable("message.atomworks.control_too_far", ControlBlockEntity.RANGE).withStyle(ChatFormatting.RED), true);
            }
            return InteractionResult.FAIL;
        }
        return super.place(context);
    }

    @Override
    protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, @Nullable Player player, ItemStack stack, BlockState state) {
        GlobalPos target = target(stack);
        if (target != null && level.getBlockEntity(pos) instanceof ControlBlockEntity control) {
            control.connect(target.pos());
        }
        return super.updateCustomBlockEntityTag(pos, level, player, stack, state);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return target(stack) != null || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        GlobalPos target = target(stack);
        if (target != null) {
            tooltip.add(Component.translatable("item.atomworks.control.target", target.pos().toShortString()).withStyle(ChatFormatting.GRAY));
        }
    }
}
