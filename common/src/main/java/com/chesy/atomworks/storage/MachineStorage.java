package com.chesy.atomworks.storage;

import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Implemented by block entities that offer items or fluids to belts, funnels and pipes. */
public interface MachineStorage {
    @Nullable
    default WorldlyContainer getItems(@Nullable Direction side) {
        return null;
    }

    default List<MachineTank> getTanks(@Nullable Direction side) {
        return List.of();
    }
}
