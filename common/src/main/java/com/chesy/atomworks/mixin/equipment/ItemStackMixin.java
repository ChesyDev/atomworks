package com.chesy.atomworks.mixin.equipment;

import com.chesy.atomworks.content.equipment.FluidContainerItem;
import com.chesy.atomworks.content.equipment.PlasmaCutterItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Filled containers do not stack, and the plasma cutter only harvests with gas. Items of this Minecraft version cannot decide that by stack. */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @Inject(method = "getMaxStackSize", at = @At("HEAD"), cancellable = true)
    private void atomworks$keepFilledContainersApart(CallbackInfoReturnable<Integer> info) {
        ItemStack stack = (ItemStack) (Object) this;
        if (stack.getItem() instanceof FluidContainerItem && FluidContainerItem.amount(stack) > 0) {
            info.setReturnValue(1);
        }
    }

    @Inject(method = "isCorrectToolForDrops", at = @At("HEAD"), cancellable = true)
    private void atomworks$cutterNeedsGas(BlockState state, CallbackInfoReturnable<Boolean> info) {
        ItemStack stack = (ItemStack) (Object) this;
        if (stack.getItem() instanceof PlasmaCutterItem) {
            info.setReturnValue(PlasmaCutterItem.canHarvest(stack, state));
        }
    }
}
