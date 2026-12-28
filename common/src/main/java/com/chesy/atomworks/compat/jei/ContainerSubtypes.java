package com.chesy.atomworks.compat.jei;

import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.fluid.ItemFluid;
import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** Canisters with different fluids are different entries, the amount does not matter. */
final class ContainerSubtypes implements IIngredientSubtypeInterpreter<ItemStack> {
    @Override
    public String apply(ItemStack stack, UidContext context) {
        FluidAmount contents = ItemFluid.get(stack);
        return contents.isEmpty() ? NONE : BuiltInRegistries.FLUID.getKey(contents.fluid()).toString();
    }
}
