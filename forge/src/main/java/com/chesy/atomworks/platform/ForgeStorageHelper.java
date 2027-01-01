package com.chesy.atomworks.platform;

import com.simibubi.create.content.logistics.vault.ItemVaultBlockEntity;
import com.chesy.atomworks.Constants;
import com.chesy.atomworks.platform.services.IStorageHelper;
import com.chesy.atomworks.platform.storage.ContainerHandler;
import com.chesy.atomworks.platform.storage.MachineCapabilities;
import com.chesy.atomworks.storage.MachineStorage;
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
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.fluids.FluidUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

public class ForgeStorageHelper implements IStorageHelper {
    private record Container(Supplier<? extends Item> item, int capacity, Predicate<Fluid> filter) {
    }

    private static final List<Supplier<? extends BlockEntityType<?>>> BLOCK_ENTITIES = new ArrayList<>();
    private static final List<Container> CONTAINERS = new ArrayList<>();

    public static void attach() {
        MinecraftForge.EVENT_BUS.addGenericListener(BlockEntity.class, ForgeStorageHelper::attachToBlockEntity);
        MinecraftForge.EVENT_BUS.addGenericListener(ItemStack.class, ForgeStorageHelper::attachToItem);
    }

    private static void attachToBlockEntity(AttachCapabilitiesEvent<BlockEntity> event) {
        BlockEntity entity = event.getObject();
        if (entity instanceof MachineStorage storage && BLOCK_ENTITIES.stream().anyMatch(type -> type.get() == entity.getType())) {
            MachineCapabilities capabilities = new MachineCapabilities(storage);
            event.addCapability(Constants.id("storage"), capabilities);
            event.addListener(capabilities::invalidate);
        }
    }

    private static void attachToItem(AttachCapabilitiesEvent<ItemStack> event) {
        Item item = event.getObject().getItem();
        for (Container container : CONTAINERS) {
            if (container.item.get() == item) {
                event.addCapability(Constants.id("tank"), new ContainerHandler(event.getObject(), container.capacity, container.filter));
            }
        }
    }

    @Override
    public <T extends BlockEntity & MachineStorage> void registerBlockEntity(Supplier<BlockEntityType<T>> type) {
        BLOCK_ENTITIES.add(type);
    }

    @Override
    public void registerFluidContainer(Supplier<? extends Item> item, int capacity, Predicate<Fluid> filter) {
        CONTAINERS.add(new Container(item, capacity, filter));
    }

    @Override
    public void sidesChanged(BlockEntity entity) {
        entity.invalidateCaps();
        entity.reviveCaps();
    }

    @Override
    public boolean useFluidContainer(Level level, BlockPos pos, Player player, InteractionHand hand, Direction side) {
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity == null || !isFluidContainer(player, hand) || !entity.getCapability(ForgeCapabilities.FLUID_HANDLER, side).isPresent()) {
            return false;
        }
        if (!level.isClientSide) {
            FluidUtil.interactWithFluidHandler(player, hand, level, pos, side);
        }
        return true;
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
