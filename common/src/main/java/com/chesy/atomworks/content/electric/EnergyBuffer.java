package com.chesy.atomworks.content.electric;

import net.minecraft.util.Mth;

/** Stores energy for a machine. Ports decide what the outside may do with it. */
public class EnergyBuffer {
    private final int capacity;
    private final Runnable onChange;
    private int stored;

    public EnergyBuffer(int capacity, Runnable onChange) {
        this.capacity = capacity;
        this.onChange = onChange;
    }

    public int stored() {
        return stored;
    }

    public int capacity() {
        return capacity;
    }

    public int space() {
        return capacity - stored;
    }

    public float fill() {
        return stored / (float) capacity;
    }

    public void set(int amount) {
        int next = Mth.clamp(amount, 0, capacity);
        if (next != stored) {
            stored = next;
            onChange.run();
        }
    }

    /** For loading, tells nobody. */
    void load(int amount) {
        stored = Mth.clamp(amount, 0, capacity);
    }

    public int add(int amount, boolean simulate) {
        int moved = Mth.clamp(amount, 0, space());
        if (!simulate && moved > 0) {
            set(stored + moved);
        }
        return moved;
    }

    public int remove(int amount, boolean simulate) {
        int moved = Mth.clamp(amount, 0, stored);
        if (!simulate && moved > 0) {
            set(stored - moved);
        }
        return moved;
    }

    /** The limits are per call, a limit of zero closes that way. */
    public EnergyPort port(int maxIn, int maxOut) {
        return new Port(maxIn, maxOut);
    }

    private class Port implements EnergyPort {
        private final int maxIn;
        private final int maxOut;

        Port(int maxIn, int maxOut) {
            this.maxIn = maxIn;
            this.maxOut = maxOut;
        }

        @Override
        public int insert(int amount, boolean simulate) {
            return add(Math.min(amount, maxIn), simulate);
        }

        @Override
        public int extract(int amount, boolean simulate) {
            return remove(Math.min(amount, maxOut), simulate);
        }

        @Override
        public int stored() {
            return stored;
        }

        @Override
        public int capacity() {
            return capacity;
        }

        @Override
        public boolean canInsert() {
            return maxIn > 0;
        }

        @Override
        public boolean canExtract() {
            return maxOut > 0;
        }
    }
}
