package com.chesy.atomworks.content.knowledge;

import com.chesy.atomworks.element.Element;
import com.simibubi.create.foundation.blockEntity.SyncedBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class ElementDisplayBlockEntity extends SyncedBlockEntity {
    private static final long NEVER = Long.MIN_VALUE / 2;
    private static final int FLASH = 24;

    private ItemStack sample = ItemStack.EMPTY;
    @Nullable
    private Element element;
    /** Only used by the hydrogen tile: the wall was complete at the last check. */
    private boolean complete;
    private long flashAt = NEVER;

    public ElementDisplayBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public ItemStack sample() {
        return sample;
    }

    @Nullable
    public Element element() {
        return element;
    }

    /** Takes one item of the stack. False if there is a sample already or the item is none. */
    public boolean insert(ItemStack stack, @Nullable Player player) {
        if (!sample.isEmpty() || Samples.elementOf(stack) == null) {
            return false;
        }
        setSample(stack.consumeAndReturn(1, player));
        level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1, 1);
        level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, pitch());
        return true;
    }

    /** Gives the sample back to a player. */
    public void takeOut(Player player) {
        if (sample.isEmpty()) {
            return;
        }
        ItemStack taken = sample;
        setSample(ItemStack.EMPTY);
        player.getInventory().placeItemBackInInventory(taken);
        level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1, 1);
    }

    private void setSample(ItemStack stack) {
        Element previous = element;
        BlockState state = getBlockState().setValue(ElementDisplayBlock.LIT, !stack.isEmpty());
        load(stack);
        level.setBlock(worldPosition, state, Block.UPDATE_ALL);
        notifyUpdate();
        ElementWall.requestCheck(level, worldPosition, state, element != null ? element : previous);
    }

    private void load(ItemStack stack) {
        sample = stack;
        element = Samples.elementOf(stack);
        complete &= element != null;
    }

    void dropSample() {
        if (!sample.isEmpty() && level != null) {
            Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, sample);
            Element lost = element;
            load(ItemStack.EMPTY);
            ElementWall.requestCheck(level, worldPosition, getBlockState(), lost);
        }
    }

    boolean wasComplete() {
        return complete;
    }

    void setComplete(boolean value) {
        if (complete != value) {
            complete = value;
            setChanged();
        }
    }

    void flashIn(int ticks) {
        flashAt = level.getGameTime() + ticks;
    }

    /** From 0 to 1 while the light wave of a complete wall runs over this tile. */
    public float flash(float partialTicks) {
        float age = level == null ? -1 : level.getGameTime() - flashAt + partialTicks;
        return age < 0 || age > FLASH ? 0 : age < 3 ? age / 3 : 1 - (age - 3) / (FLASH - 3);
    }

    void clientTick() {
        if (element != null && level.getGameTime() == flashAt && element.number % 3 == 1) {
            level.playLocalSound(worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, pitch(), false);
        }
    }

    /** Heavier elements ring higher. */
    private float pitch() {
        return element == null ? 1 : 0.6F + element.number / 118F * 1.3F;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!sample.isEmpty()) {
            tag.put("Sample", sample.save(registries));
        }
        if (complete) {
            tag.putBoolean("Complete", true);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        load(ItemStack.parseOptional(registries, tag.getCompound("Sample")));
        complete = tag.getBoolean("Complete");
    }
}
