package com.chesy.atomworks.platform;

import java.util.function.ToLongBiFunction;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import com.chesy.atomworks.fluid.FluidAmount;
import com.simibubi.create.content.logistics.vault.ItemVaultBlockEntity;
import net.minecraft.world.item.ItemStack;
import com.chesy.atomworks.machine.UpperHalfBlockEntity;
import com.chesy.atomworks.platform.services.IStorageHelper;
import com.chesy.atomworks.platform.storage.ContainerStorage;
import com.chesy.atomworks.platform.storage.TankStorage;
import com.chesy.atomworks.storage.MachineStorage;
import com.chesy.atomworks.storage.MachineTank;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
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

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

public class FabricStorageHelper implements IStorageHelper {
    @Override
    public <T extends BlockEntity & MachineStorage> void registerBlockEntity(Supplier<BlockEntityType<T>> type) {
        ItemStorage.SIDED.registerForBlockEntity((storage, side) -> {
            WorldlyContainer items = storage.getItems(side);
            return items == null || items.getContainerSize() == 0 ? null : InventoryStorage.of(items, side == null ? Direction.UP : side);
        }, type.get());
        FluidStorage.SIDED.registerForBlockEntity((storage, side) -> {
            List<MachineTank> tanks = storage.getTanks(side);
            return tanks.isEmpty() ? null : TankStorage.of(tanks);
        }, type.get());
    }

    /** Fabric looks up by block, so the entry of the lower half already covers both. */
    @Override
    public void registerUpperHalf(Supplier<BlockEntityType<UpperHalfBlockEntity>> type) {
    }

    @Override
    public void registerFluidContainer(Supplier<? extends Item> item, int capacity, Predicate<Fluid> filter) {
        FluidStorage.ITEM.registerForItems((stack, context) -> new ContainerStorage(context, capacity, filter), item.get());
    }

    @Override
    public boolean useFluidContainer(Level level, BlockPos pos, Player player, InteractionHand hand, Direction side) {
        Storage<FluidVariant> storage = FluidStorage.SIDED.find(level, pos, side);
        if (storage == null || !isFluidContainer(player, hand)) {
            return false;
        }
        if (!level.isClientSide) {
            FluidStorageUtil.interactWithFluidStorage(storage, player, hand);
        }
        return true;
    }

    @Override
    public FluidAmount tankContents(Level level, BlockPos pos) {
        Storage<FluidVariant> tank = FluidStorage.SIDED.find(level, pos, null);
        if (tank != null) {
            for (StorageView<FluidVariant> view : tank) {
                if (!view.isResourceBlank() && view.getAmount() >= FluidConstants.BUCKET / 1000) {
                    return new FluidAmount(view.getResource().getFluid(), (int) (view.getAmount() * 1000 / FluidConstants.BUCKET));
                }
            }
        }
        return FluidAmount.EMPTY;
    }

    @Override
    public int drainTank(Level level, BlockPos pos, Fluid fluid, int amount) {
        return move(level, pos, (tank, transaction) -> tank.extract(FluidVariant.of(fluid), amount * (FluidConstants.BUCKET / 1000), transaction));
    }

    @Override
    public int fillTank(Level level, BlockPos pos, Fluid fluid, int amount) {
        return move(level, pos, (tank, transaction) -> tank.insert(FluidVariant.of(fluid), amount * (FluidConstants.BUCKET / 1000), transaction));
    }

    private static int move(Level level, BlockPos pos, ToLongBiFunction<Storage<FluidVariant>, Transaction> action) {
        Storage<FluidVariant> tank = FluidStorage.SIDED.find(level, pos, null);
        if (tank == null) {
            return 0;
        }
        try (Transaction transaction = Transaction.openOuter()) {
            long moved = action.applyAsLong(tank, transaction);
            transaction.commit();
            return (int) (moved * 1000 / FluidConstants.BUCKET);
        }
    }

    @Override
    public List<ItemStack> vaultItems(ItemVaultBlockEntity vault) {
        List<ItemStack> items = new ArrayList<>();
        var inventory = vault.getInventoryOfBlock();
        for (int slot = 0; slot < inventory.getSlotCount(); slot++) {
            items.add(inventory.getStackInSlot(slot));
        }
        return items;
    }

    @Override
    public boolean isFluidContainer(Player player, InteractionHand hand) {
        return ContainerItemContext.forPlayerInteraction(player, hand).find(FluidStorage.ITEM) != null;
    }
}
