package com.chesy.atomworks.content.electric;

import com.chesy.atomworks.content.control.Monitored;
import com.chesy.atomworks.machine.GoggleText;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Stores electricity. A redstone signal holds it back. */
public class BatteryBlockEntity extends SmartBlockEntity implements EnergyHolder, IHaveGoggleInformation, Monitored {
    public static final int CAPACITY = 4_000_000;
    public static final int RATE = 4096;
    private static final int SYNC_INTERVAL = 10;
    private static final float LOW = 0.1f;

    private final EnergyBuffer buffer = new EnergyBuffer(CAPACITY, this::setChanged);
    private final EnergyPort in = buffer.port(RATE, 0);
    private final EnergyPort out = buffer.port(0, RATE);
    private boolean powered;
    private int before;
    /** Average change per tick. */
    private float flow;
    private int synced;
    private int comparator;

    public BatteryBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Override
    public void initialize() {
        super.initialize();
        before = buffer.stored();
        updateSignal();
    }

    void updateSignal() {
        if (!level.isClientSide) {
            powered = level.hasNeighborSignal(worldPosition);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide) {
            return;
        }
        if (!powered) {
            Electricity.push(level, worldPosition, front(), buffer, RATE);
        }
        if (level.getGameTime() % SYNC_INTERVAL != 0) {
            return;
        }
        flow = (buffer.stored() - before) / (float) SYNC_INTERVAL;
        before = buffer.stored();
        int state = java.util.Objects.hash(before, flow, powered);
        if (state != synced) {
            synced = state;
            sendData();
        }
        if (comparatorLevel() != comparator) {
            comparator = comparatorLevel();
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    private Direction front() {
        return getBlockState().getValue(BatteryBlock.FACING);
    }

    @Override
    public @Nullable EnergyPort energy(@Nullable Direction side) {
        return side == front() ? powered ? null : out : in;
    }

    public EnergyBuffer buffer() {
        return buffer;
    }

    public float fill() {
        return buffer.fill();
    }

    public float flow() {
        return flow;
    }

    @Override
    public List<Reading> readings() {
        return List.of(
            new Reading("charge", fill(), Math.round(fill() * 100) + "%", isAlarm()),
            new Reading("battery_flow", 0.5f + flow / RATE / 2, (flow > 0 ? "+" : flow < 0 ? "-" : "") + Electricity.rate(Math.abs(flow))));
    }

    @Override
    public boolean isAlarm() {
        return fill() < LOW;
    }

    public int comparatorLevel() {
        return buffer.stored() == 0 ? 0 : 1 + (int) (14 * buffer.fill());
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt("Energy", buffer.stored());
        if (clientPacket) {
            tag.putFloat("Flow", flow);
            tag.putBoolean("Powered", powered);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        buffer.load(tag.getInt("Energy"));
        if (clientPacket) {
            flow = tag.getFloat("Flow");
            powered = tag.getBoolean("Powered");
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        buffer.load(input.getOrDefault(ElectricContent.STORED_ENERGY.get(), 0));
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (buffer.stored() > 0) {
            components.set(ElectricContent.STORED_ENERGY.get(), buffer.stored());
        }
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("Energy");
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        GoggleText.progress(tooltip, fill());
        GoggleText.line(tooltip, Component.literal(String.format("%,d", buffer.stored())).withStyle(ChatFormatting.GOLD)
            .append(Component.literal(" / " + Electricity.format(CAPACITY)).withStyle(ChatFormatting.DARK_GRAY)));
        if (powered) {
            GoggleText.line(tooltip, "battery_held", ChatFormatting.RED);
        }
        if (Math.abs(flow) >= 1) {
            int ticks = Mth.floor(flow > 0 ? buffer.space() / flow : buffer.stored() / -flow);
            GoggleText.line(tooltip, flow > 0 ? "battery_in" : "battery_out", ChatFormatting.GRAY, Component.literal(Electricity.rate(Math.abs(flow))).withStyle(ChatFormatting.AQUA));
            GoggleText.line(tooltip, flow > 0 ? "full_in" : "empty_in", ChatFormatting.GRAY, Component.literal(StringUtil.formatTickDuration(ticks, 20)).withStyle(ChatFormatting.AQUA));
        }
        return true;
    }
}
