package com.chesy.atomworks.content.accelerator;

import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.machine.GoggleText;
import com.chesy.atomworks.recipe.CountedIngredient;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.recipe.RecipeInputs;
import com.chesy.atomworks.registry.ModSounds;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineStorage;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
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
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;

/** Holds the target, the empty ion traps and the result. The ion injector of the ring does all the work. */
public class CollisionChamberBlockEntity extends SmartBlockEntity implements MachineStorage, IHaveGoggleInformation {
    public static final int TARGET = 0;
    public static final int TRAP = 1;
    public static final int RESULT = 2;
    public static final int BURST_TICKS = 34;
    private static final int COLLISION_EVENT = 1;
    private static final int BEAM_MEMORY = 10;
    private static final int SYNC_INTERVAL = 6;

    private final MachineInventory inventory = new MachineInventory(2, 0, 1, this::contentsChanged) {
        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot == TARGET ? isTarget(stack) : slot == TRAP && isTrap(stack);
        }
    };
    private int revision;
    private boolean syncQueued;
    private int syncCooldown;
    private int beamTicks;
    private int signal;
    @Nullable
    private BlockPos injector;
    private int burst = BURST_TICKS;
    private int burstElement;

    public CollisionChamberBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(new DirectBeltInputBehaviour(this));
    }

    private void contentsChanged() {
        revision++;
        syncQueued = true;
        setChanged();
    }

    private boolean anyRecipe(Predicate<MachineRecipe> test) {
        return level == null || RecipeInputs.recipes(level, MachineRecipeType.COLLISION).stream().anyMatch(test);
    }

    private boolean isTarget(ItemStack stack) {
        return anyRecipe(recipe -> !recipe.items().isEmpty() && recipe.items().get(0).test(stack));
    }

    private boolean isTrap(ItemStack stack) {
        return anyRecipe(recipe -> recipe.container().map(trap -> trap.test(stack)).orElse(false));
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null) {
            return;
        }
        if (level.isClientSide) {
            burst = Math.min(BURST_TICKS, burst + 1);
            return;
        }
        if (beamTicks > 0) {
            beamTicks--;
        } else {
            setSignal(0);
        }
        BlockState state = getBlockState();
        if (state.getValue(CollisionChamberBlock.LIT) != beamTicks > 0) {
            level.setBlock(worldPosition, state.setValue(CollisionChamberBlock.LIT, beamTicks > 0), Block.UPDATE_ALL);
        }
        if (syncCooldown > 0) {
            syncCooldown--;
        } else if (syncQueued) {
            syncQueued = false;
            syncCooldown = SYNC_INTERVAL;
            sendData();
        }
    }

    /** Called by the injector in every tick while the beam runs, the progress is 0 to 1. */
    void onBeam(float progress) {
        beamTicks = BEAM_MEMORY;
        setSignal(1 + Mth.floor(Mth.clamp(progress, 0, 1) * 14));
    }

    private void setSignal(int value) {
        if (value != signal) {
            signal = value;
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    int comparatorSignal() {
        return signal;
    }

    void link(@Nullable BlockPos pos) {
        if (injector == null ? pos != null : !injector.equals(pos)) {
            injector = pos;
            syncQueued = true;
        }
    }

    /** Counts up with every change of the contents. */
    int revision() {
        return revision;
    }

    /** The injector that uses this chamber, null if the ring is not complete or the injector is not loaded. */
    @Nullable
    public IonInjectorBlockEntity injector() {
        return level != null && injector != null && level.isLoaded(injector) && level.getBlockEntity(injector) instanceof IonInjectorBlockEntity entity
            && worldPosition.equals(entity.ring().chamber()) ? entity : null;
    }

    boolean hasRoom(MachineRecipe recipe) {
        return recipe.results().stream().allMatch(result -> inventory.addOutput(result.stack(), true).isEmpty());
    }

    /** One shot at the target. The empty trap is only used when it caught something. */
    void collide(MachineRecipe recipe) {
        CountedIngredient target = recipe.items().get(0);
        inventory.removeItem(TARGET, target.count());
        int number = 0;
        for (var result : recipe.results()) {
            ItemStack product = result.roll(level.random);
            if (product.isEmpty()) {
                continue;
            }
            recipe.container().ifPresent(trap -> inventory.removeItem(TRAP, trap.count()));
            inventory.addOutput(product, false);
            Element element = Element.of(product);
            number = element == null ? 1 : element.number;
        }
        level.blockEvent(worldPosition, getBlockState().getBlock(), COLLISION_EVENT, number);
        level.playSound(null, worldPosition, ModSounds.COLLISION.get(), SoundSource.BLOCKS, 1.6f, number == 0 ? 0.8f : 1);
    }

    @Override
    public boolean triggerEvent(int id, int parameter) {
        if (id != COLLISION_EVENT) {
            return super.triggerEvent(id, parameter);
        }
        if (level.isClientSide) {
            burst = 0;
            burstElement = parameter;
            BeamEffects.burst(this);
        }
        return true;
    }

    /** Runs from 0 to 1 after a collision, 1 means nothing is going on. */
    public float burst(float partialTicks) {
        return burst >= BURST_TICKS ? 1 : Math.min(1, (burst + partialTicks) / BURST_TICKS);
    }

    /** The element that was made in the last collision, null if nothing was caught. */
    @Nullable
    public Element burstElement() {
        return burstElement <= 0 || burstElement > Element.ALL.size() ? null : Element.of(burstElement);
    }

    ItemInteractionResult use(ItemStack stack, Player player, InteractionHand hand) {
        if (stack.isEmpty()) {
            return hand == InteractionHand.MAIN_HAND && (take(player, RESULT) || take(player, TARGET) | take(player, TRAP))
                ? ItemInteractionResult.SUCCESS : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        ItemStack rest = inventory.addInput(stack, level.isClientSide);
        if (rest.getCount() == stack.getCount()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            player.setItemInHand(hand, player.hasInfiniteMaterials() ? stack : rest);
            level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.5f, 1.2f);
        }
        return ItemInteractionResult.SUCCESS;
    }

    private boolean take(Player player, int slot) {
        if (inventory.getItem(slot).isEmpty()) {
            return false;
        }
        if (!level.isClientSide) {
            player.getInventory().placeItemBackInInventory(inventory.removeItemNoUpdate(slot));
            inventory.setChanged();
            level.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2f, 1 + level.random.nextFloat());
        }
        return true;
    }

    public MachineInventory inventory() {
        return inventory;
    }

    @Override
    @Nullable
    public WorldlyContainer getItems(@Nullable Direction side) {
        return side == null || side.getAxis() != getBlockState().getValue(CollisionChamberBlock.AXIS) ? inventory : null;
    }

    @Override
    public void destroy() {
        super.destroy();
        Containers.dropContents(level, worldPosition, inventory);
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).inflate(3);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("Inventory", inventory.save(registries));
        if (clientPacket && injector != null) {
            tag.putLong("Injector", injector.asLong());
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        inventory.load(tag.getCompound("Inventory"), registries);
        revision++;
        if (clientPacket) {
            injector = tag.contains("Injector") ? BlockPos.of(tag.getLong("Injector")) : null;
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        BeamGoggles.describe(tooltip, this);
        GoggleText.contents(tooltip, List.of(), inventory);
        return true;
    }
}
