package com.chesy.atomworks.platform.storage;

import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.registry.ModComponents;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

import java.util.function.Predicate;

/** Item that keeps its fluid in the fluid_contents component. */
public record ContainerStorage(ContainerItemContext context, int capacity, Predicate<Fluid> filter) implements SingleSlotStorage<FluidVariant> {
    private FluidAmount contents() {
        return context.getItemVariant().isBlank() ? FluidAmount.EMPTY : ModComponents.fluid(context.getItemVariant().toStack());
    }

    private boolean replace(FluidAmount contents, TransactionContext transaction) {
        ItemStack stack = context.getItemVariant().toStack();
        ModComponents.setFluid(stack, contents);
        return context.exchange(ItemVariant.of(stack), 1, transaction) == 1;
    }

    @Override
    public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
        FluidAmount contents = contents();
        if (context.getAmount() < 1 || !resource.getComponents().isEmpty() || !filter.test(resource.getFluid()) || !contents.isEmpty() && contents.fluid() != resource.getFluid()) {
            return 0;
        }
        int filled = (int) Math.min(capacity - contents.amount(), maxAmount / TankStorage.DROPLETS);
        return filled > 0 && replace(new FluidAmount(resource.getFluid(), contents.amount() + filled), transaction) ? filled * TankStorage.DROPLETS : 0;
    }

    @Override
    public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
        FluidAmount contents = contents();
        if (context.getAmount() < 1 || contents.isEmpty() || contents.fluid() != resource.getFluid()) {
            return 0;
        }
        int drained = (int) Math.min(contents.amount(), maxAmount / TankStorage.DROPLETS);
        return drained > 0 && replace(new FluidAmount(contents.fluid(), contents.amount() - drained), transaction) ? drained * TankStorage.DROPLETS : 0;
    }

    @Override
    public boolean isResourceBlank() {
        return contents().isEmpty();
    }

    @Override
    public FluidVariant getResource() {
        return FluidVariant.of(contents().fluid());
    }

    @Override
    public long getAmount() {
        return contents().amount() * TankStorage.DROPLETS;
    }

    @Override
    public long getCapacity() {
        return capacity * TankStorage.DROPLETS;
    }
}
