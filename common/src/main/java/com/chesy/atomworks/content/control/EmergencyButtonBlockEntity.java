package com.chesy.atomworks.content.control;

import com.chesy.atomworks.machine.GoggleText;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Keeps its machine off for as long as the button is pressed. */
public class EmergencyButtonBlockEntity extends ControlBlockEntity {
    public EmergencyButtonBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    InteractionResult press(Player player) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        boolean pressed = !isActive();
        setActive(pressed);
        ((ControlBlock.Button) getBlockState().getBlock()).updateBehind(level, worldPosition, getBlockState());
        level.playSound(null, worldPosition, pressed ? SoundEvents.PISTON_CONTRACT : SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.5f, pressed ? 1.6f : 1.9f);
        player.displayClientMessage(Component.translatable(pressed ? "message.atomworks.emergency_on" : "message.atomworks.emergency_off")
            .withStyle(pressed ? ChatFormatting.RED : ChatFormatting.GREEN), true);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void update(@Nullable Monitored machine) {
        if (machine != null && isActive()) {
            machine.holdStop();
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        if (isActive()) {
            GoggleText.line(tooltip, "emergency_pressed", ChatFormatting.RED);
        }
        return true;
    }
}
