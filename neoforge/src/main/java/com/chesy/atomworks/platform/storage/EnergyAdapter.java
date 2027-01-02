package com.chesy.atomworks.platform.storage;

import com.chesy.atomworks.content.electric.EnergyPort;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Shows our energy to other mods. */
public record EnergyAdapter(EnergyPort port) implements IEnergyStorage {
    @Override
    public int receiveEnergy(int amount, boolean simulate) {
        return port.canInsert() ? port.insert(amount, simulate) : 0;
    }

    @Override
    public int extractEnergy(int amount, boolean simulate) {
        return port.canExtract() ? port.extract(amount, simulate) : 0;
    }

    @Override
    public int getEnergyStored() {
        return port.stored();
    }

    @Override
    public int getMaxEnergyStored() {
        return port.capacity();
    }

    @Override
    public boolean canExtract() {
        return port.canExtract();
    }

    @Override
    public boolean canReceive() {
        return port.canInsert();
    }
}
