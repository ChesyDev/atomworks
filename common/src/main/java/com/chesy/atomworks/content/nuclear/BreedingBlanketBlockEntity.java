package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.machine.GoggleText;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.recipe.RecipeInputs;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineStorage;
import com.chesy.atomworks.storage.MachineTank;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** The neutrons of the cores that touch it do the work, so it needs no rotation. */
public class BreedingBlanketBlockEntity extends SmartBlockEntity implements MachineStorage, IHaveGoggleInformation {
    private static final int STEP = 20;

    private final MachineInventory inventory = new MachineInventory(1, 0, 0, this::contentsChanged)
        .validator((role, stack) -> level == null || RecipeInputs.usesItem(level, MachineRecipeType.BREEDING, stack));
    private final MachineTank tritium = new MachineTank(4000, false, true, this::contentsChanged);
    private final MachineTank helium = new MachineTank(4000, false, true, this::contentsChanged);
    private final List<MachineTank> tanks = List.of(tritium, helium);
    private float flux;
    private float progress;
    private boolean changed;

    public BreedingBlanketBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(new DirectBeltInputBehaviour(this));
    }

    private void contentsChanged() {
        changed = true;
        if (level != null && !level.isClientSide) {
            setChanged();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide || (level.getGameTime() + worldPosition.hashCode()) % STEP != 0) {
            return;
        }
        float now = 0;
        for (Direction direction : Direction.values()) {
            BlockPos side = worldPosition.relative(direction);
            if (level.isLoaded(side) && level.getBlockEntity(side) instanceof FissionCoreBlockEntity core) {
                now += core.flux();
            }
        }
        now = Math.min(now, ReactorRules.MAX_FLUX);
        changed |= Math.abs(now - flux) > 0.005f;
        flux = now;
        breed();
        if (changed) {
            changed = false;
            sendData();
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    /** Helium that finds no room is let out, only a full tritium tank stops the work. */
    private void breed() {
        ItemStack stack = inventory.getItem(0);
        MachineRecipe recipe = stack.isEmpty() ? null : RecipeInputs.recipes(level, MachineRecipeType.BREEDING).stream().filter(found -> found.items().get(0).test(stack)).findFirst().orElse(null);
        if (recipe == null) {
            progress = 0;
            return;
        }
        List<FluidAmount> made = recipe.fluidResults();
        if (flux <= 0 || tritium.add(made.get(0).fluid(), made.get(0).amount(), true) < made.get(0).amount()) {
            return;
        }
        progress += flux * STEP / recipe.duration();
        changed = true;
        if (progress >= 1) {
            progress -= 1;
            inventory.removeItem(0, recipe.items().get(0).count());
            for (int i = 0; i < made.size(); i++) {
                tanks.get(i).add(made.get(i).fluid(), made.get(i).amount(), false);
            }
        }
    }

    boolean use(ItemStack held, Player player, InteractionHand hand, Direction side) {
        if (held.isEmpty()) {
            if (hand != InteractionHand.MAIN_HAND || inventory.getItem(0).isEmpty()) {
                return false;
            }
            if (!level.isClientSide) {
                player.getInventory().placeItemBackInInventory(inventory.removeItemNoUpdate(0));
                inventory.setChanged();
            }
            return true;
        }
        if (Services.STORAGE.useFluidContainer(level, worldPosition, player, hand, side)) {
            return true;
        }
        ItemStack rest = inventory.addInput(held, level.isClientSide);
        if (rest.getCount() == held.getCount()) {
            return false;
        }
        if (!level.isClientSide) {
            player.setItemInHand(hand, player.hasInfiniteMaterials() ? held : rest);
            level.playSound(null, worldPosition, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.7f, 0.8f);
        }
        return true;
    }

    public MachineTank tritium() {
        return tritium;
    }

    MachineInventory inventory() {
        return inventory;
    }

    /** Brightness of the windows from 0 to 1. */
    float glow() {
        return Mth.clamp(flux, 0, 1);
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
    public List<MachineTank> getTanks(@Nullable Direction side) {
        return tanks;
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
        tag.put("Tritium", tritium.save());
        tag.put("Helium", helium.save());
        tag.putFloat("Flux", flux);
        tag.putFloat("Progress", progress);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        inventory.load(tag.getCompound("Inventory"), registries);
        tritium.load(tag.getCompound("Tritium"));
        helium.load(tag.getCompound("Helium"));
        flux = tag.getFloat("Flux");
        progress = tag.getFloat("Progress");
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        if (flux <= 0) {
            GoggleText.line(tooltip, "blanket_no_flux", ChatFormatting.GOLD);
        } else {
            GoggleText.line(tooltip, "core_flux", ChatFormatting.GRAY, Component.literal(Math.round(flux * 100) + "%").withStyle(ChatFormatting.AQUA));
        }
        if (inventory.getItem(0).isEmpty()) {
            GoggleText.line(tooltip, "blanket_no_lithium", ChatFormatting.GOLD);
        } else {
            GoggleText.progress(tooltip, progress);
        }
        GoggleText.contents(tooltip, tanks, inventory);
        return true;
    }
}
