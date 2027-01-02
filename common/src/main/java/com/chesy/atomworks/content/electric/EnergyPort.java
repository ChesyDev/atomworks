package com.chesy.atomworks.content.electric;

/** Energy in FE that can move into or out of one side of a block. The loader module connects it to the energy system of other mods. */
public interface EnergyPort {
    /** Returns how much was taken in. */
    int insert(int amount, boolean simulate);

    /** Returns how much came out. */
    int extract(int amount, boolean simulate);

    int stored();

    int capacity();

    boolean canInsert();

    boolean canExtract();
}
