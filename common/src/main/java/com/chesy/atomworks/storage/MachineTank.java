package com.chesy.atomworks.storage;

import com.chesy.atomworks.fluid.FluidAmount;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.function.Predicate;

/** Single fluid tank, amounts in mB. The rules only apply to pipes and players, machines use the internal methods. */
public class MachineTank {
    private final int capacity;
    private final boolean input;
    private final boolean output;
    private final Runnable onChange;
    private Predicate<Fluid> filter = fluid -> true;
    private Fluid fluid = Fluids.EMPTY;
    private int amount;
    private int fraction;

    public MachineTank(int capacity, boolean input, boolean output, Runnable onChange) {
        this.capacity = capacity;
        this.input = input;
        this.output = output;
        this.onChange = onChange;
    }

    public MachineTank filter(Predicate<Fluid> filter) {
        this.filter = filter;
        return this;
    }

    public Fluid fluid() {
        return fluid;
    }

    public int amount() {
        return amount;
    }

    public int capacity() {
        return capacity;
    }

    public int space() {
        return capacity - amount;
    }

    public float fill() {
        return amount / (float) capacity;
    }

    public boolean isEmpty() {
        return amount <= 0;
    }

    public boolean isInput() {
        return input;
    }

    public boolean isOutput() {
        return output;
    }

    public boolean accepts(Fluid other) {
        return other != Fluids.EMPTY && filter.test(other);
    }

    /** Insertion from outside. Returns the accepted amount. */
    public int insert(Fluid other, int max, boolean simulate) {
        return input && accepts(other) ? add(other, max, simulate) : 0;
    }

    /** Extraction from outside. Returns the removed amount. */
    public int extract(int max, boolean simulate) {
        return output ? remove(max, simulate) : 0;
    }

    public int add(Fluid other, int max, boolean simulate) {
        if (max <= 0 || other == Fluids.EMPTY || !isEmpty() && other != fluid) {
            return 0;
        }
        int added = Math.min(max, capacity - amount);
        if (added > 0 && !simulate) {
            set(other, amount + added);
        }
        return added;
    }

    public int remove(int max, boolean simulate) {
        int removed = Math.min(max, amount);
        if (removed > 0 && !simulate) {
            set(fluid, amount - removed);
        }
        return Math.max(removed, 0);
    }

    public void set(Fluid newFluid, int newAmount) {
        if (newAmount <= 0) {
            newFluid = Fluids.EMPTY;
            newAmount = 0;
        }
        if (newFluid == fluid && newAmount == amount) {
            return;
        }
        if (newFluid != fluid) {
            fraction = 0;
        }
        fluid = newFluid;
        amount = newAmount;
        onChange.run();
    }

    /** Used by loader transactions to roll back without extra update calls. */
    public void restore(FluidAmount snapshot) {
        fluid = snapshot.fluid();
        amount = snapshot.amount();
    }

    /** Fabric pipes move droplets, 81 of them are one mB. This is the part below one mB, machines ignore it. */
    public int fraction() {
        return fraction;
    }

    public void setFraction(int droplets) {
        fraction = isEmpty() ? 0 : droplets;
    }

    public FluidAmount snapshot() {
        return new FluidAmount(fluid, amount);
    }

    public void changed() {
        onChange.run();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (!isEmpty()) {
            tag.putString("Fluid", BuiltInRegistries.FLUID.getKey(fluid).toString());
            tag.putInt("Amount", amount);
        }
        return tag;
    }

    public void load(CompoundTag tag) {
        ResourceLocation id = tag.contains("Fluid") ? ResourceLocation.tryParse(tag.getString("Fluid")) : null;
        fluid = id == null ? Fluids.EMPTY : BuiltInRegistries.FLUID.get(id);
        amount = fluid == Fluids.EMPTY ? 0 : Math.min(tag.getInt("Amount"), capacity);
    }

    /** Comparator signal for a fill level from zero to one, only an empty tank gives none. */
    public static int comparator(float fill) {
        return Mth.floor(fill * 14) + (fill > 0 ? 1 : 0);
    }
}
