package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.content.control.Monitored;
import com.chesy.atomworks.machine.GoggleText;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.storage.MachineTank;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Checks the vessel once per second, turns the heat of all cores into steam and works as one big control rod. */
public class ReactorControllerBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation, Monitored {
    static final int MAX_INSIDE = 5;
    public static final int WATER = 32000;
    static final int STEAM = 64000;
    private static final int STEP = 20;
    private static final float SCRAM_AT = 1000;
    private static final float SCRAM_UNTIL = 800;

    /** What is wrong with the vessel, the names are lang keys. */
    enum Status {
        UNCHECKED, BLOCKED, TOO_BIG, WALL_MISSING, SECOND_CONTROLLER, NO_CORES, COMPLETE
    }

    private final MachineTank water = new MachineTank(WATER, true, false, this::contentsChanged).filter(fluid -> fluid == Fluids.WATER);
    private final MachineTank steam = new MachineTank(STEAM, false, true, this::contentsChanged);
    private final List<MachineTank> tanks = List.of(water, steam);
    private final List<FissionCoreBlockEntity> cores = new ArrayList<>();
    private Status status = Status.UNCHECKED;
    @Nullable
    private BlockPos problem;
    private BlockPos min = BlockPos.ZERO;
    private BlockPos max = BlockPos.ZERO;
    private int coreCount;
    private int signal;
    private boolean scram;
    private float hottest = ReactorRules.AMBIENT;
    private float boiled;
    private float steamRate;
    private float rate;
    private int synced;
    private boolean changed;
    private long stopUntil;

    public ReactorControllerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    private void contentsChanged() {
        changed = true;
        if (level != null && !level.isClientSide) {
            setChanged();
        }
    }

    @Override
    public void initialize() {
        super.initialize();
        updateSignal();
    }

