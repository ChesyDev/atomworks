package com.chesy.atomworks.fluid;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Reads and writes the fluid inside an item. */
public final class ItemFluid {
    public static final String KEY = "Fluid";

    private ItemFluid() {
    }

    public static FluidAmount get(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(KEY, Tag.TAG_COMPOUND)) {
            return FluidAmount.EMPTY;
        }
        CompoundTag contents = tag.getCompound(KEY);
        ResourceLocation id = ResourceLocation.tryParse(contents.getString("Id"));
        FluidAmount amount = id == null ? FluidAmount.EMPTY : new FluidAmount(BuiltInRegistries.FLUID.get(id), contents.getInt("Amount"));
        return amount.isEmpty() ? FluidAmount.EMPTY : amount;
    }

    public static void set(ItemStack stack, FluidAmount amount) {
        if (amount.isEmpty()) {
            stack.removeTagKey(KEY);
            return;
        }
        CompoundTag contents = new CompoundTag();
        contents.putString("Id", BuiltInRegistries.FLUID.getKey(amount.fluid()).toString());
        contents.putInt("Amount", amount.amount());
        stack.addTagElement(KEY, contents);
    }
}
