package com.chesy.atomworks.content.power;

import com.chesy.atomworks.machine.GoggleText;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Locale;

/**
 * Stores rotation. Without a signal it is a consumer that charges with its speed, with a signal it is a generator until it is empty.
 * It always turns the way its shaft turned last and waits a moment between two changes, so Create never sees two directions at once
 * or a flickering shaft, both would break the drive line.
 */
public class AccumulatorBlockEntity extends GeneratingKineticBlockEntity {
    /** Stress units per RPM, both for charging and for discharging. */
    public static final int LOAD = 16;
    public static final int SPEED = 64;
    /** Ten minutes of full load, in stress units times ticks. */
    public static final int CAPACITY = LOAD * SPEED * 12000;
    private static final int IDLE_LOSS = LOAD * SPEED / 32;
    private static final int SWITCH_DELAY = 10;
    private static final int SYNC_INTERVAL = 10;

    public enum Mode {
        IDLE, CHARGING, DISCHARGING;

        private static Mode byName(String name) {
            for (Mode mode : values()) {
                if (mode.name().equals(name)) {
                    return mode;
                }
            }
            return IDLE;
        }
    }

    private final ShaftTakeover takeover = new ShaftTakeover();
    private int charge;
    /** Change of the charge per tick, negative while discharging. */
    private int flow;
    private int syncedFlow;
    private Mode mode = Mode.IDLE;
    private boolean powered;
    private float direction = 1;
    private int switchDelay;

    public AccumulatorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void initialize() {
        super.initialize();
        if (!level.isClientSide) {
            updateSignal();
        }
    }

    void updateSignal() {
        powered = level.hasNeighborSignal(worldPosition);
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide) {
            return;
        }
        if (takeover.isDue(this)) {
            updateGeneratedRotation();
        }
        if (switchDelay > 0) {
            switchDelay--;
        } else {
            Mode wanted = powered ? charge > 0 ? Mode.DISCHARGING : Mode.IDLE : charge < CAPACITY ? Mode.CHARGING : Mode.IDLE;
            if (wanted != mode) {
                switchTo(wanted);
            }
        }
        flow = flowPerTick();
        if (flow != 0) {
            changeCharge(flow);
        }
        if (flow != syncedFlow && level.getGameTime() % SYNC_INTERVAL == 0) {
            syncedFlow = flow;
            sendData();
        }
    }

    @Override
    public void setSpeed(float speed) {
        super.setSpeed(speed);
        if (speed != 0) {
            direction = Math.signum(speed);
        }
    }

    @Override
    public void removeSource() {
        super.removeSource();
        reActivateSource = false;
    }

    private void switchTo(Mode next) {
        boolean generatorChanged = mode == Mode.DISCHARGING || next == Mode.DISCHARGING;
        mode = next;
        switchDelay = SWITCH_DELAY;
        if (generatorChanged) {
            updateGeneratedRotation();
        } else {
            if (hasNetwork()) {
                getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
            }
            notifyUpdate();
        }
    }

    /** A generator only loses what its share of the network load is, a turning shaft without load is almost free. */
    private int flowPerTick() {
        float speed = Math.abs(getSpeed());
        if (speed == 0) {
            return 0;
        }
        return switch (mode) {
            case CHARGING -> Math.round(speed * LOAD);
            case DISCHARGING -> -Math.max(IDLE_LOSS, Math.round(LOAD * SPEED * (capacity > 0 ? Mth.clamp(stress / capacity, 0, 1) : 0)));
            case IDLE -> 0;
        };
    }

    private void changeCharge(int amount) {
        int comparator = comparatorLevel();
        int percent = percent();
        charge = Mth.clamp(charge + amount, 0, CAPACITY);
        level.blockEntityChanged(worldPosition);
        if (comparator != comparatorLevel()) {
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
        if (percent != percent()) {
            sendData();
        }
    }

    public int charge() {
        return charge;
    }

    public void setCharge(int value) {
        changeCharge(value - charge);
        sendData();
    }

    public float fill() {
        return charge / (float) CAPACITY;
    }

    private int percent() {
        return (int) (charge * 100L / CAPACITY);
    }

    public int comparatorLevel() {
        return charge == 0 ? 0 : 1 + (int) (charge * 14L / CAPACITY);
    }

    public Mode mode() {
        return mode;
    }

    /** True while energy moves in or out, for the lamp. */
    public boolean isActive() {
        return mode != Mode.IDLE && getSpeed() != 0;
    }

    @Override
    public float getGeneratedSpeed() {
        return mode == Mode.DISCHARGING ? SPEED * direction : 0;
    }

    @Override
    public float calculateAddedStressCapacity() {
        lastCapacityProvided = mode == Mode.DISCHARGING ? LOAD : 0;
        return lastCapacityProvided;
    }

    @Override
    public float calculateStressApplied() {
        lastStressApplied = mode == Mode.CHARGING ? LOAD : 0;
        return lastStressApplied;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.putInt("Charge", charge);
        tag.putInt("Flow", flow);
        tag.putString("Mode", mode.name());
        tag.putFloat("Direction", direction);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        charge = Mth.clamp(tag.getInt("Charge"), 0, CAPACITY);
        flow = tag.getInt("Flow");
        mode = Mode.byName(tag.getString("Mode"));
        direction = tag.getFloat("Direction") < 0 ? -1 : 1;
        super.read(tag, registries, clientPacket);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        charge = Mth.clamp(input.getOrDefault(PowerContent.STORED_ROTATION.get(), 0), 0, CAPACITY);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (charge > 0) {
            components.set(PowerContent.STORED_ROTATION.get(), charge);
        }
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("Charge");
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        GoggleText.progress(tooltip, fill());
        String state = charge == 0 && mode != Mode.CHARGING ? "empty" : charge == CAPACITY ? "accumulator_full" : isActive() ? "accumulator_" + mode.name().toLowerCase(Locale.ROOT) : "accumulator_idle";
        ChatFormatting color = !isActive() ? ChatFormatting.DARK_GRAY : mode == Mode.CHARGING ? ChatFormatting.GREEN : ChatFormatting.GOLD;
        GoggleText.line(tooltip, state, color);
        if (flow != 0) {
            int ticks = flow > 0 ? (CAPACITY - charge) / flow : charge / -flow;
            GoggleText.line(tooltip, flow > 0 ? "full_in" : "empty_in", ChatFormatting.GRAY, Component.literal(StringUtil.formatTickDuration(ticks, 20)).withStyle(ChatFormatting.AQUA));
        }
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }
}
