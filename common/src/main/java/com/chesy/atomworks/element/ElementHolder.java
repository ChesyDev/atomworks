package com.chesy.atomworks.element;

import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Implemented by items that carry a known element. */
public interface ElementHolder {
    @Nullable
    Element getElement(ItemStack stack);
}
