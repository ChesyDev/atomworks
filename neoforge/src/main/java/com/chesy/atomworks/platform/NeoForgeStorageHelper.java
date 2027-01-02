package com.chesy.atomworks.platform;

import org.jetbrains.annotations.Nullable;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.FluidStack;
import com.chesy.atomworks.fluid.FluidAmount;
import com.simibubi.create.content.logistics.vault.ItemVaultBlockEntity;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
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
    public void registerFluidContainer(Supplier<? extends Item> item, int capacity, Predicate<Fluid> filter) {
        PENDING.add(event -> event.registerItem(Capabilities.FluidHandler.ITEM, (stack, context) -> new ContainerHandler(stack, capacity, filter), item.get()));
    }

    @Override
    public void sidesChanged(BlockEntity entity) {
        entity.invalidateCapabilities();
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

    private static @Nullable IFluidHandler tank(Level level, BlockPos pos) {
        return level.getCapability(Capabilities.FluidHandler.BLOCK, pos, null);
    }

    @Override
    public FluidAmount tankContents(Level level, BlockPos pos) {
        IFluidHandler tank = tank(level, pos);
        FluidStack contents = tank == null || tank.getTanks() == 0 ? FluidStack.EMPTY : tank.getFluidInTank(0);
        return contents.isEmpty() ? FluidAmount.EMPTY : new FluidAmount(contents.getFluid(), contents.getAmount());
    }

    @Override
    public int drainTank(Level level, BlockPos pos, Fluid fluid, int amount) {
        IFluidHandler tank = tank(level, pos);
        return tank == null ? 0 : tank.drain(new FluidStack(fluid, amount), IFluidHandler.FluidAction.EXECUTE).getAmount();
    }

    @Override
    public int fillTank(Level level, BlockPos pos, Fluid fluid, int amount) {
        IFluidHandler tank = tank(level, pos);
        return tank == null ? 0 : tank.fill(new FluidStack(fluid, amount), IFluidHandler.FluidAction.EXECUTE);
    }

    @Override
    public List<ItemStack> vaultItems(ItemVaultBlockEntity vault) {
        List<ItemStack> items = new ArrayList<>();
        var inventory = vault.getInventoryOfBlock();
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            items.add(inventory.getStackInSlot(slot));
        }
        return items;
    }

    @Override
    public boolean isFluidContainer(Player player, InteractionHand hand) {
        return FluidUtil.getFluidHandler(player.getItemInHand(hand).copyWithCount(1)).isPresent();
    }
}
