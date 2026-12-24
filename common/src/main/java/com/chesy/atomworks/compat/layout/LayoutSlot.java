package com.chesy.atomworks.compat.layout;

import com.chesy.atomworks.fluid.FluidAmount;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * One slot of a recipe view. The position is the inner area of 16 by 16 pixels. It holds items or fluids, several entries are alternatives.
 * The notes belong under the tooltip of the ingredient.
 */
public record LayoutSlot(Role role, int x, int y, List<ItemStack> items, List<FluidAmount> fluids, float chance, List<Component> notes) {
    public enum Role {
        INPUT,
        /** Stays in the machine. */
        CATALYST,
        /** Extra item that is used up, such as an empty ion trap. */
        CONTAINER,
        OUTPUT
    }

    public boolean isFluid() {
        return !fluids.isEmpty();
    }

    public boolean isEmpty() {
        return items.isEmpty() && fluids.isEmpty();
    }

    public boolean isOutput() {
        return role == Role.OUTPUT;
    }

    public boolean contains(double mouseX, double mouseY) {
        return mouseX >= x - 1 && mouseY >= y - 1 && mouseX < x + 17 && mouseY < y + 17;
    }
}
