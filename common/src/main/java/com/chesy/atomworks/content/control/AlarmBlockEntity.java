package com.chesy.atomworks.content.control;

import com.chesy.atomworks.machine.GoggleText;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Warning light or siren. It works while the machine is in danger or while it gets a redstone signal. */
public class AlarmBlockEntity extends ControlBlockEntity {
    public AlarmBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide && isActive() && getBlockState().is(ControlContent.SIREN.get())) {
            ControlClient.siren(this);
        }
    }

    @Override
    protected void update(@Nullable Monitored machine) {
        setActive(machine != null && machine.isAlarm() || level.hasNeighborSignal(worldPosition));
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        GoggleText.line(tooltip, isActive() ? "alarm_on" : "alarm_off", isActive() ? ChatFormatting.RED : ChatFormatting.GREEN);
        return true;
    }
}
