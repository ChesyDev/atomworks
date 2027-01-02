package com.chesy.atomworks.content.gas;

import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.fluid.FluidKind;
import com.chesy.atomworks.machine.GoggleText;
import com.chesy.atomworks.storage.MachineStorage;
import com.chesy.atomworks.storage.MachineTank;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Keeps liquid gases cold, nothing boils off in here. */
public class CryogenicTankBlockEntity extends SmartBlockEntity implements MachineStorage, IHaveGoggleInformation {
    private static final int CAPACITY = 32000;
    private static final int FLOW = 2000;

    private final MachineTank tank = new MachineTank(CAPACITY, true, true, this::tankChanged).filter(CryogenicTankBlockEntity::isCold);
    private final List<MachineTank> tanks = List.of(tank);
    private final ThrottledSync sync = new ThrottledSync();

    public CryogenicTankBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    private static boolean isCold(Fluid fluid) {
        FluidDefinition definition = ChemicalFluid.definitionOf(fluid);
        return definition != null && definition.kind() == FluidKind.CRYO;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) {
            return;
        }
        if (!tank.isEmpty() && level.getBlockEntity(worldPosition.below()) instanceof CryogenicTankBlockEntity below) {
            tank.remove(below.tank.add(tank.fluid(), Math.min(FLOW, tank.amount()), false), false);
        }
        if (sync.tick()) {
            sendData();
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    private void tankChanged() {
        sync.queue();
        if (level != null && !level.isClientSide) {
            setChanged();
        }
    }

    public MachineTank tank() {
        return tank;
    }

    @Override
    public List<MachineTank> getTanks(@Nullable Direction side) {
        return tanks;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("Tank", tank.save());
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        tank.load(tag.getCompound("Tank"));
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        if (tank.isEmpty()) {
            GoggleText.line(tooltip, "empty", ChatFormatting.DARK_GRAY);
        } else {
            GoggleText.tank(tooltip, tank);
        }
        return true;
    }
}
