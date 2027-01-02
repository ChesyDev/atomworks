package com.chesy.atomworks.content.electric;

import com.chesy.atomworks.content.gas.CryogenicTankBlockEntity;
import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * All cables that touch each other. Energy goes straight from the source to everything that wants some, nothing is stored on the way.
 * Networks are found again after every change and are never saved. The weakest cable sets the limit.
 */
public final class CableNetwork {
    private static final int MAX_CABLES = 4096;
    private static final int LIFETIME = 200;
    private static final int COOLING_INTERVAL = 20;
    /** Cables that lose 1 mB of liquid nitrogen per second. Liquid helium lasts twice as long. */
    private static final int CABLES_PER_UNIT = 60;

    private static final Map<Level, Map<BlockPos, CableNetwork>> NETWORKS = new WeakHashMap<>();

    /** The side of a cable with a machine next to it. */
    private record End(BlockPos machine, Direction side) {
    }

    private record Demand(EnergyPort port, int amount) {
    }

    private final Level level;
    private final long born;
    private final Set<BlockPos> cables = new HashSet<>();
    private final List<End> ends = new ArrayList<>();
    private final List<BlockPos> superconductors = new ArrayList<>();
    private final List<BlockPos> tanks = new ArrayList<>();
    private int warmLimit = Integer.MAX_VALUE;
    private int coldLimit = Integer.MAX_VALUE;
    private boolean cold;
    private boolean busy;
    private long time;
    private int moved;
    private float flow;

    private CableNetwork(Level level) {
        this.level = level;
        born = level.getGameTime();
    }

    static void init() {
        CommonEvents.SERVER_STOPPED.add(server -> NETWORKS.clear());
        CommonEvents.SERVER_TICK.add(server -> {
            if (server.getTickCount() % COOLING_INTERVAL == 0) {
                for (Map<BlockPos, CableNetwork> networks : List.copyOf(NETWORKS.values())) {
                    new HashSet<>(networks.values()).forEach(CableNetwork::chill);
                }
            }
        });
    }

    static CableNetwork of(Level level, BlockPos pos) {
        Map<BlockPos, CableNetwork> networks = NETWORKS.computeIfAbsent(level, key -> new HashMap<>());
        CableNetwork network = networks.get(pos);
        if (network != null && level.getGameTime() - network.born < LIFETIME) {
            return network;
        }
        CableNetwork next = new CableNetwork(level);
        next.find(pos.immutable());
        if (network != null) {
            network.cables.forEach(networks::remove);
            next.flow = network.flow;
            next.time = network.time;
            next.moved = network.moved;
        }
        next.cables.forEach(cable -> networks.put(cable, next));
        return next;
    }

    /** Call it when a cable or something next to it changed. */
    static void forget(Level level, BlockPos pos) {
        Map<BlockPos, CableNetwork> networks = NETWORKS.get(level);
        if (networks == null || networks.isEmpty()) {
            return;
        }
        drop(networks, pos);
        for (Direction side : Direction.values()) {
            drop(networks, pos.relative(side));
        }
    }

    private static void drop(Map<BlockPos, CableNetwork> networks, BlockPos pos) {
        CableNetwork network = networks.get(pos);
        if (network != null) {
            network.cables.forEach(networks::remove);
        }
    }

