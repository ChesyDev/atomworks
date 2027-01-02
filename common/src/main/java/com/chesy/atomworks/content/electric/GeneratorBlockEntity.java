package com.chesy.atomworks.content.electric;

import com.chesy.atomworks.content.control.Monitored;
import com.chesy.atomworks.machine.GoggleText;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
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

/** Turns rotation into electricity. It lets go of the shaft while nobody needs the energy. */
public class GeneratorBlockEntity extends KineticBlockEntity implements EnergyHolder, ElectricBlock.Switchable, Monitored {
    private static final int CAPACITY = 20000;
    private static final int SWITCH_DELAY = 20;
    private static final int SYNC_INTERVAL = 10;

    private final EnergyBuffer buffer = new EnergyBuffer(CAPACITY, this::setChanged);
    private final EnergyPort port = buffer.port(0, CAPACITY);
    private float rest;
    private float output;
    private float shownOutput;
    private boolean powered;
    private boolean resting;
    private int switchDelay;
    private long stopUntil;

    public GeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void initialize() {
        super.initialize();
        if (!level.isClientSide) {
            updateSignal();
        }
    }

    @Override
    public void updateSignal() {
        powered = level.hasNeighborSignal(worldPosition);
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide) {
            ElectricEffects.tick(this);
            return;
        }
        boolean wanted = powered || level.getGameTime() < stopUntil || (resting ? buffer.fill() > 0.5f : buffer.space() == 0);
        if (switchDelay > 0) {
            switchDelay--;
        } else if (wanted != resting) {
            resting = wanted;
            switchDelay = SWITCH_DELAY;
            if (hasNetwork()) {
                getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
            }
            notifyUpdate();
        }
        output = resting ? 0 : Electricity.fromUnits(Math.abs(getSpeed()) * Electricity.LOAD);
        rest += output;
        int made = (int) rest;
        rest -= made;
        buffer.add(made, false);
        for (Direction side : Direction.values()) {
            if (side != shaft()) {
                Electricity.push(level, worldPosition, side, buffer, buffer.stored());
            }
        }
        if (output != shownOutput && level.getGameTime() % SYNC_INTERVAL == 0) {
            shownOutput = output;
            sendData();
        }
    }

    private Direction shaft() {
        return getBlockState().getValue(ElectricBlock.FACING);
    }

    /** FE per tick. */
    public float output() {
        return output;
    }

    @Override
    public List<Reading> readings() {
        return List.of(new Reading("output", output / Electricity.fromUnits(256 * Electricity.LOAD), Electricity.rate(output)));
    }

    @Override
    public boolean canStop() {
        return true;
    }

    @Override
    public void holdStop() {
        stopUntil = level.getGameTime() + STOP_TICKS;
    }

    EnergyBuffer buffer() {
        return buffer;
    }

    @Override
    public @Nullable EnergyPort energy(@Nullable Direction side) {
        return side == shaft() ? null : port;
    }

    @Override
    public float calculateStressApplied() {
        lastStressApplied = resting ? 0 : Electricity.LOAD;
        return lastStressApplied;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.putInt("Energy", buffer.stored());
        tag.putFloat("Output", output);
        tag.putBoolean("Resting", resting);
        tag.putBoolean("Powered", powered);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        buffer.load(tag.getInt("Energy"));
        output = tag.getFloat("Output");
        resting = tag.getBoolean("Resting");
        powered = tag.getBoolean("Powered");
        super.read(tag, registries, clientPacket);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        if (powered) {
            GoggleText.line(tooltip, "stopped_by_redstone", ChatFormatting.RED);
        } else if (resting) {
            GoggleText.line(tooltip, "generator_resting", ChatFormatting.GREEN);
        } else {
            GoggleText.line(tooltip, "generator_output", ChatFormatting.GRAY, Component.literal(Electricity.rate(output)).withStyle(ChatFormatting.AQUA));
        }
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }
}
