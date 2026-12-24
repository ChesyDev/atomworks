package com.chesy.atomworks.content.accelerator;

import com.chesy.atomworks.machine.GoggleText;
import com.chesy.atomworks.registry.ModFluids;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Holds the liquid helium of one magnet. Magnets that touch each other share it, so one pipe can feed a whole row. */
public class SuperconductingMagnetBlockEntity extends SmartBlockEntity implements MachineStorage, IHaveGoggleInformation {
    public static final int CAPACITY = 1000;
    private static final int COLD_AT = 20;
    private static final int SYNC_STEP = 40;

    private final MachineTank helium = new MachineTank(CAPACITY, true, false, this::setChanged).filter(fluid -> fluid == ModFluids.get("liquid_helium"));
    private final List<MachineTank> tanks = List.of(helium);
    private int synced;

    public SuperconductingMagnetBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setLazyTickRate(4);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (level == null || level.isClientSide) {
            return;
        }
        share();
        BlockState state = getBlockState();
        boolean cold = isCold() ? !helium.isEmpty() : helium.amount() >= COLD_AT;
        if (cold != isCold()) {
            level.setBlock(worldPosition, state.setValue(SuperconductingMagnetBlock.COLD, cold), Block.UPDATE_ALL);
        }
        if (Math.abs(helium.amount() - synced) >= SYNC_STEP || helium.isEmpty() != (synced == 0) || helium.space() == 0 && synced != CAPACITY) {
            synced = helium.amount();
            sendData();
        }
    }

    /** Every magnet only looks to one side, the other pair is handled by its neighbour. */
    private void share() {
        Direction side = Direction.get(Direction.AxisDirection.POSITIVE, getBlockState().getValue(SuperconductingMagnetBlock.AXIS));
        BlockPos next = worldPosition.relative(side);
        if (!level.isLoaded(next) || !(level.getBlockEntity(next) instanceof SuperconductingMagnetBlockEntity other) || !RingSegment.opensTo(other.getBlockState(), side)) {
            return;
        }
        int half = (helium.amount() - other.helium.amount()) / 2;
        if (half > 0) {
            helium.remove(other.helium.add(helium.fluid(), half, false), false);
        } else if (half < 0) {
            other.helium.remove(helium.add(other.helium.fluid(), -half, false), false);
        }
    }

    public boolean isCold() {
        return getBlockState().getValue(SuperconductingMagnetBlock.COLD);
    }

    public MachineTank helium() {
        return helium;
    }

    void boilOff(int amount) {
        helium.remove(amount, false);
    }

    @Override
    public List<MachineTank> getTanks(@Nullable Direction side) {
        return side == null || side.getAxis().isVertical() ? tanks : List.of();
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("Helium", helium.save());
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        helium.load(tag.getCompound("Helium"));
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        if (!helium.isEmpty()) {
            GoggleText.tank(tooltip, helium);
        }
        if (isCold()) {
            GoggleText.line(tooltip, "magnet_cold", ChatFormatting.AQUA, Component.literal("+" + Math.round(BeamEnergy.PER_MAGNET) + " MeV").withStyle(ChatFormatting.GOLD));
        } else {
            GoggleText.line(tooltip, "magnet_warm", ChatFormatting.GOLD);
        }
        return true;
    }
}
