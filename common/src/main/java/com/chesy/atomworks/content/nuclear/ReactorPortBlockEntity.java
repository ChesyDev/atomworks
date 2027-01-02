package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.machine.GoggleText;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.storage.MachineStorage;
import com.chesy.atomworks.storage.MachineTank;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.stream.IntStream;

/** Hands out the slots of all cores and the tanks of the controller. */
public class ReactorPortBlockEntity extends SmartBlockEntity implements MachineStorage, IHaveGoggleInformation {
    private static final int TIMEOUT = 50;
    private static final int SLOTS = 4;

    /** Every core has its four slots here, one core after the other. The number of slots follows the vessel. */
    private class Cores implements WorldlyContainer {
        private List<FissionCoreBlockEntity> cores() {
            return controller == null ? List.of() : controller.cores();
        }

        @Nullable
        private WorldlyContainer core(int slot) {
            List<FissionCoreBlockEntity> cores = cores();
            int index = slot / SLOTS;
            return slot < 0 || index >= cores.size() || cores.get(index).isRemoved() ? null : cores.get(index).inventory();
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return IntStream.range(0, getContainerSize()).toArray();
        }

        @Override
        public int getContainerSize() {
            return cores().size() * SLOTS;
        }

        @Override
        public boolean isEmpty() {
            return cores().stream().allMatch(core -> core.inventory().isEmpty());
        }

        @Override
        public ItemStack getItem(int slot) {
            WorldlyContainer core = core(slot);
            return core == null ? ItemStack.EMPTY : core.getItem(slot % SLOTS);
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            WorldlyContainer core = core(slot);
            return core == null ? ItemStack.EMPTY : core.removeItem(slot % SLOTS, amount);
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            WorldlyContainer core = core(slot);
            return core == null ? ItemStack.EMPTY : core.removeItemNoUpdate(slot % SLOTS);
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            WorldlyContainer core = core(slot);
            if (core != null) {
                core.setItem(slot % SLOTS, stack);
            }
        }

        @Override
        public int getMaxStackSize() {
            return FissionCoreBlockEntity.RODS;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            WorldlyContainer core = core(slot);
            return core != null && core.canPlaceItem(slot % SLOTS, stack) && isLowest(slot);
        }

        /** Fills all cores evenly. */
        private boolean isLowest(int slot) {
            int count = getItem(slot).getCount();
            for (int other = slot % SLOTS; other < getContainerSize(); other += SLOTS) {
                if (getItem(other).getCount() < count) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
            return canPlaceItem(slot, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return slot % SLOTS >= FissionCoreBlockEntity.SPENT;
        }

        @Override
        public void setChanged() {
            cores().forEach(core -> core.inventory().setChanged());
        }

        @Override
        public boolean stillValid(Player player) {
            return false;
        }

        @Override
        public void clearContent() {
        }
    }

    private final Cores items = new Cores();
    @Nullable
    private ReactorControllerBlockEntity controller;
    private long attached;

    public ReactorPortBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(new DirectBeltInputBehaviour(this));
    }

    void attach(ReactorControllerBlockEntity found) {
        attached = level.getGameTime();
        if (controller != found) {
            connect(found);
        }
    }

    private void connect(@Nullable ReactorControllerBlockEntity found) {
        controller = found;
        level.setBlockAndUpdate(worldPosition, getBlockState().setValue(ReactorPortBlock.CONNECTED, found != null));
        Services.STORAGE.sidesChanged(this);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level.isClientSide && controller == null && getBlockState().getValue(ReactorPortBlock.CONNECTED) && level.getGameTime() % TIMEOUT == 0
            || controller != null && (controller.isRemoved() || level.getGameTime() - attached > TIMEOUT)) {
            connect(null);
        }
    }

    @Nullable
    ReactorControllerBlockEntity controller() {
        return controller;
    }

    boolean use(ItemStack held, Player player, InteractionHand hand, Direction side) {
        if (held.isEmpty()) {
            return false;
        }
        if (level.isClientSide) {
            return getBlockState().getValue(ReactorPortBlock.CONNECTED) && Services.STORAGE.isFluidContainer(player, hand);
        }
        if (controller == null) {
            return false;
        }
        if (Services.STORAGE.useFluidContainer(level, worldPosition, player, hand, side)) {
            return true;
        }
        boolean moved = false;
        for (int round = 0; round < SLOTS; round++) {
            for (int slot = 0; slot < items.getContainerSize() && !held.isEmpty(); slot++) {
                ItemStack present = items.getItem(slot);
                if (items.canPlaceItem(slot, held) && present.getCount() < items.getMaxStackSize() && (present.isEmpty() || ItemStack.isSameItemSameComponents(present, held))) {
                    items.setItem(slot, held.copyWithCount(present.getCount() + 1));
                    held.consume(1, player);
                    moved = true;
                }
            }
        }
        return moved;
    }

    @Override
    public WorldlyContainer getItems(@Nullable Direction side) {
        return items;
    }

    @Override
    public List<MachineTank> getTanks(@Nullable Direction side) {
        return controller == null ? List.of() : controller.tanks();
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        boolean connected = getBlockState().getValue(ReactorPortBlock.CONNECTED);
        GoggleText.line(tooltip, connected ? "port_connected" : "port_loose", connected ? ChatFormatting.GREEN : ChatFormatting.RED);
        return true;
    }
}
