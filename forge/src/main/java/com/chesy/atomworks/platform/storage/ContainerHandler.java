package com.chesy.atomworks.platform.storage;

import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.fluid.ItemFluid;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

/** Item that keeps its fluid in its tag. */
public record ContainerHandler(ItemStack stack, int capacity, Predicate<Fluid> filter) implements IFluidHandlerItem, ICapabilityProvider {
    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        return capability == ForgeCapabilities.FLUID_HANDLER_ITEM ? LazyOptional.<IFluidHandlerItem>of(() -> this).cast() : LazyOptional.empty();
    }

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
        FluidAmount contents = ItemFluid.get(stack);
        return contents.isEmpty() ? FluidStack.EMPTY : new FluidStack(contents.fluid(), contents.amount());
    }

    @Override
    public int getTankCapacity(int tank) {
        return capacity;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack fluid) {
        return !fluid.hasTag() && filter.test(fluid.getFluid());
    }

    /** Create spouts ask with the whole stack and then fill a single item, so only the real transfer needs a stack of one. */
    @Override
    public int fill(FluidStack resource, FluidAction action) {
        FluidAmount contents = ItemFluid.get(stack);
        if (stack.getCount() != 1 && action.execute() || resource.isEmpty() || !isFluidValid(0, resource) || !contents.isEmpty() && contents.fluid() != resource.getFluid()) {
            return 0;
        }
        int filled = Math.min(capacity - contents.amount(), resource.getAmount());
        if (filled > 0 && action.execute()) {
            ItemFluid.set(stack, new FluidAmount(resource.getFluid(), contents.amount() + filled));
        }
        return filled;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return ItemFluid.get(stack).fluid() == resource.getFluid() ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        FluidAmount contents = ItemFluid.get(stack);
        int drained = Math.min(contents.amount(), maxDrain);
        if (stack.getCount() != 1 || contents.isEmpty() || drained <= 0) {
            return FluidStack.EMPTY;
        }
        if (action.execute()) {
            ItemFluid.set(stack, new FluidAmount(contents.fluid(), contents.amount() - drained));
        }
        return new FluidStack(contents.fluid(), drained);
    }
}
