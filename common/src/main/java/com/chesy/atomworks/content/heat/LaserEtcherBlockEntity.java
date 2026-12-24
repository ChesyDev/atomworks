package com.chesy.atomworks.content.heat;

import com.chesy.atomworks.machine.GoggleText;
import com.chesy.atomworks.machine.MachineBlockEntity;
import com.chesy.atomworks.recipe.CountedIngredient;
import com.chesy.atomworks.recipe.ItemResult;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.recipe.RecipeInputs;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineTank;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour.ProcessingResult;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.processing.basin.BasinBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.infrastructure.config.AllConfigs;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Works like Create's mechanical press: it stops items on a belt or depot two blocks below and also takes items that lie on the ground there.
 * The lens in the only slot decides which recipes work, items without one pass by.
 */
public class LaserEtcherBlockEntity extends MachineBlockEntity {
    private static final int GROUND_SCAN = 10;
    private static final int PATIENCE = 5;
    private static final int ANSWER_LIFETIME = 40;

    private final LaserHead head = new LaserHead();
    private boolean ground;
    private int unattended;
    private int scanCooldown;
    private ItemStack checked = ItemStack.EMPTY;
    @Nullable
    private MachineRecipe answer;
    private long checkedAt = -ANSWER_LIFETIME;

    public LaserEtcherBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public MachineRecipeType recipeType() {
        return MachineRecipeType.LASER_ETCHING;
    }

    @Override
    protected List<MachineTank> createTanks() {
        return List.of();
    }

    @Override
    protected MachineInventory createInventory() {
        return slots(0, 1, 0);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.add(new BeltProcessingBehaviour(this).whenItemEnters(this::itemEnters).whileItemHeld(this::itemHeld));
    }

    public ItemStack lens() {
        return inventory.getItem(0);
    }

    boolean isLens(ItemStack stack) {
        return RecipeInputs.usesCatalyst(level, recipeType(), stack);
    }

    /** Returns the lens that was inside. */
    ItemStack exchangeLens(ItemStack lens) {
        ItemStack old = lens();
        inventory.setItem(0, lens);
        return old;
    }

    LaserHead head() {
        return head;
    }

    @Override
    protected void contentsChanged() {
        super.contentsChanged();
        checked = ItemStack.EMPTY;
    }

    /** Recipe for an item with the current lens and speed. A waiting item asks in every tick, so the last answer is kept for a moment. */
    @Nullable
    private MachineRecipe etching(ItemStack stack) {
        if (getSpeed() == 0 || lens().isEmpty() || stack.isEmpty()) {
            return null;
        }
        long now = level.getGameTime();
        if (Math.abs(now - checkedAt) >= ANSWER_LIFETIME || !ItemStack.matches(stack, checked)) {
            checked = stack.copy();
            checkedAt = now;
            answer = null;
            for (MachineRecipe recipe : RecipeInputs.recipes(level, recipeType())) {
                if (recipe.items().size() == 1 && accepts(recipe.items().get(0), stack) && recipe.catalyst().map(lens -> lens.test(lens())).orElse(true)) {
                    answer = recipe;
                    break;
                }
            }
        }
        return answer != null && Math.abs(getSpeed()) >= answer.minSpeed() ? answer : null;
    }

    private static boolean accepts(CountedIngredient wanted, ItemStack stack) {
        return stack.getCount() >= wanted.count() && wanted.test(stack);
    }

    private ProcessingResult itemEnters(TransportedItemStack item, TransportedItemStackHandlerBehaviour handler) {
        MachineRecipe recipe = etching(item.stack);
        if (recipe == null) {
            return ProcessingResult.PASS;
        }
        if (!running) {
            start(recipe, false);
        }
        return ProcessingResult.HOLD;
    }

    private ProcessingResult itemHeld(TransportedItemStack item, TransportedItemStackHandlerBehaviour handler) {
        MachineRecipe recipe = etching(item.stack);
        if (!running || recipe == null) {
            return ProcessingResult.PASS;
        }
        unattended = 0;
        if (progress < duration) {
            return ProcessingResult.HOLD;
        }
        int used = used(recipe, item.stack);
        List<TransportedItemStack> results = new ArrayList<>();
        for (ItemStack stack : results(recipe, used)) {
            TransportedItemStack result = item.copy();
            result.stack = stack;
            result.locked = true;
            result.clearFanProcessingData();
            results.add(result);
        }
        TransportedItemStack rest = item.copy();
        rest.stack.shrink(used);
        if (!rest.stack.isEmpty()) {
            handler.handleProcessingOnItem(item, TransportedResult.convertToAndLeaveHeld(results, rest));
        } else {
            handler.handleProcessingOnItem(item, results.isEmpty() ? TransportedResult.removeItem() : TransportedResult.convertTo(results));
        }
        next(rest.stack);
        return ProcessingResult.HOLD;
    }

