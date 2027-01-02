package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.content.nuclear.Decay;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.registry.ModComponents;
import com.chesy.atomworks.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Steel bottle for any fluid. Sneak and use it to blow the contents out. */
public class CanisterItem extends TankItem {
    public static final int CAPACITY = 2000;
    private static final int BUCKET = 1000;
    private static final int PUFF = 250;

    public CanisterItem(Properties properties) {
        super(CAPACITY, properties);
    }

    /** One full canister of every fluid of the mod for the creative tab. */
    public static List<ItemStack> allFilled() {
        List<ItemStack> stacks = new ArrayList<>();
        ModFluids.all().forEach(fluid -> stacks.add(FluidContainerItem.filled(new ItemStack(EquipmentContent.CANISTER.get()), fluid.get())));
        return stacks;
    }

    @Override
    public Component getName(ItemStack stack) {
        FluidAmount contents = ModComponents.fluid(stack);
        return contents.isEmpty() ? super.getName(stack) : Component.translatable(getDescriptionId() + ".filled", Services.FLUIDS.name(contents.fluid()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        FluidContainerItem.describe(stack, tooltip, false);
        Decay.describe(stack, tooltip);
    }

    /** One click empties or fills the whole canister at a tank or machine. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || player.isSecondaryUseActive()
            || !Services.STORAGE.useFluidContainer(context.getLevel(), context.getClickedPos(), player, context.getHand(), context.getClickedFace())) {
            return InteractionResult.PASS;
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        return player.isSecondaryUseActive() ? vent(level, player, stack) : scoop(level, player, stack);
    }

    private static InteractionResultHolder<ItemStack> vent(Level level, Player player, ItemStack stack) {
        FluidAmount contents = ModComponents.fluid(stack);
        if (contents.isEmpty() || stack.getCount() != 1) {
            return InteractionResultHolder.pass(stack);
        }
        if (level instanceof ServerLevel server) {
            int amount = Math.min(PUFF, contents.amount());
            Vec3 look = player.getLookAngle();
            Vec3 nozzle = player.getEyePosition().add(look.scale(0.6)).add(0, -0.2, 0);
            FluidRelease.puff(server, nozzle, look, contents.fluid(), amount);
            FluidRelease.hiss(server, nozzle, 0.5F);
            FluidRelease.effects(server, new AABB(nozzle, nozzle.add(look.scale(2.5))).inflate(1), contents.fluid(), amount);
            FluidContainerItem.drain(stack, amount, player);
        }
        return InteractionResultHolder.consume(stack);
    }

    /** Takes a source block like a bucket does. */
    private static InteractionResultHolder<ItemStack> scoop(Level level, Player player, ItemStack stack) {
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        FluidAmount contents = ModComponents.fluid(stack);
        Fluid fluid = state.getFluidState().getType();
        if (hit.getType() != HitResult.Type.BLOCK || !(state.getBlock() instanceof BucketPickup pickup) || !state.getFluidState().isSource()
            || contents.amount() + BUCKET > CAPACITY || !contents.isEmpty() && contents.fluid() != fluid
            || !level.mayInteract(player, pos) || !player.mayUseItemAt(pos.relative(hit.getDirection()), hit.getDirection(), stack)
            || pickup.pickupBlock(player, level, pos, state).isEmpty()) {
            return InteractionResultHolder.pass(stack);
        }
        pickup.getPickupSound().ifPresent(sound -> player.playSound(sound, 1, 1));
        FluidAmount more = new FluidAmount(fluid, contents.amount() + BUCKET);
        if (stack.getCount() == 1) {
            ModComponents.setFluid(stack, more);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        ItemStack filled = stack.copyWithCount(1);
        ModComponents.setFluid(filled, more);
        return InteractionResultHolder.sidedSuccess(ItemUtils.createFilledResult(stack, player, filled), level.isClientSide);
    }
}
