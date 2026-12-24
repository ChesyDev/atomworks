package com.chesy.atomworks.content.gas;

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
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Holds one product of the column. The base below fills it, pipes on the sides empty it. */
public class DistillationTrayBlockEntity extends SmartBlockEntity implements MachineStorage, IHaveGoggleInformation {
    private static final int CAPACITY = 4000;

    private final MachineTank tank = new MachineTank(CAPACITY, false, true, this::tankChanged);
    private final List<MachineTank> tanks = List.of(tank);
    private final ThrottledSync sync = new ThrottledSync();

    public DistillationTrayBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Override
    public void tick() {
        super.tick();
        if (level != null && !level.isClientSide && sync.tick()) {
            sendData();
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

    /** Number counted from the base, 0 without a base. */
    public int number() {
        return getBlockState().getValue(DistillationTrayBlock.LEVEL);
    }

    /** True while the base sends product up to this tray, only known on the client. */
    public boolean isLit() {
        int number = number();
        return number > 0 && level != null && level.getBlockEntity(worldPosition.below(number)) instanceof DistillationBaseBlockEntity base && base.litTrays() >= number;
    }

    @Override
    public List<MachineTank> getTanks(@Nullable Direction side) {
        return side == Direction.DOWN ? List.of() : tanks;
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
        if (number() == 0) {
            GoggleText.line(tooltip, "column_loose", ChatFormatting.RED);
        } else {
            GoggleText.line(tooltip, "column_output", ChatFormatting.GRAY, Component.literal(String.valueOf(number())).withStyle(ChatFormatting.AQUA));
        }
        if (tank.isEmpty()) {
            GoggleText.line(tooltip, "empty", ChatFormatting.DARK_GRAY);
        } else {
            GoggleText.tank(tooltip, tank);
        }
        return true;
    }
}
