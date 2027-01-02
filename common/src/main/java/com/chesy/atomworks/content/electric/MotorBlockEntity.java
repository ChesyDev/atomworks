package com.chesy.atomworks.content.electric;

import com.chesy.atomworks.content.control.Monitored;
import com.chesy.atomworks.content.power.ShaftTakeover;
import com.chesy.atomworks.machine.GoggleText;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.KineticScrollValueBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Turns electricity into rotation at a speed the player picks. Only the stress that is really used costs energy, plus a little to keep turning. */
public class MotorBlockEntity extends GeneratingKineticBlockEntity implements EnergyHolder, ElectricBlock.Switchable, Monitored {
    public static final int MAX_SPEED = 256;
    private static final int DEFAULT_SPEED = 64;
    private static final int CAPACITY = 20000;
    private static final float IDLE = 0.05f;
    private static final int SWITCH_DELAY = 20;
    private static final int SYNC_INTERVAL = 10;
    /** Energy for this many ticks of full work has to be there before the motor starts. */
    private static final int START_TICKS = 10;

    private final EnergyBuffer buffer = new EnergyBuffer(CAPACITY, this::setChanged);
    private final EnergyPort port = buffer.port(CAPACITY, 0);
    private final ShaftTakeover takeover = new ShaftTakeover();
    private ScrollValueBehaviour speed;
    private float rest;
    private float use;
    private float shownUse;
    private boolean powered;
    private long stopUntil;
    private boolean running;
    private int switchDelay;

    public MotorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        speed = new KineticScrollValueBehaviour(Component.translatable("create.kinetics.creative_motor.rotation_speed"), this, new SpeedBox());
        speed.between(-MAX_SPEED, MAX_SPEED);
        speed.value = DEFAULT_SPEED;
        speed.withCallback(value -> updateGeneratedRotation());
        behaviours.add(speed);
    }

    @Override
    public void initialize() {
        super.initialize();
        if (!level.isClientSide) {
            updateSignal();
        }
        if (!hasSource() || getGeneratedSpeed() > getTheoreticalSpeed()) {
            updateGeneratedRotation();
        }
    }

    @Override
    public void updateSignal() {
        powered = level.hasNeighborSignal(worldPosition);
    }

    @Override
    public void removeSource() {
        super.removeSource();
        reActivateSource = false;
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
        int full = Mth.ceil(Electricity.forUnits(Math.abs(speed.getValue()) * Electricity.LOAD));
        boolean wanted = !powered && level.getGameTime() >= stopUntil && speed.getValue() != 0 && (running ? buffer.stored() > 0 : buffer.stored() >= Math.min(CAPACITY, full * START_TICKS));
        if (switchDelay > 0) {
            switchDelay--;
        }
        if (wanted != running && (switchDelay == 0 || !wanted)) {
            running = wanted;
            switchDelay = SWITCH_DELAY;
            updateGeneratedRotation();
            notifyUpdate();
        }
        float share = capacity > 0 ? Mth.clamp(stress / capacity, 0, 1) : 0;
        use = running ? full * Math.max(IDLE, isOverStressed() ? 0 : share) : 0;
        rest += use;
        int used = (int) rest;
        rest -= used;
        buffer.remove(used, false);
        if (use != shownUse && level.getGameTime() % SYNC_INTERVAL == 0) {
            shownUse = use;
            sendData();
        }
    }

    /** FE per tick. */
    @Override
    public List<Reading> readings() {
        return List.of(
            new Reading("use", use() / Electricity.fromUnits(256 * Electricity.LOAD), Electricity.rate(use())),
            new Reading("speed", Math.abs(getSpeed()) / 256, Math.round(Math.abs(getSpeed())) + " RPM"));
    }

    @Override
    public boolean canStop() {
        return true;
    }

    @Override
    public void holdStop() {
        stopUntil = level.getGameTime() + STOP_TICKS;
    }

    public float use() {
        return use;
    }

    public boolean isRunning() {
        return running;
    }

    EnergyBuffer buffer() {
        return buffer;
    }

    void setTargetSpeed(int rpm) {
        speed.setValue(rpm);
    }

    @Override
    public @Nullable EnergyPort energy(@Nullable Direction side) {
        return side == getBlockState().getValue(ElectricBlock.FACING) ? null : port;
    }

    @Override
    public float getGeneratedSpeed() {
        return running ? convertToDirection(speed.getValue(), getBlockState().getValue(ElectricBlock.FACING)) : 0;
    }

    @Override
    public float calculateAddedStressCapacity() {
        lastCapacityProvided = running ? Electricity.LOAD : 0;
        return lastCapacityProvided;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.putInt("Energy", buffer.stored());
        tag.putFloat("Use", use);
        tag.putBoolean("Running", running);
        tag.putBoolean("Powered", powered);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        buffer.load(tag.getInt("Energy"));
        use = tag.getFloat("Use");
        running = tag.getBoolean("Running");
        powered = tag.getBoolean("Powered");
        super.read(tag, registries, clientPacket);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        if (powered) {
            GoggleText.line(tooltip, "stopped_by_redstone", ChatFormatting.RED);
        } else if (!running) {
            GoggleText.line(tooltip, "motor_no_energy", ChatFormatting.GOLD);
        } else {
            GoggleText.line(tooltip, "motor_use", ChatFormatting.GRAY, Component.literal(Electricity.rate(use)).withStyle(ChatFormatting.AQUA));
        }
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }

    /** The field for the speed sits on the sides of the motor. */
    private static class SpeedBox extends ValueBoxTransform.Sided {
        @Override
        protected Vec3 getSouthLocation() {
            return VecHelper.voxelSpace(8, 8, 15.5);
        }

        @Override
        protected boolean isSideActive(BlockState state, Direction direction) {
            return direction.getAxis() != state.getValue(ElectricBlock.FACING).getAxis();
        }
    }
}
