package com.chesy.atomworks.content.equipment;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Shows the elements in a block or a creature. The tables are the same on both sides, so the client reads them without the server. */
public class SpectrometerItem extends Item {
    private static final int COOLDOWN = 10;

    public SpectrometerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) {
            SpectrometerClient.show(level.getBlockState(context.getClickedPos()));
        }
        cooldown(context.getPlayer());
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (player.level().isClientSide) {
            SpectrometerClient.show(target);
        }
        cooldown(player);
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    /** Sneaking in front of nothing measures the player. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isSecondaryUseActive()) {
            return InteractionResultHolder.pass(stack);
        }
        if (level.isClientSide) {
            SpectrometerClient.show(player);
        }
        cooldown(player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private void cooldown(Player player) {
        if (player != null) {
            player.getCooldowns().addCooldown(this, COOLDOWN);
        }
    }
}
