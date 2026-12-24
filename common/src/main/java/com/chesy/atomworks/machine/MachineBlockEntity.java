package com.chesy.atomworks.machine;

import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.recipe.HeatRequirement;
import com.chesy.atomworks.recipe.ItemResult;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.recipe.RecipeInputs;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineStorage;
import com.chesy.atomworks.storage.MachineTank;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Base of all rotation powered machines that run {@link MachineRecipe}s. It owns slots and tanks, finds the recipe, counts progress,
 * puts out results, syncs to clients and fills the goggle tooltip. createTanks and createInventory are called from the constructor,
 * so they must not read fields of the subclass. It only turns shafts itself when a subclass overrides getGeneratedSpeed.
 */
public abstract class MachineBlockEntity extends GeneratingKineticBlockEntity implements MachineStorage {
    private static final int SYNC_INTERVAL = 6;
    private static final int WAIT_CHECK_INTERVAL = 10;
    private static final int MAX_CATALYST_HINTS = 3;

    protected final List<MachineTank> tanks;
    protected final MachineInventory inventory;
    protected float progress;
    protected int duration;
    protected boolean running;
    @Nullable
    private RecipeHolder<MachineRecipe> recipe;
    private boolean contentsDirty = true;
    private boolean restored;
    private boolean syncQueued;
    private int syncCooldown;
    private List<Component> waitReasons = List.of();
    private List<Component> missingCatalysts = List.of();

    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        tanks = List.copyOf(createTanks());
        inventory = createInventory();
    }

    public abstract MachineRecipeType recipeType();

    protected abstract List<MachineTank> createTanks();

    protected abstract MachineInventory createInventory();

    protected MachineTank inputTank(int capacity) {
        return new MachineTank(capacity, true, false, this::contentsChanged).filter(this::acceptsFluid);
    }

    protected MachineTank outputTank(int capacity) {
        return new MachineTank(capacity, false, true, this::contentsChanged);
    }

    protected MachineInventory slots(int inputs, int catalysts, int outputs) {
        return new MachineInventory(inputs, catalysts, outputs, this::contentsChanged).validator(this::acceptsItem);
    }

    protected boolean acceptsFluid(net.minecraft.world.level.material.Fluid fluid) {
        return level == null || RecipeInputs.usesFluid(level, recipeType(), fluid);
    }

    protected boolean acceptsItem(MachineInventory.Role role, ItemStack stack) {
        if (level == null) {
            return true;
        }
        return role == MachineInventory.Role.CATALYST ? RecipeInputs.usesCatalyst(level, recipeType(), stack) : RecipeInputs.usesItem(level, recipeType(), stack);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.add(new DirectBeltInputBehaviour(this));
    }

    protected void contentsChanged() {
        contentsDirty = true;
        syncQueued = true;
        if (level != null && !level.isClientSide) {
            setChanged();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null) {
            return;
        }
        if (level.isClientSide) {
            clientTick();
            return;
        }
        serverTick();
        if (syncCooldown > 0) {
            syncCooldown--;
        } else if (syncQueued) {
            syncQueued = false;
            syncCooldown = SYNC_INTERVAL;
            sendData();
        }
    }

    protected void clientTick() {
        if (running && duration > 0) {
            progress = Math.min(duration, progress + progressPerTick());
        }
    }

    protected void serverTick() {
        boolean wasRunning = running;
        running = process();
        if (running != wasRunning) {
            syncQueued = true;
            onRunningChanged(running);
        }
        updateWaitReasons();
    }

    protected void onRunningChanged(boolean running) {
    }

    private void updateWaitReasons() {
        List<Component> reasons = List.of();
        if (!running && hasPower()) {
            if (Math.floorMod(level.getGameTime() + worldPosition.asLong(), WAIT_CHECK_INTERVAL) != 0) {
                return;
            }
            reasons = new ArrayList<>();
            addWaitReasons(currentRecipe(), reasons);
        }
        if (!reasons.equals(waitReasons)) {
            waitReasons = List.copyOf(reasons);
            syncQueued = true;
        }
    }

    /** Machines without power do not explain why they wait. Generators that need no shaft can return true. */
    protected boolean hasPower() {
        return getSpeed() != 0;
    }

    /**
     * Collects why a powered machine stands still, the lines appear on the goggles. Runs on the server twice a second while it waits.
     * The recipe is null if the contents fit no recipe. Override it to add your own reasons, {@link GoggleText#reason} makes one.
     */
    protected void addWaitReasons(@Nullable MachineRecipe recipe, List<Component> reasons) {
        if (recipe == null) {
            if (!missingCatalysts.isEmpty()) {
                reasons.add(GoggleText.reason("missing_catalyst", ComponentUtils.formatList(missingCatalysts, Component.literal(" / "))));
            }
            return;
        }
        if (!recipe.heat().test(heatBelow())) {
            reasons.add(GoggleText.reason("needs_heat", recipe.heat().displayName()));
        }
        if (Math.abs(getSpeed()) < recipe.minSpeed()) {
            reasons.add(GoggleText.reason("needs_speed", recipe.minSpeed()));
        }
        if (!hasRoom(recipe)) {
            reasons.add(GoggleText.reason("output_full"));
        }
    }

    /** Empty while the machine runs or has no power. Known on both sides. */
    public List<Component> waitReasons() {
        return waitReasons;
    }

    private boolean process() {
        if (contentsDirty) {
            contentsDirty = false;
            updateRecipe();
        }
        if (recipe == null || !canWork(recipe.value())) {
            return false;
        }
        progress += progressPerTick();
        if (progress < duration) {
            return true;
        }
        progress -= duration;
        finish(recipe.value());
        return true;
    }

    /** Speed, heat and output space. Subclasses add their own conditions. */
    protected boolean canWork(MachineRecipe recipe) {
        float speed = Math.abs(getSpeed());
        return speed > 0 && speed >= recipe.minSpeed() && recipe.heat().test(heatBelow()) && hasRoom(recipe);
    }

    protected float progressPerTick() {
        return Math.abs(getSpeed()) / 64f;
    }

    protected HeatLevel heatBelow() {
        return level == null ? HeatLevel.NONE : BasinBlockEntity.getHeatLevelOf(level.getBlockState(worldPosition.below()));
    }

    protected MachineRecipe.Input recipeInput() {
        return new MachineRecipe.Input(inventory, tanks);
    }

    private void updateRecipe() {
        boolean keepProgress = restored;
        restored = false;
        MachineRecipe.Input input = recipeInput();
        if (recipe != null && recipe.value().match(input) != null) {
            return;
        }
        List<RecipeHolder<MachineRecipe>> all = recipeType().all(level);
        RecipeHolder<MachineRecipe> next = all.stream()
            .filter(holder -> holder.value().match(input) != null)
            .max(Comparator.comparingInt(holder -> holder.value().specificity()))
            .orElse(null);
        missingCatalysts = next != null ? List.of() : all.stream()
            .filter(holder -> holder.value().lacksCatalyst(input))
            .map(holder -> holder.value().catalystName())
            .limit(MAX_CATALYST_HINTS)
            .toList();
        if (next != recipe) {
            recipe = next;
            duration = next == null ? 0 : next.value().duration();
            progress = keepProgress ? Math.min(progress, duration) : 0;
            syncQueued = true;
        }
    }

    /** Current recipe, server side only. */
    @Nullable
    protected MachineRecipe currentRecipe() {
        return recipe == null ? null : recipe.value();
    }

    protected void finish(MachineRecipe recipe) {
        MachineRecipe.Match match = recipe.match(recipeInput());
        if (match == null) {
            contentsDirty = true;
            return;
        }
        match.consume(recipeInput());
        for (ItemResult result : recipe.results()) {
            ItemStack rolled = result.roll(level.random);
            if (!rolled.isEmpty()) {
                inventory.addOutput(rolled, false);
            }
        }
        List<FluidAmount> fluids = recipe.fluidResults();
        for (int i = 0; i < fluids.size(); i++) {
            MachineTank tank = outputTankFor(i, fluids.get(i), false);
            if (tank != null) {
                tank.add(fluids.get(i).fluid(), fluids.get(i).amount(), false);
            }
        }
        onFinished(recipe);
    }

    protected void onFinished(MachineRecipe recipe) {
    }

    protected boolean hasRoom(MachineRecipe recipe) {
        for (int i = 0; i < recipe.fluidResults().size(); i++) {
            if (outputTankFor(i, recipe.fluidResults().get(i), true) == null) {
                return false;
            }
        }
        int freeSlots = 0;
        for (int slot : inventory.slots(MachineInventory.Role.OUTPUT)) {
            if (inventory.getItem(slot).isEmpty()) {
                freeSlots++;
            }
        }
        for (ItemResult result : recipe.results()) {
            boolean merged = false;
            for (int slot : inventory.slots(MachineInventory.Role.OUTPUT)) {
                ItemStack present = inventory.getItem(slot);
                merged |= ItemStack.isSameItemSameComponents(present, result.stack()) && present.getCount() + result.stack().getCount() <= present.getMaxStackSize();
            }
            if (!merged && --freeSlots < 0) {
                return false;
            }
        }
        return true;
    }

    /** By default result n goes to output tank n, so sides and levels stay predictable. */
    @Nullable
    protected MachineTank outputTankFor(int index, FluidAmount result, boolean mustFit) {
        int seen = 0;
        for (MachineTank tank : tanks) {
            if (tank.isOutput() && seen++ == index) {
                return !mustFit || tank.add(result.fluid(), result.amount(), true) == result.amount() ? tank : null;
            }
        }
        return null;
    }

    public boolean isRunning() {
        return running;
    }

    public float progressFraction(float partialTicks) {
        if (duration <= 0) {
            return 0;
        }
        float value = running ? progress + progressPerTick() * partialTicks : progress;
        return Mth.clamp(value / duration, 0, 1);
    }

    public MachineInventory inventory() {
        return inventory;
    }

    public List<MachineTank> tanks() {
        return tanks;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void setBlockState(BlockState state) {
        BlockState old = getBlockState();
        super.setBlockState(state);
        if (level != null && !level.isClientSide && !(sameValue(BlockStateProperties.HORIZONTAL_FACING, old, state) && sameValue(BlockStateProperties.FACING, old, state))) {
            Services.STORAGE.sidesChanged(this);
        }
    }

    private static boolean sameValue(Property<?> property, BlockState one, BlockState other) {
        return one.getOptionalValue(property).equals(other.getOptionalValue(property));
    }

    @Override
    public WorldlyContainer getItems(@Nullable Direction side) {
        return inventory;
    }

    @Override
    public List<MachineTank> getTanks(@Nullable Direction side) {
        return tanks;
    }

    @Override
    public void destroy() {
        super.destroy();
        Containers.dropContents(level, worldPosition, inventory);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("Inventory", inventory.save(registries));
        ListTag tankList = new ListTag();
        tanks.forEach(tank -> tankList.add(tank.save()));
        tag.put("Tanks", tankList);
        tag.putFloat("Progress", progress);
        if (clientPacket) {
            tag.putInt("Duration", duration);
            tag.putBoolean("Running", running);
            ListTag reasonList = new ListTag();
            waitReasons.forEach(reason -> reasonList.add(StringTag.valueOf(Component.Serializer.toJson(reason, registries))));
            tag.put("WaitReasons", reasonList);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        inventory.load(tag.getCompound("Inventory"), registries);
        ListTag tankList = tag.getList("Tanks", Tag.TAG_COMPOUND);
        for (int i = 0; i < tanks.size(); i++) {
            tanks.get(i).load(i < tankList.size() ? tankList.getCompound(i) : new CompoundTag());
        }
        progress = tag.getFloat("Progress");
        contentsDirty = true;
        restored = !clientPacket;
        if (clientPacket) {
            duration = tag.getInt("Duration");
            running = tag.getBoolean("Running");
            List<Component> reasons = new ArrayList<>();
            tag.getList("WaitReasons", Tag.TAG_STRING).forEach(reason -> reasons.add(Component.Serializer.fromJson(reason.getAsString(), registries)));
            waitReasons = reasons;
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        addContents(tooltip);
        waitReasons.forEach(reason -> GoggleText.line(tooltip, reason));
        addStatus(tooltip);
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }

    /** Goggle lines right below the name, by default all fluids and items. */
    protected void addContents(List<Component> tooltip) {
        GoggleText.contents(tooltip, tanks, inventory);
    }

    /** Goggle lines between the contents and the stress values, by default the progress bar. */
    protected void addStatus(List<Component> tooltip) {
        if (running && duration > 0) {
            GoggleText.progress(tooltip, progressFraction(0));
        }
    }
}
