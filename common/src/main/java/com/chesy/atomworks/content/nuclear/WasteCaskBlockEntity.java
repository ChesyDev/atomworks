package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.machine.GoggleText;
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
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Takes one kind of waste. A lead plate closes it for good, only a wrench opens it again. */
public class WasteCaskBlockEntity extends SmartBlockEntity implements MachineStorage, IHaveGoggleInformation {
    public static final int ROOM = 16;
    /** What the cask accepts. */
    public static final TagKey<Item> WASTE = TagKey.create(Registries.ITEM, Constants.id("cask_waste"));
    private static final TagKey<Item> SEAL = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "plates/lead"));
    /** The thick wall already helps while the lid is open. */
    private static final float OPEN = 0.3f;

    private class Inside extends MachineInventory {
        Inside() {
            super(1, 0, 0, WasteCaskBlockEntity.this::contentsChanged);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return !isSealed() && stack.is(WASTE);
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return false;
        }

        @Override
        public int getMaxStackSize() {
            return ROOM;
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return ROOM;
        }
    }

    private final Inside inventory = new Inside();

    public WasteCaskBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(new DirectBeltInputBehaviour(this));
    }

    private void contentsChanged() {
        if (level == null || level.isClientSide || isRemoved()) {
            return;
        }
        boolean filled = !contents().isEmpty();
        if (getBlockState().getValue(WasteCaskBlock.FILLED) != filled) {
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(WasteCaskBlock.FILLED, filled));
        }
        notifyUpdate();
        level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
    }

    public boolean isSealed() {
        return getBlockState().getValue(WasteCaskBlock.SEALED);
    }

    public ItemStack contents() {
        return inventory.getItem(0);
    }

    @Override
    public void tick() {
        super.tick();
        if (level instanceof ServerLevel server && !isSealed() && !contents().isEmpty() && (level.getGameTime() + worldPosition.hashCode()) % 20 == 0) {
            Radiation.emit(server, worldPosition, Radiation.ofStack(contents()) * OPEN);
        }
    }

    boolean use(ItemStack held, Player player, InteractionHand hand) {
        if (isSealed()) {
            return false;
        }
        if (held.isEmpty()) {
            if (hand != InteractionHand.MAIN_HAND || contents().isEmpty()) {
                return false;
            }
            if (!level.isClientSide) {
                player.getInventory().placeItemBackInInventory(inventory.removeItemNoUpdate(0));
                inventory.setChanged();
            }
            return true;
        }
        if (held.is(SEAL)) {
            if (contents().isEmpty()) {
                return false;
            }
            if (!level.isClientSide) {
                seal();
                held.consume(1, player);
            }
            return true;
        }
        ItemStack rest = inventory.addInput(held, level.isClientSide);
        if (rest.getCount() == held.getCount()) {
            return false;
        }
        if (!level.isClientSide) {
            player.setItemInHand(hand, player.hasInfiniteMaterials() ? held : rest);
            level.playSound(null, worldPosition, SoundEvents.DECORATED_POT_INSERT, SoundSource.BLOCKS, 0.8f, 0.6f);
        }
        return true;
    }

    void seal() {
        level.setBlockAndUpdate(worldPosition, getBlockState().setValue(WasteCaskBlock.SEALED, true));
        level.playSound(null, worldPosition, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1, 0.5f);
    }

    boolean unseal(@Nullable Player player) {
        if (!isSealed()) {
            return false;
        }
        if (!level.isClientSide) {
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(WasteCaskBlock.SEALED, false));
            level.playSound(null, worldPosition, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1, 0.5f);
        }
        return true;
    }

    MachineInventory inventory() {
        return inventory;
    }

    @Override
    public WorldlyContainer getItems(@Nullable Direction side) {
        return inventory;
    }

    @Override
    public void destroy() {
        super.destroy();
        if (!isSealed()) {
            Containers.dropContents(level, worldPosition, inventory);
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("Inventory", inventory.save(registries));
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        inventory.load(tag.getCompound("Inventory"), registries);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        input.getOrDefault(NuclearContent.SEALED_WASTE.get(), ItemContainerContents.EMPTY).copyInto(inventory.getItems());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (isSealed() && !contents().isEmpty()) {
            components.set(NuclearContent.SEALED_WASTE.get(), ItemContainerContents.fromItems(List.of(contents())));
        }
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("Inventory");
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        if (contents().isEmpty()) {
            GoggleText.line(tooltip, "empty", ChatFormatting.DARK_GRAY);
            return true;
        }
        GoggleText.line(tooltip, contents().getHoverName().copy().withStyle(ChatFormatting.GRAY).append(Component.literal(" " + contents().getCount() + " / " + ROOM).withStyle(ChatFormatting.GREEN)));
        GoggleText.line(tooltip, isSealed() ? "cask_sealed" : "cask_open", isSealed() ? ChatFormatting.GREEN : ChatFormatting.GOLD);
        return true;
    }
}
