package com.chesy.atomworks.compat.jei;

import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.registry.ModComponents;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Canisters with different fluids are different entries, the amount does not matter. */
final class ContainerSubtypes implements ISubtypeInterpreter<ItemStack> {
    @Override
    @Nullable
    public Object getSubtypeData(ItemStack stack, UidContext context) {
        FluidAmount contents = ModComponents.fluid(stack);
        return contents.isEmpty() ? null : contents.fluid();
    }

    @Override
    public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
        FluidAmount contents = ModComponents.fluid(stack);
        return contents.isEmpty() ? "" : BuiltInRegistries.FLUID.getKey(contents.fluid()).toString();
    }
}
