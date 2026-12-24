package com.chesy.atomworks.platform.storage;

import com.chesy.atomworks.storage.MachineTank;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.List;

/** Shows machine tanks to pipes. */
public record TankHandler(List<MachineTank> tanks) implements IFluidHandler {
    @Override
    public int getTanks() {
        return tanks.size();
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        MachineTank value = tanks.get(tank);
        return value.isEmpty() ? FluidStack.EMPTY : new FluidStack(value.fluid(), value.amount());
    }

    @Override
    public int getTankCapacity(int tank) {
        return tanks.get(tank).capacity();
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return tanks.get(tank).isInput() && tanks.get(tank).accepts(stack.getFluid());
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || !resource.isComponentsPatchEmpty()) {
            return 0;
        }
        for (MachineTank tank : tanks) {
            if (tank.isInput() && !tank.isEmpty() && tank.fluid() == resource.getFluid()) {
                return tank.insert(resource.getFluid(), resource.getAmount(), action.simulate());
            }
        }
        for (MachineTank tank : tanks) {
            if (tank.isEmpty()) {
                int filled = tank.insert(resource.getFluid(), resource.getAmount(), action.simulate());
                if (filled > 0) {
                    return filled;
                }
            }
        }
        return 0;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        for (MachineTank tank : tanks) {
            if (tank.isOutput() && !tank.isEmpty() && tank.fluid() == resource.getFluid()) {
                return new FluidStack(resource.getFluid(), tank.extract(resource.getAmount(), action.simulate()));
            }
        }
        return FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        for (MachineTank tank : tanks) {
            if (tank.isOutput() && !tank.isEmpty()) {
                return new FluidStack(tank.fluid(), tank.extract(maxDrain, action.simulate()));
            }
        }
        return FluidStack.EMPTY;
    }
}
