package com.chesy.atomworks.platform.storage;

import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.registry.ModComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

import java.util.function.Predicate;

/** Item that keeps its fluid in the fluid_contents component. */
public record ContainerHandler(ItemStack stack, int capacity, Predicate<Fluid> filter) implements IFluidHandlerItem {
    @Override
    public ItemStack getContainer() {
        return stack;
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        FluidAmount contents = ModComponents.fluid(stack);
        return contents.isEmpty() ? FluidStack.EMPTY : new FluidStack(contents.fluid(), contents.amount());
    }

    @Override
    public int getTankCapacity(int tank) {
        return capacity;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack fluid) {
        return fluid.isComponentsPatchEmpty() && filter.test(fluid.getFluid());
    }

    /** Create spouts ask with the whole stack and then fill a single item, so only the real transfer needs a stack of one. */
    @Override
    public int fill(FluidStack resource, FluidAction action) {
        FluidAmount contents = ModComponents.fluid(stack);
        if (stack.getCount() != 1 && action.execute() || resource.isEmpty() || !isFluidValid(0, resource) || !contents.isEmpty() && contents.fluid() != resource.getFluid()) {
            return 0;
        }
        int filled = Math.min(capacity - contents.amount(), resource.getAmount());
        if (filled > 0 && action.execute()) {
            ModComponents.setFluid(stack, new FluidAmount(resource.getFluid(), contents.amount() + filled));
        }
        return filled;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return ModComponents.fluid(stack).fluid() == resource.getFluid() ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        FluidAmount contents = ModComponents.fluid(stack);
        int drained = Math.min(contents.amount(), maxDrain);
        if (stack.getCount() != 1 || contents.isEmpty() || drained <= 0) {
            return FluidStack.EMPTY;
        }
        if (action.execute()) {
            ModComponents.setFluid(stack, new FluidAmount(contents.fluid(), contents.amount() - drained));
        }
        return new FluidStack(contents.fluid(), drained);
    }
}
