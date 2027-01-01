package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.content.reaction.GasClouds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.ClipContext;
import net.minecraft.core.BlockPos;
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
            BlockPos liquid = context.getPlayer() == null ? null : liquidInSight(level, context.getPlayer());
            SpectrometerClient.show(level, liquid == null ? context.getClickedPos() : liquid);
        }
        measureAir(level, context.getPlayer());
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
        BlockPos liquid = liquidInSight(level, player);
        if (liquid == null && !player.isSecondaryUseActive()) {
            measureAir(level, player);
            return InteractionResultHolder.pass(stack);
        }
        if (level.isClientSide && liquid != null) {
            SpectrometerClient.show(level, liquid);
        } else if (level.isClientSide) {
            SpectrometerClient.show(player);
        }
        cooldown(player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static void measureAir(Level level, Player player) {
        if (level instanceof ServerLevel server && player != null) {
            Component gas = GasClouds.measure(server, player.getEyePosition());
            if (gas != null) {
                player.displayClientMessage(gas, true);
            }
        }
    }

    /** Water or lava in front of everything else. A diver looks through the water around the head. */
    @Nullable
    private static BlockPos liquidInSight(Level level, Player player) {
        if (!level.getFluidState(BlockPos.containing(player.getEyePosition())).isEmpty()) {
            return null;
        }
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        return hit.getType() == HitResult.Type.BLOCK && level.getBlockState(hit.getBlockPos()).getBlock() instanceof LiquidBlock ? hit.getBlockPos() : null;
    }

    private void cooldown(Player player) {
        if (player != null) {
            player.getCooldowns().addCooldown(this, COOLDOWN);
        }
    }
}
