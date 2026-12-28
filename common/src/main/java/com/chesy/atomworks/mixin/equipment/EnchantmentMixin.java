package com.chesy.atomworks.mixin.equipment;

import com.chesy.atomworks.content.equipment.PlasmaCutterItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The plasma cutter takes the enchantments of digging tools from books. */
@Mixin(Enchantment.class)
public abstract class EnchantmentMixin {
    @Shadow
    @Final
    public EnchantmentCategory category;

    @Inject(method = "canEnchant", at = @At("HEAD"), cancellable = true)
    private void atomworks$enchantCutter(ItemStack stack, CallbackInfoReturnable<Boolean> info) {
        if (category == EnchantmentCategory.DIGGER && stack.getItem() instanceof PlasmaCutterItem) {
            info.setReturnValue(true);
        }
    }
}