    /** Items for one run, or for the whole stack when the config lets presses do that. */
    private static int used(MachineRecipe recipe, ItemStack stack) {
        int count = recipe.items().get(0).count();
        return AllConfigs.server().recipes.bulkPressing.get() ? stack.getCount() / count * count : count;
    }

    private List<ItemStack> results(MachineRecipe recipe, int used) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int run = used / recipe.items().get(0).count(); run > 0; run--) {
            for (ItemResult result : recipe.results()) {
                ItemStack rolled = result.roll(level.random);
                for (ItemStack present : stacks) {
                    if (ItemStack.isSameItemSameComponents(present, rolled)) {
                        int moved = Math.min(rolled.getCount(), present.getMaxStackSize() - present.getCount());
                        present.grow(moved);
                        rolled.shrink(moved);
                    }
                }
                if (!rolled.isEmpty()) {
                    stacks.add(rolled);
                }
            }
        }
        return stacks;
    }

    private void start(MachineRecipe recipe, boolean onGround) {
        ground = onGround;
        running = true;
        progress = 0;
        duration = recipe.duration();
        unattended = 0;
        sendData();
    }

    /** Goes on with the rest of the stack or stops. */
    private void next(ItemStack rest) {
        MachineRecipe recipe = etching(rest);
        if (recipe != null) {
            start(recipe, ground);
            return;
        }
        running = false;
        progress = 0;
        sendData();
    }

    @Override
    protected void serverTick() {
        if (running) {
            progress = Math.min(duration, progress + progressPerTick());
            if (ground) {
                etchGround();
            } else if (++unattended > PATIENCE) {
                next(ItemStack.EMPTY);
            }
        } else if (getSpeed() != 0 && !lens().isEmpty() && --scanCooldown <= 0) {
            scanCooldown = GROUND_SCAN;
            ItemEntity item = itemOnGround();
            if (item != null) {
                start(etching(item.getItem()), true);
            }
        }
    }

    private void etchGround() {
        boolean done = progress >= duration;
        if (!done && ++unattended % GROUND_SCAN != 0) {
            return;
        }
        ItemEntity item = itemOnGround();
        if (item == null) {
            next(ItemStack.EMPTY);
        } else if (done) {
            MachineRecipe recipe = etching(item.getItem());
            int used = used(recipe, item.getItem());
            for (ItemStack stack : results(recipe, used)) {
                ItemEntity made = new ItemEntity(level, item.getX(), item.getY(), item.getZ(), stack);
                made.setDefaultPickUpDelay();
                made.setDeltaMovement((level.random.nextFloat() - 0.5) * 0.1, 0.05, (level.random.nextFloat() - 0.5) * 0.1);
                level.addFreshEntity(made);
            }
            ItemStack rest = item.getItem().copy();
            rest.shrink(used);
            item.setItem(rest);
            if (rest.isEmpty()) {
                item.discard();
            }
            next(rest);
        }
    }

    @Nullable
    private ItemEntity itemOnGround() {
        BlockPos target = worldPosition.below(2);
        if (BlockEntityBehaviour.get(level, target, TransportedItemStackHandlerBehaviour.TYPE) != null || BasinBlock.isBasin(level, target)) {
            return null;
        }
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(worldPosition.below()).deflate(0.125))) {
            if (item.isAlive() && item.onGround() && etching(item.getItem()) != null) {
                return item;
            }
        }
        return null;
    }

    @Override
    protected void clientTick() {
        super.clientTick();
        head.tick(this);
    }

    @Override
    protected void addContents(List<Component> tooltip) {
        if (lens().isEmpty()) {
            GoggleText.line(tooltip, "no_lens", ChatFormatting.GOLD);
        } else {
            GoggleText.line(tooltip, "lens", ChatFormatting.GRAY, lens().getHoverName().copy().withStyle(style -> style.withColor(LaserLens.of(lens()).core)));
        }
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).expandTowards(0, -2, 0);
    }
}
