package com.chesy.atomworks.registry;

import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.platform.Services;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;

public final class ModComponents {
    public static final RegistryHandler<DataComponentType<FluidAmount>> FLUID_CONTENTS = Services.REGISTRY.register(Registries.DATA_COMPONENT_TYPE, "fluid_contents",
        () -> DataComponentType.<FluidAmount>builder().persistent(FluidAmount.CODEC).networkSynchronized(FluidAmount.STREAM_CODEC).build());

    private ModComponents() {
    }

    static void init() {
    }

    public static FluidAmount fluid(ItemStack stack) {
        return stack.getOrDefault(FLUID_CONTENTS.get(), FluidAmount.EMPTY);
    }

    /** Filled containers do not stack. */
    public static void setFluid(ItemStack stack, FluidAmount contents) {
        if (contents.isEmpty()) {
            stack.remove(FLUID_CONTENTS.get());
        } else {
            stack.set(FLUID_CONTENTS.get(), contents);
        }
        stack.set(DataComponents.MAX_STACK_SIZE, contents.isEmpty() ? stack.getItem().components().getOrDefault(DataComponents.MAX_STACK_SIZE, 1) : 1);
    }
}
