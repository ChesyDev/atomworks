package com.chesy.atomworks.content.knowledge;

import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.registry.ModComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

/** Finds the element of an item, or of the fluid inside of it. */
public final class Samples {
    private Samples() {
    }

    @Nullable
    public static Element elementOf(ItemStack stack) {
        Element element = Element.of(stack);
        return element != null || stack.isEmpty() ? element : elementOf(ModComponents.fluid(stack).fluid());
    }

    @Nullable
    public static Element elementOf(Fluid fluid) {
        FluidDefinition definition = ChemicalFluid.definitionOf(fluid);
        return definition == null ? null : definition.element();
    }
}
