package com.chesy.atomworks.platform.storage;

import com.chesy.atomworks.storage.MachineStorage;
import com.chesy.atomworks.storage.MachineTank;
import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.wrapper.SidedInvWrapper;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Slots and tanks of a machine for belts, funnels, hoppers and pipes. Every side is made when somebody asks for it. */
public final class MachineCapabilities implements ICapabilityProvider {
    private static final int SIDES = Direction.values().length + 1;

    private final MachineStorage storage;
    private final LazyOptional<?>[] items = new LazyOptional<?>[SIDES];
    private final LazyOptional<?>[] fluids = new LazyOptional<?>[SIDES];

    public MachineCapabilities(MachineStorage storage) {
        this.storage = storage;
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        int index = side == null ? SIDES - 1 : side.ordinal();
        if (capability == ForgeCapabilities.ITEM_HANDLER) {
            WorldlyContainer container = storage.getItems(side);
            if (container == null || container.getContainerSize() == 0) {
                return LazyOptional.empty();
            }
            if (items[index] == null) {
                items[index] = LazyOptional.of(() -> new SidedInvWrapper(container, side == null ? Direction.UP : side));
            }
            return items[index].cast();
        }
        if (capability == ForgeCapabilities.FLUID_HANDLER) {
            List<MachineTank> tanks = storage.getTanks(side);
            if (tanks.isEmpty()) {
                return LazyOptional.empty();
            }
            if (fluids[index] == null) {
                fluids[index] = LazyOptional.of(() -> new TankHandler(tanks));
            }
            return fluids[index].cast();
        }
        return LazyOptional.empty();
    }

    /** Pipes and funnels that kept an old answer ask again. */
    public void invalidate() {
        for (int i = 0; i < SIDES; i++) {
            if (items[i] != null) {
                items[i].invalidate();
                items[i] = null;
            }
            if (fluids[i] != null) {
                fluids[i].invalidate();
                fluids[i] = null;
            }
        }
    }
}
