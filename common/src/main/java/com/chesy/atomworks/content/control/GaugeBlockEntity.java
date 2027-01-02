package com.chesy.atomworks.content.control;

import com.chesy.atomworks.machine.GoggleText;
import com.simibubi.create.api.equipment.goggles.IHaveHoveringInformation;
import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Shows one value of a machine with a needle and a number. */
public class GaugeBlockEntity extends ControlBlockEntity implements IHaveHoveringInformation {
    private final LerpedFloat needle = LerpedFloat.linear();
    private int index;
    private int count;
    @Nullable
    private Monitored.Reading reading;
    private int comparator;

    public GaugeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide) {
            needle.chase(reading == null ? 0 : reading.fill(), 0.15, LerpedFloat.Chaser.EXP);
            needle.tickChaser();
        }
    }

    @Override
    protected void update(@Nullable Monitored machine) {
        Monitored.Reading now = null;
        count = 0;
        if (machine != null) {
            List<Monitored.Reading> readings = machine.readings();
            count = readings.size();
            Monitored.Reading raw = readings.get(Math.floorMod(index, count));
            now = new Monitored.Reading(raw.key(), Math.round(Mth.clamp(raw.fill(), 0, 1) * 200) / 200f, raw.value(), raw.bad());
        }
        if (now == null ? reading != null : !now.equals(reading)) {
            reading = now;
            notifyUpdate();
        }
        if (comparator() != comparator) {
            comparator = comparator();
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
        setActive(machine != null && machine.isAlarm());
    }

    InteractionResult next(Player player) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (count > 0 && target() != null && level.getBlockEntity(target()) instanceof Monitored machine) {
            index = (index + 1) % count;
            update(machine.source());
            setChanged();
            player.displayClientMessage(name().withStyle(ChatFormatting.AQUA), true);
            level.playSound(null, worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.3f, 1.4f);
        } else {
            player.displayClientMessage(Component.translatable("message.atomworks.gauge_empty").withStyle(ChatFormatting.GOLD), true);
        }
        return InteractionResult.SUCCESS;
    }

    private MutableComponent name() {
        return Component.translatable("control.atomworks.reading." + (reading == null ? "none" : reading.key()));
    }

    @Nullable
    Monitored.Reading reading() {
        return reading;
    }

    float needle(float partialTicks) {
        return needle.getValue(partialTicks);
    }

    int comparator() {
        return reading == null ? 0 : Math.round(reading.fill() * 15);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt("Index", index);
        if (reading != null) {
            tag.putString("Key", reading.key());
            tag.putFloat("Fill", reading.fill());
            tag.putString("Value", reading.value());
            tag.putBoolean("Bad", reading.bad());
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        index = tag.getInt("Index");
        reading = tag.contains("Key") ? new Monitored.Reading(tag.getString("Key"), tag.getFloat("Fill"), tag.getString("Value"), tag.getBoolean("Bad")) : null;
    }

    @Override
    public boolean addToTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        if (reading == null) {
            return false;
        }
        GoggleText.header(tooltip, name());
        GoggleText.line(tooltip, Component.literal(reading.value()).withStyle(reading.bad() ? ChatFormatting.RED : ChatFormatting.AQUA));
        return true;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        if (reading != null) {
            GoggleText.line(tooltip, name().append(": ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(reading.value()).withStyle(reading.bad() ? ChatFormatting.RED : ChatFormatting.AQUA)));
        }
        return true;
    }
}
