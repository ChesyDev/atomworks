package com.chesy.atomworks.content.control;

import com.chesy.atomworks.compat.Ships;
import com.chesy.atomworks.machine.GoggleText;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/** Looks at one machine from far away, several times per second. */
public abstract class ControlBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    public static final int RANGE = 64;
    private static final int STEP = 5;

    /** The names are lang keys. */
    enum Link {
        NONE, NO_SIGNAL, LOST, CONNECTED
    }

    /** Relative to this block, so that a moved control room keeps its connections. */
    @Nullable
    private BlockPos offset;
    private Link link = Link.NONE;
    private String machine = "";

    protected ControlBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    static boolean inRange(Level level, BlockPos from, BlockPos to) {
        Vec3 a = Ships.instance.toWorld(level, Vec3.atCenterOf(from));
        return a.closerThan(Ships.instance.toWorld(level, Vec3.atCenterOf(to)), RANGE + 0.5);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    void connect(@Nullable BlockPos target) {
        offset = target == null ? null : target.subtract(worldPosition);
        setChanged();
        if (level != null && !level.isClientSide) {
            look();
        }
    }

    @Nullable
    BlockPos target() {
        return offset == null ? null : worldPosition.offset(offset);
    }

    Link link() {
        return link;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level.isClientSide && (level.getGameTime() + worldPosition.hashCode()) % STEP == 0) {
            look();
        }
    }

    private void look() {
        BlockPos target = target();
        Monitored found = null;
        Link before = link;
        if (target == null) {
            link = Link.NONE;
        } else if (!level.isLoaded(target) || !inRange(level, worldPosition, target)) {
            link = Link.NO_SIGNAL;
        } else if (level.getBlockEntity(target) instanceof Monitored monitored) {
            link = Link.CONNECTED;
            found = monitored.source();
            String name = level.getBlockState(target).getBlock().getDescriptionId();
            if (!name.equals(machine)) {
                machine = name;
                before = null;
            }
        } else {
            link = Link.LOST;
        }
        if (link != before) {
            notifyUpdate();
        }
        update(found);
    }

    /** Called on the server with the machine, or null while there is no connection. */
    protected abstract void update(@Nullable Monitored machine);

    protected void setActive(boolean active) {
        if (getBlockState().getValue(ControlBlock.ACTIVE) != active) {
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(ControlBlock.ACTIVE, active));
        }
    }

    public boolean isActive() {
        return getBlockState().getValue(ControlBlock.ACTIVE);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (offset != null) {
            tag.put("Target", NbtUtils.writeBlockPos(offset));
        }
        tag.putInt("Link", link.ordinal());
        tag.putString("Machine", machine);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        offset = NbtUtils.readBlockPos(tag, "Target").orElse(null);
        link = Link.values()[Math.floorMod(tag.getInt("Link"), Link.values().length)];
        machine = tag.getString("Machine");
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        ChatFormatting color = link == Link.CONNECTED ? ChatFormatting.GRAY : link == Link.NONE ? ChatFormatting.DARK_GRAY : ChatFormatting.RED;
        GoggleText.line(tooltip, "control_" + link.name().toLowerCase(Locale.ROOT), color, Component.translatable(machine).withStyle(ChatFormatting.AQUA));
        return true;
    }
}
