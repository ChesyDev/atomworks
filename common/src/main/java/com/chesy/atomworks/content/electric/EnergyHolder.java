package com.chesy.atomworks.content.electric;

import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/** Block entity with places for cables. */
public interface EnergyHolder {
    @Nullable
    EnergyPort energy(@Nullable Direction side);
}
