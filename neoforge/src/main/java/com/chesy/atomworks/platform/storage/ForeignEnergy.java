package com.chesy.atomworks.platform.storage;

import com.chesy.atomworks.content.electric.EnergyPort;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Lets our machines use the energy of other mods. */
public record ForeignEnergy(IEnergyStorage storage) implements EnergyPort {
    @Override
    public int insert(int amount, boolean simulate) {
        return storage.receiveEnergy(amount, simulate);
    }

    @Override
    public int extract(int amount, boolean simulate) {
        return storage.extractEnergy(amount, simulate);
    }

    @Override
    public int stored() {
        return storage.getEnergyStored();
    }

    @Override
    public int capacity() {
        return storage.getMaxEnergyStored();
    }

    @Override
    public boolean canInsert() {
        return storage.canReceive();
    }

    @Override
    public boolean canExtract() {
        return storage.canExtract();
    }
}
