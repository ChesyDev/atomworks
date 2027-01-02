package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.machine.GoggleText;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.recipe.RecipeInputs;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineStorage;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Four places for fuel rods. They only cool in water, and only water above the rack stops their radiation. */
public class SpentFuelRackBlockEntity extends SmartBlockEntity implements MachineStorage, IHaveGoggleInformation {
    static final int HOT = 0;
    static final int COLD = 1;
    static final int RODS = 4;
    private static final int STEP = 20;
    private static final float UNDER_WATER = 0.05f;

    private class Places extends MachineInventory {
        Places() {
            super(1, 0, 1, SpentFuelRackBlockEntity.this::contentsChanged);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot == HOT && (level == null || RecipeInputs.usesItem(level, MachineRecipeType.FUEL_COOLING, stack)) && getItem(HOT).getCount() + getItem(COLD).getCount() < RODS;
        }

        @Override
        public int getMaxStackSize() {
            return RODS;
        }
    }

    private final Places inventory = new Places();
    private float progress;

    public SpentFuelRackBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(new DirectBeltInputBehaviour(this));
    }

    private void contentsChanged() {
        if (level != null && !level.isClientSide) {
            notifyUpdate();
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    boolean isWet() {
        return getBlockState().getValue(SpentFuelRackBlock.WATERLOGGED);
    }

    boolean isCovered() {
        return isWet() && level.getFluidState(worldPosition.above()).is(FluidTags.WATER);
    }

    @Override
    public void tick() {
        super.tick();
        if (level instanceof ServerLevel server && (level.getGameTime() + worldPosition.hashCode()) % STEP == 0) {
            simulate(server);
        }
    }

    /** One step of a second. */
    void simulate(ServerLevel server) {
        ItemStack hot = inventory.getItem(HOT);
        boolean glowing = !hot.isEmpty() && isWet();
        if (getBlockState().getValue(SpentFuelRackBlock.GLOWING) != glowing) {
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(SpentFuelRackBlock.GLOWING, glowing));
        }
        float dose = Radiation.ofStack(hot) + Radiation.ofStack(inventory.getItem(COLD));
        if (dose > 0) {
            Radiation.emit(server, worldPosition, dose * (isCovered() ? UNDER_WATER : 1));
        }
        MachineRecipe recipe = hot.isEmpty() ? null : recipe(hot);
        if (recipe == null) {
            progress = 0;
            return;
        }
        ItemStack made = recipe.results().get(0).stack();
        ItemStack cold = inventory.getItem(COLD);
        if (!glowing || !cold.isEmpty() && !cold.is(made.getItem())) {
            return;
        }
        progress += hot.getCount() * STEP / (float) recipe.duration();
        if (progress >= 1) {
            progress = 0;
            inventory.removeItem(HOT, 1);
            inventory.setItem(COLD, made.copyWithCount(cold.getCount() + 1));
        }
        sendData();
        setChanged();
    }

    @Nullable
    private MachineRecipe recipe(ItemStack stack) {
        for (MachineRecipe recipe : RecipeInputs.recipes(level, MachineRecipeType.FUEL_COOLING)) {
            if (recipe.items().get(0).test(stack)) {
                return recipe;
            }
        }
        return null;
    }

    boolean use(ItemStack held, Player player, InteractionHand hand) {
        if (held.isEmpty()) {
            int slot = inventory.getItem(COLD).isEmpty() ? HOT : COLD;
            if (hand != InteractionHand.MAIN_HAND || inventory.getItem(slot).isEmpty()) {
                return false;
            }
            if (!level.isClientSide) {
                player.getInventory().placeItemBackInInventory(inventory.removeItemNoUpdate(slot));
                inventory.setChanged();
                level.playSound(null, worldPosition, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 0.6f, 1);
            }
            return true;
        }
        int room = RODS - inventory.getItem(HOT).getCount() - inventory.getItem(COLD).getCount();
        if (room <= 0 || !inventory.canPlaceItem(HOT, held)) {
            return false;
        }
        if (!level.isClientSide) {
            int moved = Math.min(room, held.getCount());
            inventory.setItem(HOT, held.copyWithCount(inventory.getItem(HOT).getCount() + moved));
            if (!player.hasInfiniteMaterials()) {
                held.shrink(moved);
            }
            level.playSound(null, worldPosition, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.7f, 0.8f);
        }
        return true;
    }

    int hot() {
        return inventory.getItem(HOT).getCount();
    }

    int cold() {
        return inventory.getItem(COLD).getCount();
    }

    MachineInventory inventory() {
        return inventory;
    }

    /** For tests. */
    void setProgress(float progress) {
        this.progress = progress;
    }

    @Override
    public WorldlyContainer getItems(@Nullable Direction side) {
        return inventory;
    }

    @Override
    public void destroy() {
        super.destroy();
        Containers.dropContents(level, worldPosition, inventory);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("Inventory", inventory.save(registries));
        tag.putFloat("Progress", progress);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        inventory.load(tag.getCompound("Inventory"), registries);
        progress = tag.getFloat("Progress");
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        if (hot() > 0 && !isWet()) {
            GoggleText.line(tooltip, "rack_dry", ChatFormatting.RED);
        }
        if (hot() + cold() > 0) {
            GoggleText.line(tooltip, "rack_rods", ChatFormatting.GRAY, Component.literal(String.valueOf(hot())).withStyle(ChatFormatting.GOLD),
                Component.literal(String.valueOf(cold())).withStyle(ChatFormatting.GREEN));
            if (hot() > 0) {
                GoggleText.progress(tooltip, progress);
            }
            if (isWet() && !isCovered()) {
                GoggleText.line(tooltip, "rack_open", ChatFormatting.GOLD);
            }
        } else {
            GoggleText.line(tooltip, "empty", ChatFormatting.DARK_GRAY);
        }
        return true;
    }
}
