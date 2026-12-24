package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.machine.GoggleText;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class ControlRodDriveBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    private static final int FULL_STROKE_TICKS = 60;

    private int signal;
    private float depth;
    private float previousDepth;

    public ControlRodDriveBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Override
    public void initialize() {
        super.initialize();
        updateSignal();
    }

    void updateSignal() {
        if (level == null || level.isClientSide) {
            return;
        }
        int now = level.getBestNeighborSignal(worldPosition);
        if (now != signal) {
            signal = now;
            level.playSound(null, worldPosition, now / 15f > depth ? SoundEvents.IRON_TRAPDOOR_CLOSE : SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.4f, 0.7f);
            notifyUpdate();
        }
    }

    /** Both sides move the rod at the same speed, only a new signal is sent. */
    @Override
    public void tick() {
        super.tick();
        previousDepth = depth;
        float target = signal / 15f;
        if (depth != target) {
            depth = Mth.approach(depth, target, 1f / FULL_STROKE_TICKS);
            if (!level.isClientSide) {
                setChanged();
            }
        }
    }

    /** 0 is all the way up, 1 is all the way in. */
    public float depth() {
        return depth;
    }

    public float depth(float partialTicks) {
        return Mth.lerp(partialTicks, previousDepth, depth);
    }

    public boolean isMoving() {
        return depth != previousDepth;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt("Signal", signal);
        tag.putFloat("Depth", depth);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        signal = tag.getInt("Signal");
        float saved = tag.getFloat("Depth");
        if (!clientPacket || Math.abs(saved - depth) > 0.1f) {
            depth = saved;
            previousDepth = saved;
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        GoggleText.line(tooltip, "rod_depth", ChatFormatting.GRAY, Component.literal(Math.round(depth * 100) + "%").withStyle(ChatFormatting.AQUA));
        GoggleText.line(tooltip, depth >= 1 ? "rod_stopped" : depth <= 0 ? "rod_out" : "rod_partly", ChatFormatting.DARK_GRAY);
        return true;
    }
}
