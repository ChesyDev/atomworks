package com.chesy.atomworks.compat.sable;

import com.chesy.atomworks.machine.GoggleText;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.storage.MachineStorage;
import com.chesy.atomworks.storage.MachineTank;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.eriksonn.aeronautics.content.blocks.hot_air.BlockEntityLiftingGasProvider;
import dev.eriksonn.aeronautics.content.blocks.hot_air.balloon.Balloon;
import dev.eriksonn.aeronautics.content.blocks.hot_air.balloon.ServerBalloon;
import dev.eriksonn.aeronautics.content.blocks.hot_air.lifting_gas.LiftingGasType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** The redstone signal sets how much of the balloon is filled. Balloons are never quite tight, so the gas has to be topped up slowly. */
public class LiftingGasValveBlockEntity extends SmartBlockEntity implements MachineStorage, BlockEntityLiftingGasProvider, IHaveGoggleInformation {
    private static final int MAX_VOLUME = 6000;
    private static final int RANGE = 80;
    /** 1000 cubic metres lose one bucket in five minutes. */
    private static final float LEAK = 1 / 6000f;

    private final MachineTank tank = new MachineTank(8000, true, false, this::setChanged).filter(fluid -> fluid == ModFluids.get("helium") || fluid == ModFluids.get("hydrogen"));
    private final List<MachineTank> tanks = List.of(tank);
    private int signal;
    private float leaked;
    @Nullable
    private Balloon balloon;
    @Nullable
    private BlockPos castPosition;
    @Nullable
    private ClientBalloonInfo info;
    private int ticksSinceSync;

    public LiftingGasValveBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setLazyTickRate(10);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Override
    public void initialize() {
        super.initialize();
        updateSignal();
        lazyTick();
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
    public void lazyTick() {
        super.lazyTick();
        if (level == null || isVirtual()) {
            return;
        }
        if (canOutputGas()) {
            tickBalloonLogic();
        }
        if (!level.isClientSide) {
            sendData();
        }
    }

    @Override
    public void tick() {
        super.tick();
        ticksSinceSync++;
        if (level.isClientSide) {
            if (canOutputGas() && level.random.nextInt(6) == 0) {
                Vec3 top = Vec3.atBottomCenterOf(worldPosition).add(level.random.nextDouble() * 0.3 - 0.15, 0.95, level.random.nextDouble() * 0.3 - 0.15);
                level.addParticle(ParticleTypes.WHITE_SMOKE, top.x, top.y, top.z, 0, 0.12, 0);
            }
        } else if (canOutputGas() && balloon != null) {
            leaked += (float) Math.min(getGasOutput(), balloon.getCapacity()) * LEAK;
            tank.remove((int) leaked, false);
            leaked -= (int) leaked;
        }
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (level != null && !level.isClientSide) {
            removeFromBalloon();
        }
    }

    public MachineTank tank() {
        return tank;
    }

    @Override
    public List<MachineTank> getTanks(@Nullable Direction side) {
        return side == Direction.UP ? List.of() : tanks;
    }

    @Nullable
    @Override
    public Balloon getBalloon() {
        return balloon;
    }

    @Override
    public void setBalloon(@Nullable Balloon balloon) {
        this.balloon = balloon;
    }

    @Nullable
    @Override
    public BlockPos getCastPosition() {
        return castPosition;
    }

    @Override
    public void doRaycast() {
        castPosition = getRaycastedPosition(level, Vec3.upFromBottomCenterOf(worldPosition, 1), Vec3.upFromBottomCenterOf(worldPosition, 1 + RANGE));
    }

    @Override
    public double getGasOutput() {
        return canOutputGas() ? MAX_VOLUME * signal / 15.0 : 0;
    }

    @Override
    public LiftingGasType getLiftingGasType() {
        return tank.fluid() == ModFluids.get("hydrogen") ? BalloonContent.HYDROGEN.get() : BalloonContent.HELIUM.get();
    }

    @Override
    public boolean canOutputGas() {
        return signal > 0 && !tank.isEmpty() && !isRemoved();
    }

    @Override
    public double getClientPredictedVolume() {
        return info == null ? 0 : BlockEntityLiftingGasProvider.getPredictedVolume(info, ticksSinceSync);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("Tank", tank.save());
        tag.putInt("Signal", signal);
        if (clientPacket) {
            ClientBalloonInfo.writeToNBT(tag, balloon instanceof ServerBalloon server ? server : null);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        tank.load(tag.getCompound("Tank"));
        signal = tag.getInt("Signal");
        if (clientPacket) {
            ticksSinceSync = 0;
            info = ClientBalloonInfo.readFromNBT(tag);
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        if (tank.isEmpty()) {
            GoggleText.line(tooltip, "valve_no_gas", ChatFormatting.GOLD);
        } else {
            GoggleText.tank(tooltip, tank);
        }
        if (signal == 0) {
            GoggleText.line(tooltip, "valve_no_signal", ChatFormatting.GOLD);
        } else if (canOutputGas() && info != null) {
            addBalloonGoggleInformation(tooltip, info, ticksSinceSync, getAirPressure(info, level));
        }
        return true;
    }
}
