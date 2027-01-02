package com.chesy.atomworks.platform.services;

import com.chesy.atomworks.content.electric.CableBlock;
import com.chesy.atomworks.content.electric.EnergyHolder;
import com.chesy.atomworks.content.electric.EnergyPort;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.machine.UpperHalfBlockEntity;
import com.chesy.atomworks.storage.MachineStorage;
import com.simibubi.create.content.logistics.vault.ItemVaultBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluid;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Connects {@link MachineStorage} to the item and fluid systems of the loader. */
public interface IStorageHelper {
    /** Makes slots and tanks of the block entity visible to belts, funnels, hoppers and pipes. */
    <T extends BlockEntity & MachineStorage> void registerBlockEntity(Supplier<BlockEntityType<T>> type);

    /** Lets pipes and funnels use the upper half of tall machines too. */
    default void registerUpperHalf(Supplier<BlockEntityType<UpperHalfBlockEntity>> type) {
        registerBlockEntity(type);
    }

    /** Lets pipes, spouts and drains fill and empty an item that stores its contents in the fluid_contents component. */
    default void registerFluidContainer(Supplier<? extends Item> item, int capacity) {
        registerFluidContainer(item, capacity, fluid -> true);
    }

    /** The same for items that only take some fluids. */
    void registerFluidContainer(Supplier<? extends Item> item, int capacity, Predicate<Fluid> filter);

    /** Makes pipes and funnels ask again what the sides of a block offer. NeoForge lets them keep the old answer after the block was turned. */
    default void sidesChanged(BlockEntity entity) {
    }

    /** Fills or empties the held item at a block. Returns true if something moved. */
    boolean useFluidContainer(Level level, BlockPos pos, Player player, InteractionHand hand, Direction side);

    /** Items in one block of an item vault of Create. */
    List<ItemStack> vaultItems(ItemVaultBlockEntity vault);

    /** What a fluid tank of Create holds, in mB. */
    FluidAmount tankContents(Level level, BlockPos pos);

    /** Returns how many mB were taken. */
    int drainTank(Level level, BlockPos pos, Fluid fluid, int amount);

    /** Returns how many mB fitted in. */
    int fillTank(Level level, BlockPos pos, Fluid fluid, int amount);

    /** True if the held item can hold fluids. */
    boolean isFluidContainer(Player player, InteractionHand hand);

    /** Opens the energy of the block entity for the cables of all mods. */
    <T extends BlockEntity & EnergyHolder> void registerEnergy(Supplier<BlockEntityType<T>> type);

    void registerCables(List<? extends Supplier<CableBlock>> cables);

    /** The energy a block of any mod offers on one side. */
    @Nullable
    EnergyPort energy(Level level, BlockPos pos, Direction side);
}