    void updateSignal() {
        if (level != null && !level.isClientSide) {
            int now = level.getBestNeighborSignal(worldPosition);
            if (now != signal) {
                signal = now;
                notifyUpdate();
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide) {
            VesselEffects.tick(this);
        } else if ((level.getGameTime() + worldPosition.hashCode()) % STEP == 0) {
            scan();
            update();
        }
    }

    /** One step of a second after the cores had their turn. */
    private void update() {
        rate = Mth.lerp(0.3f, rate, steamRate);
        steamRate = 0;
        hottest = ReactorRules.AMBIENT;
        for (FissionCoreBlockEntity core : cores) {
            hottest = Math.max(hottest, core.temperature());
        }
        boolean stop = isFormed() && hottest >= (scram ? SCRAM_UNTIL : SCRAM_AT);
        if (stop != scram) {
            scram = stop;
            changed = true;
            level.playSound(null, worldPosition, stop ? SoundEvents.IRON_TRAPDOOR_CLOSE : SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 1, 0.5f);
        }
        int state = Objects.hash(Math.round(hottest), Math.round(rate), coreCount);
        if (changed || state != synced) {
            changed = false;
            synced = state;
            sendData();
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    // structure

    void scan() {
        Status before = status;
        BlockPos oldProblem = problem;
        cores.clear();
        problem = null;
        status = check();
        coreCount = cores.size();
        if (status != before || !Objects.equals(problem, oldProblem)) {
            changed = true;
            if (isFormed() != getBlockState().getValue(ReactorControllerBlock.FORMED)) {
                level.setBlockAndUpdate(worldPosition, getBlockState().setValue(ReactorControllerBlock.FORMED, isFormed()));
                level.playSound(null, worldPosition, isFormed() ? SoundEvents.NETHERITE_BLOCK_PLACE : SoundEvents.NETHERITE_BLOCK_BREAK, SoundSource.BLOCKS, 1, 0.6f);
            }
        }
        if (isFormed()) {
            cores.forEach(core -> core.enclose(this));
        }
    }

    private Status check() {
        BlockPos inside = worldPosition.relative(getBlockState().getValue(ReactorControllerBlock.FACING).getOpposite());
        if (isWall(inside)) {
            problem = inside;
            return Status.BLOCKED;
        }
        BlockPos.MutableBlockPos low = inside.mutable();
        BlockPos.MutableBlockPos high = inside.mutable();
        for (Direction direction : Direction.values()) {
            int steps = 1;
            while (!isWall(inside.relative(direction, steps))) {
                if (++steps > MAX_INSIDE) {
                    return Status.TOO_BIG;
                }
            }
            (direction.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? low : high).move(direction, steps);
        }
        if (high.getX() - low.getX() > MAX_INSIDE + 1 || high.getY() - low.getY() > MAX_INSIDE + 1 || high.getZ() - low.getZ() > MAX_INSIDE + 1) {
            return Status.TOO_BIG;
        }
        min = low.immutable();
        max = high.immutable();
        List<ReactorPortBlockEntity> ports = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            boolean shell = pos.getX() == min.getX() || pos.getX() == max.getX() || pos.getY() == min.getY() || pos.getY() == max.getY() || pos.getZ() == min.getZ() || pos.getZ() == max.getZ();
            if (!shell) {
                if (level.getBlockEntity(pos) instanceof FissionCoreBlockEntity core) {
                    cores.add(core);
                }
            } else if (!isWall(pos)) {
                problem = pos.immutable();
                return Status.WALL_MISSING;
            } else if (level.getBlockEntity(pos) instanceof ReactorControllerBlockEntity other && other != this) {
                problem = pos.immutable();
                return Status.SECOND_CONTROLLER;
            } else if (level.getBlockEntity(pos) instanceof ReactorPortBlockEntity port) {
                ports.add(port);
            }
        }
        ports.forEach(port -> port.attach(this));
        return cores.isEmpty() ? Status.NO_CORES : Status.COMPLETE;
    }

    private boolean isWall(BlockPos pos) {
        return level.getBlockState(pos).is(NuclearContent.VESSEL_WALLS);
    }

    public boolean isFormed() {
        return status == Status.COMPLETE || status == Status.NO_CORES;
    }

    Status status() {
        return status;
    }

    @Nullable
    BlockPos problem() {
        return problem;
    }

    BlockPos min() {
        return min;
    }

    BlockPos max() {
        return max;
    }

    List<FissionCoreBlockEntity> cores() {
        return cores;
    }

    // reactor

    /** How far all cores are stopped, from 0 to 1. */
    float rods() {
        return scram || isStopped() ? 1 : signal / 15f;
    }

    private boolean isStopped() {
        return level != null && level.getGameTime() < stopUntil;
    }

    @Override
    public List<Reading> readings() {
        return List.of(
            new Reading("temperature", (hottest - ReactorRules.AMBIENT) / (ReactorRules.MELTING - ReactorRules.AMBIENT), Math.round(hottest) + " °C", hottest >= ReactorRules.HOT),
            new Reading("steam", rate / (STEAM / 8f), Math.round(rate) + " mB/s"),
            new Reading("water", water.fill(), Math.round(water.fill() * 100) + "%", water.fill() < 0.1f),
            new Reading("rods", rods(), Math.round(rods() * 100) + "%"));
    }

    @Override
    public boolean isAlarm() {
        return isFormed() && (scram || hottest >= ReactorRules.ALARM || water.isEmpty() && hottest >= ReactorRules.HOT);
    }

    @Override
    public boolean canStop() {
        return true;
    }

    @Override
    public void holdStop() {
        if (!isStopped()) {
            changed = true;
        }
        stopUntil = level.getGameTime() + STOP_TICKS;
    }

    /** Boils water for one core and returns the heat this took away. */
    float cool(float temperature, int freeSides) {
        float wanted = ReactorRules.vesselLoss(temperature, freeSides);
        float possible = Math.min(water.amount(), steam.space() / ReactorRules.STEAM_PER_WATER) / (float) ReactorRules.WATER_PER_HEAT;
        float loss = Math.min(wanted, possible);
        boiled += loss * ReactorRules.WATER_PER_HEAT;
        int amount = (int) boiled;
        if (amount > 0) {
            boiled -= amount;
            amount = water.remove(amount, false);
            steam.add(ModFluids.get("steam"), amount * ReactorRules.STEAM_PER_WATER, false);
            steamRate += amount * ReactorRules.STEAM_PER_WATER;
        }
        return loss;
    }

    List<MachineTank> tanks() {
        return tanks;
    }

    public MachineTank water() {
        return water;
    }

    public MachineTank steam() {
        return steam;
    }

    public float hottest() {
        return hottest;
    }

    public int coreCount() {
        return coreCount;
    }

    /** Steam in mB per second. */
    public float steamRate() {
        return rate;
    }

    public boolean isScrammed() {
        return scram;
    }

    int comparator() {
        return Mth.clamp((int) (15 * (hottest - ReactorRules.AMBIENT) / (ReactorRules.MELTING - ReactorRules.AMBIENT)), 0, 15);
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return isFormed() ? AABB.encapsulatingFullBlocks(min, max) : new AABB(worldPosition);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("Water", water.save());
        tag.put("Steam", steam.save());
        tag.putInt("Signal", signal);
        tag.putBoolean("Scram", scram);
        tag.putFloat("Hottest", hottest);
        if (clientPacket) {
            tag.putInt("Status", status.ordinal());
            tag.putInt("Cores", coreCount);
            tag.putFloat("Rate", rate);
            tag.put("Min", NbtUtils.writeBlockPos(min));
            tag.put("Max", NbtUtils.writeBlockPos(max));
            if (problem != null) {
                tag.put("Problem", NbtUtils.writeBlockPos(problem));
            }
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        water.load(tag.getCompound("Water"));
        steam.load(tag.getCompound("Steam"));
        signal = tag.getInt("Signal");
        scram = tag.getBoolean("Scram");
        hottest = Math.max(ReactorRules.AMBIENT, tag.getFloat("Hottest"));
        if (clientPacket) {
            status = Status.values()[tag.getInt("Status")];
            coreCount = tag.getInt("Cores");
            rate = tag.getFloat("Rate");
            min = NbtUtils.readBlockPos(tag, "Min").orElse(worldPosition);
            max = NbtUtils.readBlockPos(tag, "Max").orElse(worldPosition);
            problem = NbtUtils.readBlockPos(tag, "Problem").orElse(null);
            invalidateRenderBoundingBox();
        }
    }

    Component message() {
        return Component.translatable("message.atomworks.vessel_" + status.name().toLowerCase(java.util.Locale.ROOT), MAX_INSIDE + 2);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        if (!isFormed()) {
            GoggleText.line(tooltip, message().copy().withStyle(ChatFormatting.RED));
            return true;
        }
        GoggleText.line(tooltip, "vessel_cores", ChatFormatting.GRAY, Component.literal(String.valueOf(coreCount)).withStyle(ChatFormatting.AQUA));
        GoggleText.line(tooltip, "vessel_hottest", ChatFormatting.GRAY,
            Component.literal(Math.round(hottest) + " °C").withStyle(hottest >= ReactorRules.ALARM ? ChatFormatting.RED : hottest >= ReactorRules.HOT ? ChatFormatting.GOLD : ChatFormatting.GREEN));
        GoggleText.line(tooltip, "vessel_rods", ChatFormatting.GRAY, Component.literal(Math.round(rods() * 100) + "%").withStyle(ChatFormatting.AQUA));
        GoggleText.line(tooltip, "vessel_steam_rate", ChatFormatting.GRAY, Component.literal(Math.round(rate) + " mB/s").withStyle(ChatFormatting.AQUA));
        if (scram) {
            GoggleText.line(tooltip, "vessel_scram", ChatFormatting.RED);
        }
        if (water.isEmpty()) {
            GoggleText.line(tooltip, "vessel_no_water", ChatFormatting.RED);
        } else {
            GoggleText.tank(tooltip, water);
        }
        if (!steam.isEmpty()) {
            GoggleText.tank(tooltip, steam);
        }
        return true;
    }
}
