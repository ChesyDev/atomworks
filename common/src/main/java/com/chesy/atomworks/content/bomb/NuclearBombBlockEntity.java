package com.chesy.atomworks.content.bomb;

import com.chesy.atomworks.compat.Ships;
import com.chesy.atomworks.config.ModConfig;
import com.chesy.atomworks.machine.GoggleText;
import com.simibubi.create.api.equipment.goggles.IHaveHoveringInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Counts down with beeps that get faster at the end. Everybody close to it gets a warning. */
public class NuclearBombBlockEntity extends SmartBlockEntity implements IHaveHoveringInformation {
    public static final int COUNTDOWN = 60 * 20;
    private static final int LAST_SECONDS = 10 * 20;

    private int remaining = COUNTDOWN;
    private boolean powered;

    public NuclearBombBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    public boolean isArmed() {
        return getBlockState().getValue(NuclearBombBlock.ARMED);
    }

    public int seconds() {
        return (remaining + 19) / 20;
    }

    public String clock() {
        return String.format("%d:%02d", seconds() / 60, seconds() % 60);
    }

    void setRemaining(int ticks) {
        remaining = ticks;
    }

    void updateSignal() {
        boolean now = level.hasNeighborSignal(worldPosition);
        if (now && !powered && !isArmed() && ModConfig.nuclearBomb) {
            arm(true);
        }
        powered = now;
        setChanged();
    }

    InteractionResult use(Player player) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        String message = null;
        ChatFormatting color = ChatFormatting.GOLD;
        if (!ModConfig.nuclearBomb) {
            message = "bomb_disabled";
        } else if (!player.isShiftKeyDown()) {
            message = isArmed() ? "bomb_how_to_disarm" : "bomb_how_to_arm";
        } else if (isArmed()) {
            arm(false);
            message = "bomb_disarmed";
            color = ChatFormatting.GREEN;
        } else {
            arm(true);
        }
        if (message != null) {
            player.displayClientMessage(Component.translatable("message.atomworks." + message).withStyle(color), true);
        }
        return InteractionResult.SUCCESS;
    }

    void arm(boolean armed) {
        remaining = COUNTDOWN;
        level.setBlockAndUpdate(worldPosition, getBlockState().setValue(NuclearBombBlock.ARMED, armed));
        level.playSound(null, worldPosition, armed ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1, 1.4f);
        notifyUpdate();
    }

    @Override
    public void tick() {
        super.tick();
        if (!isArmed()) {
            return;
        }
        if (level.isClientSide) {
            remaining = Math.max(0, remaining - 1);
            return;
        }
        ServerLevel server = (ServerLevel) level;
        if (!ModConfig.nuclearBomb) {
            arm(false);
            return;
        }
        int interval = remaining <= LAST_SECONDS ? remaining <= LAST_SECONDS / 2 ? 5 : 10 : 20;
        if (remaining % interval == 0) {
            level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 2, remaining <= LAST_SECONDS ? 1.8f : 1.4f);
        }
        if (remaining % 20 == 0) {
            warn(server);
            notifyUpdate();
        }
        if (--remaining <= 0) {
            Detonation.start(server, worldPosition, ModConfig.nuclearBombRadius);
        }
    }

    private void warn(ServerLevel server) {
        Vec3 center = Ships.instance.toWorld(server, Vec3.atCenterOf(worldPosition));
        double range = ModConfig.nuclearBombRadius * Detonation.DAMAGE_RANGE;
        for (ServerPlayer player : server.players()) {
            if (player.position().closerThan(center, range)) {
                player.displayClientMessage(Component.translatable("message.atomworks.bomb_warning", clock()).withStyle(ChatFormatting.RED), true);
            }
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt("Remaining", remaining);
        tag.putBoolean("Powered", powered);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        remaining = tag.contains("Remaining") ? tag.getInt("Remaining") : COUNTDOWN;
        powered = tag.getBoolean("Powered");
    }

    @Override
    public boolean addToTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        if (isArmed()) {
            GoggleText.line(tooltip, "bomb_armed", ChatFormatting.RED, Component.literal(clock()).withStyle(ChatFormatting.WHITE));
        } else {
            GoggleText.line(tooltip, "bomb_safe", ChatFormatting.GREEN);
        }
        return true;
    }
}
