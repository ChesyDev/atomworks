package com.chesy.atomworks.content.power;

import com.chesy.atomworks.content.control.Monitored;
import com.chesy.atomworks.content.equipment.FluidRelease;
import com.chesy.atomworks.machine.GoggleText;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.storage.MachineStorage;
import com.chesy.atomworks.storage.MachineTank;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The first stage of a row does the work for all of them. Every stage takes some more energy out of the same steam, so a long turbine
 * gives much more rotation. The used steam leaves it with almost no pressure and wants to be turned into water again.
 */
public class SteamTurbineBlockEntity extends GeneratingKineticBlockEntity implements MachineStorage, Monitored {
    public static final int MAX_STAGES = 7;
    public static final int MAX_FLOW = 2400;
    public static final int RPM = 256;
    /** Stress units for 1 mB of steam per second when nothing is wasted. */
    public static final int UNITS_PER_FLOW = 280;
    private static final float[] EFFICIENCY = {0.4f, 0.58f, 0.72f, 0.83f, 0.91f, 0.96f, 1};
    private static final int MIN_FLOW = 40;
    private static final int OUTPUT_STEP = 1024;
    private static final int STEP = 20;

    private final MachineTank steam = new MachineTank(8000, true, false, this::contentsChanged).filter(fluid -> fluid == live());
    private final MachineTank exhaust = new MachineTank(8000, false, true, this::contentsChanged);
    private final List<MachineTank> tanks = List.of(steam, exhaust);
    private final ShaftTakeover takeover = new ShaftTakeover();
    private int index;
    private int stages = 1;
    private float flow;
    private float output;
    private float direction = 1;
    private boolean stopped;
    private boolean venting;
    private boolean changed;
    private long stopUntil;

    public SteamTurbineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static Fluid live() {
        return ModFluids.get("steam");
    }

    public static Fluid used() {
        return ModFluids.get("exhaust_steam");
    }

    public static float efficiency(int stages) {
        return EFFICIENCY[Mth.clamp(stages, 1, MAX_STAGES) - 1];
    }

    private void contentsChanged() {
        changed = true;
        if (level != null && !level.isClientSide) {
            setChanged();
        }
    }

    private Direction.Axis axis() {
        return getBlockState().getValue(SteamTurbineBlock.HORIZONTAL_AXIS);
    }

    @Nullable
    private SteamTurbineBlockEntity stage(int offset) {
        return level.getBlockEntity(worldPosition.relative(axis(), offset)) instanceof SteamTurbineBlockEntity other && !other.isRemoved() && other.axis() == axis() ? other : null;
    }

    /** Counts the stages before and after this one. A row that is too long is cut into several turbines. */
    private void findRow() {
        int before = 0;
        while (before < 64 && stage(-before - 1) != null) {
            before++;
        }
        int newIndex = before % MAX_STAGES;
        int count = newIndex + 1;
        while (count < MAX_STAGES && stage(count - newIndex) != null) {
            count++;
        }
        if (newIndex != index || count != stages) {
            boolean moved = newIndex != index;
            index = newIndex;
            stages = count;
            if (moved) {
                Services.STORAGE.sidesChanged(this);
            }
            changed = true;
        }
    }

