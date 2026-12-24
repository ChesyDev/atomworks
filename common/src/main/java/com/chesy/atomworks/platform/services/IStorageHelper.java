package com.chesy.atomworks.platform.services;

import com.chesy.atomworks.storage.MachineStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Supplier;

/** Connects {@link MachineStorage} to the item and fluid systems of the loader. */
public interface IStorageHelper {
    /** Makes slots and tanks of the block entity visible to belts, funnels, hoppers and pipes. */
    <T extends BlockEntity & MachineStorage> void registerBlockEntity(Supplier<BlockEntityType<T>> type);

    /** Forwards the upper half of a tall machine to the block entity below it. */
    void registerUpperHalf(Supplier<? extends Block> block);

    /** Lets pipes, spouts and drains fill and empty an item that stores its contents in the fluid_contents component. */
    void registerFluidContainer(Supplier<? extends Item> item, int capacity);

    /** Fills or empties the held item at a block. Returns true if something moved. */
    boolean useFluidContainer(Level level, BlockPos pos, Player player, InteractionHand hand, Direction side);

    /** True if the held item can hold fluids. */
    boolean isFluidContainer(Player player, InteractionHand hand);
}