    private void find(BlockPos start) {
        List<BlockPos> open = new ArrayList<>(List.of(start));
        cables.add(start);
        for (int i = 0; i < open.size(); i++) {
            BlockPos pos = open.get(i);
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof CableBlock cable)) {
                continue;
            }
            warmLimit = Math.min(warmLimit, cable.limit(false));
            coldLimit = Math.min(coldLimit, cable.limit(true));
            if (cable.isSuperconducting()) {
                superconductors.add(pos);
                cold |= state.getValue(CableBlock.COLD);
            }
            for (Direction side : Direction.values()) {
                BlockPos next = pos.relative(side);
                if (!level.isLoaded(next)) {
                    continue;
                }
                if (level.getBlockState(next).getBlock() instanceof CableBlock) {
                    if (cables.size() < MAX_CABLES && cables.add(next)) {
                        open.add(next);
                    }
                } else if (level.getBlockEntity(next) != null) {
                    if (cable.isSuperconducting() && coldTank(level, next) != null) {
                        tanks.add(next);
                    } else {
                        ends.add(new End(next, side.getOpposite()));
                    }
                }
            }
        }
    }

    @Nullable
    static CryogenicTankBlockEntity coldTank(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CryogenicTankBlockEntity tank ? tank : null;
    }

    /** Liquid helium or nitrogen keeps the superconductors cold, a long line needs more of it. */
    private void chill() {
        if (superconductors.isEmpty() || !(level instanceof ServerLevel) || NETWORKS.getOrDefault(level, Map.of()).get(superconductors.get(0)) != this) {
            return;
        }
        boolean works = false;
        for (BlockPos pos : tanks) {
            CryogenicTankBlockEntity tank = level.isLoaded(pos) ? coldTank(level, pos) : null;
            if (tank == null) {
                continue;
            }
            Fluid fluid = tank.tank().fluid();
            boolean helium = fluid == ModFluids.get("liquid_helium");
            if (tank.tank().isEmpty() || !helium && fluid != ModFluids.get("liquid_nitrogen")) {
                continue;
            }
            float need = superconductors.size() / (float) CABLES_PER_UNIT * (helium ? 0.5f : 1);
            int amount = Mth.floor(need) + (level.random.nextFloat() < Mth.frac(need) ? 1 : 0);
            if (tank.tank().amount() >= amount) {
                tank.tank().remove(amount, false);
                works = true;
                break;
            }
        }
        cold = works;
        for (BlockPos pos : superconductors) {
            if (level.isLoaded(pos)) {
                BlockState state = level.getBlockState(pos);
                if (state.hasProperty(CableBlock.COLD) && state.getValue(CableBlock.COLD) != works) {
                    level.setBlock(pos, state.setValue(CableBlock.COLD, works), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
    }

    /** FE per tick. */
    public int limit() {
        return cold ? coldLimit : warmLimit;
    }

    /** True if superconductors are part of it and nothing cools them. */
    public boolean isWarm() {
        return !superconductors.isEmpty() && !cold;
    }

    /** Average FE per tick. */
    public float flow() {
        return level.getGameTime() - time > COOLING_INTERVAL ? 0 : flow;
    }

    private void newTick() {
        long now = level.getGameTime();
        if (now != time) {
            flow = now - time > COOLING_INTERVAL ? moved : Mth.lerp(0.1f, flow, moved / (float) Math.max(1, now - time));
            time = now;
            moved = 0;
        }
    }

    /** Gives energy to all machines except the one it came from. Everyone gets the same share, what one does not need goes to the others. */
    private int send(@Nullable BlockPos from, int amount, boolean simulate) {
        newTick();
        int left = Math.min(amount, limit() - moved);
        if (busy || left <= 0) {
            return 0;
        }
        busy = true;
        try {
            List<Demand> demands = new ArrayList<>();
            for (End end : ends) {
                if (end.machine.equals(from) || !level.isLoaded(end.machine)) {
                    continue;
                }
                EnergyPort port = Services.STORAGE.energy(level, end.machine, end.side);
                int wanted = port == null || !port.canInsert() ? 0 : port.insert(left, true);
                if (wanted > 0) {
                    demands.add(new Demand(port, wanted));
                }
            }
            demands.sort(Comparator.comparingInt(Demand::amount));
            int sent = 0;
            for (int i = 0; i < demands.size() && left > 0; i++) {
                int count = demands.size() - i;
                int share = Math.min(demands.get(i).amount, (left + count - 1) / count);
                int taken = simulate ? share : demands.get(i).port.insert(share, false);
                sent += taken;
                left -= taken;
            }
            if (!simulate) {
                moved += sent;
            }
            return sent;
        } finally {
            busy = false;
        }
    }

    /** What a machine next to the cable sees. */
    public static EnergyPort port(Level level, BlockPos pos, @Nullable Direction side) {
        return new Inlet(level, pos, side == null ? null : pos.relative(side));
    }

    private record Inlet(Level level, BlockPos pos, @Nullable BlockPos from) implements EnergyPort {
        @Override
        public int insert(int amount, boolean simulate) {
            return level.isClientSide || amount <= 0 ? 0 : of(level, pos).send(from, amount, simulate);
        }

        @Override
        public int extract(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int stored() {
            return 0;
        }

        @Override
        public int capacity() {
            return level.isClientSide ? 0 : of(level, pos).limit();
        }

        @Override
        public boolean canInsert() {
            return true;
        }

        @Override
        public boolean canExtract() {
            return false;
        }
    }
}