    /** The stage that owns the steam of the whole turbine. */
    public SteamTurbineBlockEntity first() {
        SteamTurbineBlockEntity first = index == 0 || level == null ? this : stage(-index);
        return first == null ? this : first;
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide) {
            PowerEffects.tick(this);
            return;
        }
        if ((level.getGameTime() + worldPosition.hashCode()) % STEP == 0) {
            findRow();
            work((ServerLevel) level);
            if (changed) {
                changed = false;
                sendData();
            }
        } else if (output > 0 && takeover.isDue(this)) {
            updateGeneratedRotation();
        }
    }

    private boolean isPowered() {
        for (int i = 0; i < stages; i++) {
            if (level.hasNeighborSignal(worldPosition.relative(axis(), i))) {
                return true;
            }
        }
        return false;
    }

    /** One step of a second. */
    private void work(ServerLevel server) {
        if (index > 0) {
            steam.remove(first().steam.add(steam.fluid(), steam.amount(), false), false);
            exhaust.remove(first().exhaust.add(exhaust.fluid(), exhaust.amount(), false), false);
            stopped = false;
            flow = 0;
            setOutput(0);
            return;
        }
        stopped = isPowered() || level.getGameTime() < stopUntil;
        float wanted = stopped ? 0 : Math.min(MAX_FLOW, steam.amount());
        float next = wanted < flow ? Math.max(wanted, flow * 0.6f) : Mth.lerp(0.25f, flow, wanted);
        next = Math.min(next, steam.amount());
        flow = next < MIN_FLOW ? steam.amount() >= MIN_FLOW * 2 && !stopped ? MIN_FLOW : 0 : next;
        int used = steam.remove(Math.round(flow), false);
        int left = used - exhaust.add(used(), used, false);
        if (left > 0 != venting) {
            venting = left > 0;
            changed = true;
        }
        if (left > 0) {
            FluidRelease.hiss(server, Vec3.atCenterOf(worldPosition).add(0, 0.6, 0), 0.3f);
        }
        setOutput(Math.round(used * UNITS_PER_FLOW * efficiency(stages) / OUTPUT_STEP) * OUTPUT_STEP);
    }

    private void setOutput(float units) {
        if (units != output) {
            output = units;
            changed = true;
            updateGeneratedRotation();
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

    @Override
    public float getGeneratedSpeed() {
        return output > 0 ? RPM * direction : 0;
    }

    @Override
    public float calculateAddedStressCapacity() {
        lastCapacityProvided = output / RPM;
        return lastCapacityProvided;
    }

    @Override
    public Monitored source() {
        return first();
    }

    @Override
    public List<Reading> readings() {
        float best = Math.max(1, MAX_FLOW * UNITS_PER_FLOW * efficiency(stages));
        return List.of(
            new Reading("output", output / best, String.format("%,d su", Math.round(output))),
            new Reading("flow", flow / MAX_FLOW, Math.round(flow) + " mB/s"),
            new Reading("exhaust", exhaust.fill(), Math.round(exhaust.fill() * 100) + "%", venting));
    }

    @Override
    public boolean isAlarm() {
        return venting;
    }

    @Override
    public boolean canStop() {
        return true;
    }

    @Override
    public void holdStop() {
        stopUntil = level.getGameTime() + STOP_TICKS;
    }

    public int stages() {
        return stages;
    }

    public boolean isVenting() {
        return venting;
    }

    public float output() {
        return output;
    }

    /** Steam used per second in mB. */
    public float flow() {
        return flow;
    }

    public MachineTank steam() {
        return steam;
    }

    public MachineTank exhaust() {
        return exhaust;
    }

    /** Pipes fit everywhere except at the ends with the shaft. */
    @Override
    public List<MachineTank> getTanks(@Nullable Direction side) {
        return side != null && side.getAxis() == axis() ? List.of() : first().tanks;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.put("Steam", steam.save());
        tag.put("Exhaust", exhaust.save());
        tag.putInt("Index", index);
        tag.putInt("Stages", stages);
        tag.putFloat("Flow", flow);
        tag.putFloat("Output", output);
        tag.putFloat("Direction", direction);
        tag.putBoolean("Stopped", stopped);
        tag.putBoolean("Venting", venting);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        steam.load(tag.getCompound("Steam"));
        exhaust.load(tag.getCompound("Exhaust"));
        index = tag.getInt("Index");
        stages = Math.max(1, tag.getInt("Stages"));
        flow = tag.getFloat("Flow");
        output = tag.getFloat("Output");
        direction = tag.getFloat("Direction") < 0 ? -1 : 1;
        stopped = tag.getBoolean("Stopped");
        venting = tag.getBoolean("Venting");
        super.read(tag, registries, clientPacket);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        SteamTurbineBlockEntity turbine = first();
        if (turbine != this) {
            return turbine.addToGoggleTooltip(tooltip, isPlayerSneaking);
        }
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        GoggleText.line(tooltip, "turbine_stages", ChatFormatting.GRAY, Component.literal(stages + " / " + MAX_STAGES).withStyle(ChatFormatting.AQUA),
            Component.literal(Math.round(efficiency(stages) * 100) + "%").withStyle(ChatFormatting.AQUA));
        GoggleText.line(tooltip, "turbine_flow", ChatFormatting.GRAY, Component.literal(Math.round(flow) + " mB/s").withStyle(ChatFormatting.AQUA));
        if (output > 0) {
            GoggleText.line(tooltip, "turbine_output", ChatFormatting.GRAY, Component.literal(String.format("%,d", Math.round(output))).withStyle(ChatFormatting.AQUA));
        }
        if (stopped) {
            GoggleText.line(tooltip, "stopped_by_redstone", ChatFormatting.RED);
        } else if (flow == 0) {
            GoggleText.line(tooltip, "turbine_no_steam", ChatFormatting.GOLD);
        }
        if (venting) {
            GoggleText.line(tooltip, "turbine_venting", ChatFormatting.GOLD);
        }
        for (MachineTank tank : tanks) {
            if (!tank.isEmpty()) {
                GoggleText.tank(tooltip, tank);
            }
        }
        return true;
    }
}
