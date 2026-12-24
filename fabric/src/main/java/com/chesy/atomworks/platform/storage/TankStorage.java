package com.chesy.atomworks.platform.storage;

import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.storage.MachineTank;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.world.level.material.Fluid;

import java.util.ArrayList;
import java.util.List;

/** Shows one machine tank to pipes. Create asks for single droplets to find out what is in a tank, so they have to count too. */
public class TankStorage extends SnapshotParticipant<TankStorage.State> implements SingleSlotStorage<FluidVariant> {
    public static final long DROPLETS = FluidConstants.BUCKET / 1000;

    record State(FluidAmount contents, int fraction) {
    }

    private final MachineTank tank;

    public TankStorage(MachineTank tank) {
        this.tank = tank;
    }

    /** Prefers the tank that already holds the fluid. */
    public static Storage<FluidVariant> of(List<MachineTank> tanks) {
        List<TankStorage> parts = new ArrayList<>();
        tanks.forEach(tank -> parts.add(new TankStorage(tank)));
        return new CombinedStorage<>(parts) {
            @Override
            public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
                for (TankStorage part : parts) {
                    if (part.tank.isInput() && !part.tank.isEmpty() && part.tank.fluid() == resource.getFluid()) {
                        return part.insert(resource, maxAmount, transaction);
                    }
                }
                for (TankStorage part : parts) {
                    if (part.tank.isEmpty()) {
                        long inserted = part.insert(resource, maxAmount, transaction);
                        if (inserted > 0) {
                            return inserted;
                        }
                    }
                }
                return 0;
            }
        };
    }

    @Override
    public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
        Fluid fluid = resource.getFluid();
        if (!tank.isInput() || !tank.accepts(fluid) || !resource.getComponents().isEmpty() || !tank.isEmpty() && tank.fluid() != fluid) {
            return 0;
        }
        long inserted = Math.min(maxAmount, getCapacity() - getAmount());
        if (tank.isEmpty()) {
            inserted -= inserted % DROPLETS;
        }
        if (inserted <= 0) {
            return 0;
        }
        updateSnapshots(transaction);
        setDroplets(fluid, getAmount() + inserted);
        return inserted;
    }

    @Override
    public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
        long extracted = Math.min(maxAmount, getAmount());
        if (!tank.isOutput() || extracted <= 0 || resource.getFluid() != tank.fluid()) {
            return 0;
        }
        updateSnapshots(transaction);
        setDroplets(tank.fluid(), getAmount() - extracted);
        return extracted;
    }

    /** A rest below one mB is dropped. */
    private void setDroplets(Fluid fluid, long droplets) {
        int amount = (int) (droplets / DROPLETS);
        tank.restore(amount == 0 ? FluidAmount.EMPTY : new FluidAmount(fluid, amount));
        tank.setFraction((int) (droplets % DROPLETS));
    }

    @Override
    public boolean isResourceBlank() {
        return tank.isEmpty();
    }

    @Override
    public FluidVariant getResource() {
        return FluidVariant.of(tank.fluid());
    }

    @Override
    public long getAmount() {
        return tank.amount() * DROPLETS + tank.fraction();
    }

    @Override
    public long getCapacity() {
        return tank.capacity() * DROPLETS;
    }

    @Override
    public boolean supportsInsertion() {
        return tank.isInput();
    }

    @Override
    public boolean supportsExtraction() {
        return tank.isOutput();
    }

    @Override
    protected State createSnapshot() {
        return new State(tank.snapshot(), tank.fraction());
    }

    @Override
    protected void readSnapshot(State state) {
        tank.restore(state.contents);
        tank.setFraction(state.fraction);
    }

    @Override
    protected void onFinalCommit() {
        tank.changed();
    }
}
