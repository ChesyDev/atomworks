package com.chesy.atomworks.platform;

import com.chesy.atomworks.machine.TallMachineBlock;
import com.chesy.atomworks.platform.services.IStorageHelper;
import com.chesy.atomworks.platform.storage.ContainerHandler;
import com.chesy.atomworks.platform.storage.TankHandler;
import com.chesy.atomworks.storage.MachineStorage;
import com.chesy.atomworks.storage.MachineTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class NeoForgeStorageHelper implements IStorageHelper {
    private static final List<Consumer<RegisterCapabilitiesEvent>> PENDING = new ArrayList<>();

    public static void onRegister(RegisterCapabilitiesEvent event) {
        PENDING.forEach(pending -> pending.accept(event));
    }

    @Override
    public <T extends BlockEntity & MachineStorage> void registerBlockEntity(Supplier<BlockEntityType<T>> type) {
        PENDING.add(event -> {
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type.get(), (storage, side) -> {
                WorldlyContainer items = storage.getItems(side);
                return items == null || items.getContainerSize() == 0 ? null : new SidedInvWrapper(items, side == null ? Direction.UP : side);
            });
            event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, type.get(), (storage, side) -> {
                List<MachineTank> tanks = storage.getTanks(side);
                return tanks.isEmpty() ? null : new TankHandler(tanks);
            });
        });
    }

    @Override
    public void registerUpperHalf(Supplier<? extends Block> block) {
        PENDING.add(event -> {
            forward(event, Capabilities.ItemHandler.BLOCK, block.get());
            forward(event, Capabilities.FluidHandler.BLOCK, block.get());
        });
    }

    private static <T> void forward(RegisterCapabilitiesEvent event, BlockCapability<T, Direction> capability, Block block) {
        event.registerBlock(capability, (level, pos, state, entity, side) -> TallMachineBlock.isUpper(state) ? level.getCapability(capability, pos.below(), side) : null, block);
    }

    @Override
    public void registerFluidContainer(Supplier<? extends Item> item, int capacity) {
        PENDING.add(event -> event.registerItem(Capabilities.FluidHandler.ITEM, (stack, context) -> new ContainerHandler(stack, capacity), item.get()));
    }

    @Override
    public boolean useFluidContainer(Level level, BlockPos pos, Player player, InteractionHand hand, Direction side) {
        if (!isFluidContainer(player, hand) || level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side) == null) {
            return false;
        }
        if (!level.isClientSide) {
            FluidUtil.interactWithFluidHandler(player, hand, level, pos, side);
        }
        return true;
    }

    @Override
    public boolean isFluidContainer(Player player, InteractionHand hand) {
        return FluidUtil.getFluidHandler(player.getItemInHand(hand).copyWithCount(1)).isPresent();
    }
}
