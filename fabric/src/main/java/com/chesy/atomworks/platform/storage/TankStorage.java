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

import java.util.ArrayList;
import java.util.List;

/** Shows one machine tank to pipes. Tanks count whole mB, so droplets are only moved in steps of 81. */
public class TankStorage extends SnapshotParticipant<FluidAmount> implements SingleSlotStorage<FluidVariant> {
    public static final long DROPLETS = FluidConstants.BUCKET / 1000;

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
        if (!resource.getComponents().isEmpty()) {
            return 0;
        }
        int wanted = (int) Math.min(maxAmount / DROPLETS, Integer.MAX_VALUE);
        int inserted = tank.insert(resource.getFluid(), wanted, true);
        if (inserted <= 0) {
            return 0;
        }
        updateSnapshots(transaction);
        tank.restore(new FluidAmount(resource.getFluid(), tank.amount() + inserted));
        return inserted * DROPLETS;
    }

    @Override
    public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
        if (tank.isEmpty() || resource.getFluid() != tank.fluid()) {
            return 0;
        }
        int extracted = tank.extract((int) Math.min(maxAmount / DROPLETS, Integer.MAX_VALUE), true);
        if (extracted <= 0) {
            return 0;
        }
        updateSnapshots(transaction);
        int rest = tank.amount() - extracted;
        tank.restore(rest == 0 ? FluidAmount.EMPTY : new FluidAmount(tank.fluid(), rest));
        return extracted * DROPLETS;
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
        return tank.amount() * DROPLETS;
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
    protected FluidAmount createSnapshot() {
        return tank.snapshot();
    }

    @Override
    protected void readSnapshot(FluidAmount snapshot) {
        tank.restore(snapshot);
    }

    @Override
    protected void onFinalCommit() {
        tank.changed();
    }
}
