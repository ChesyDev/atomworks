package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.content.control.Monitored;
import com.chesy.atomworks.content.nuclear.ReactorRules.Surroundings;
import com.chesy.atomworks.machine.GoggleText;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.recipe.ItemResult;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.recipe.RecipeInputs;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineStorage;
import com.chesy.atomworks.storage.MachineTank;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.api.equipment.goggles.IHaveHoveringInformation;
import com.simibubi.create.content.fluids.tank.BoilerData;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** One fuel channel of the reactor. It is simulated once per second, {@link ReactorRules} has the numbers. */
public class FissionCoreBlockEntity extends SmartBlockEntity implements MachineStorage, IHaveGoggleInformation, IHaveHoveringInformation, Monitored {
    static final int FUEL = 0;
    static final int SAMPLE = 1;
    static final int SPENT = 2;
    static final int PRODUCT = 3;
    static final int RODS = 4;
    private static final int STEP = 20;
    private static final int SYNC_INTERVAL = 5;
    private static final int COUNTDOWN = 8;
    private static final int MAX_GROUP = 256;
    private static final float DOSE_AT_FULL_FLUX = 3;

    /** What the core found above it, the names are lang keys. */
    private enum Boiler {
        NONE, NO_ENGINE, TOO_SMALL, NO_WATER, OVERLOADED, WORKING
    }

    private class Slots extends MachineInventory {
        Slots() {
            super(2, 0, 2, FissionCoreBlockEntity.this::contentsChanged);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot <= SAMPLE && (level == null || RecipeInputs.usesItem(level, slot == FUEL ? MachineRecipeType.FISSION : MachineRecipeType.IRRADIATION, stack));
        }

        /** Limit for hands and automation, the results may pile up. */
        @Override
        public int getMaxStackSize() {
            return RODS;
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return stack.getMaxStackSize();
        }
    }

    private final Slots inventory = new Slots();
    private final MachineTank coolant = new MachineTank(4000, true, false, this::contentsChanged).filter(FissionCoreBlockEntity::isCoolant);
    private final List<MachineTank> tanks = List.of(coolant);
    private final LerpedFloat glow = LerpedFloat.linear();
    private final LerpedFloat shownTemperature = LerpedFloat.linear().startWithValue(ReactorRules.AMBIENT);

    private float flux;
    private float temperature = ReactorRules.AMBIENT;
    private float burned;
    private float irradiated;
    private float waste;
    private float iodine;
    private float xenon;
    private float boilerHeat = BoilerHeater.NO_HEAT;
    private Boiler boiler = Boiler.NONE;
    private boolean boiling;
    private int countdown;
    private int comparator;
    private int syncCooldown;
    private boolean syncQueued;
    private int synced;
    @Nullable
    private ReactorControllerBlockEntity vessel;
    private long vesselTime;
    private boolean enclosed;
    private long stopUntil;

    public FissionCoreBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    private static boolean isCoolant(Fluid fluid) {
        return fluid == Fluids.WATER || fluid == ModFluids.get("molten_salt");
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(new DirectBeltInputBehaviour(this));
    }

    private void contentsChanged() {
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
        if (level instanceof ServerLevel server) {
            if ((level.getGameTime() + worldPosition.hashCode()) % STEP == 0) {
                simulate(server);
            }
            if (syncCooldown > 0) {
                syncCooldown--;
            } else if (syncQueued) {
                syncQueued = false;
                syncCooldown = SYNC_INTERVAL;
                sendData();
            }
            return;
        }
        glow.chase(flux, 0.07, LerpedFloat.Chaser.EXP);
        glow.tickChaser();
        shownTemperature.chase(temperature, 0.1, LerpedFloat.Chaser.EXP);
        shownTemperature.tickChaser();
        ReactorEffects.tick(this);
    }

    private void simulate(ServerLevel server) {
        MachineRecipe fuel = recipe(MachineRecipeType.FISSION, FUEL);
        MachineRecipe sample = recipe(MachineRecipeType.IRRADIATION, SAMPLE);
        boolean burning = fuel != null && hasRoom(SPENT, fuel);
        ReactorControllerBlockEntity vessel = vessel();
        enclosed = vessel != null;
        iodine = ReactorRules.nextIodine(iodine, flux);
        xenon = ReactorRules.nextXenon(xenon, iodine, flux);
        float free = level.getGameTime() < stopUntil ? 0 : (1 - ReactorRules.poison(xenon)) * (enclosed ? 1 - vessel.rods() : 1);
        flux = ReactorRules.nextFlux(flux, Surroundings.of(level, worldPosition).flux(burning ? ReactorRules.fuelFlux(fuel) : 0) * free);
        if (burning) {
            burned += flux * STEP / fuel.duration();
            if (burned >= 1) {
                burned -= 1;
                convert(FUEL, SPENT, fuel);
            }
        }
        if (sample == null) {
            irradiated = 0;
        } else if (hasRoom(PRODUCT, sample)) {
            irradiated += flux * STEP / sample.duration();
            if (irradiated >= 1) {
                irradiated = 0;
                convert(SAMPLE, PRODUCT, sample);
            }
        }
        float heat = burning ? flux * fuel.energy() : 0;
        waste = inventory.getItem(FUEL).isEmpty() && inventory.getItem(SPENT).isEmpty() ? 0 : ReactorRules.nextWaste(waste, heat);
        heat = Math.max(heat, decayHeat());
        FluidTankBlockEntity tank = level.getBlockEntity(worldPosition.above()) instanceof FluidTankBlockEntity found ? found : null;
        temperature = ReactorRules.nextTemperature(temperature, heat, boilerShare(tank), enclosed ? vessel.cool(temperature, freeSides()) : cool(), enclosed);
        boiling &= !enclosed;
        heatBoiler(tank, heat);
        if (flux > 0.01f) {
            Radiation.emit(server, worldPosition, flux * DOSE_AT_FULL_FLUX);
        }
        updateBlock();
        if (temperature < ReactorRules.MELTING) {
            countdown = 0;
        } else if (countdown == 0) {
            countdown = COUNTDOWN;
        } else if (--countdown == 0) {
            Meltdown.start(server, this);
            return;
        }
        int state = Objects.hash(Math.round(flux * 200), Math.round(temperature), Math.round(burned * 500), Math.round(irradiated * 500), boilerHeat, boiler, boiling, countdown, enclosed,
            Math.round(ReactorRules.poison(xenon) * 100), Math.round(decayHeat() * 10));
        if (state != synced) {
            synced = state;
            contentsChanged();
        }
    }

    /** The controller calls it every second while the vessel around this core is complete. */
    void enclose(ReactorControllerBlockEntity controller) {
        vessel = controller;
        vesselTime = level.getGameTime();
    }

    @Nullable
    private ReactorControllerBlockEntity vessel() {
        return vessel == null || vessel.isRemoved() || level.getGameTime() - vesselTime > 2 * STEP ? null : vessel;
    }

    private int freeSides() {
        int free = 0;
        for (Direction direction : Direction.values()) {
            BlockPos side = worldPosition.relative(direction);
            if (level.getBlockState(side).getCollisionShape(level, side).isEmpty()) {
                free++;
            }
        }
        return free;
    }

    float decayHeat() {
        return waste * ReactorRules.DECAY_HEAT;
    }

    float xenon() {
        return xenon;
    }

    @Nullable
    private MachineRecipe recipe(MachineRecipeType type, int slot) {
        ItemStack stack = inventory.getItem(slot);
        if (stack.isEmpty() || level == null) {
            return null;
        }
        for (MachineRecipe recipe : RecipeInputs.recipes(level, type)) {
            if (!recipe.items().isEmpty() && recipe.items().get(0).test(stack) && stack.getCount() >= recipe.items().get(0).count()) {
                return recipe;
            }
        }
        return null;
    }

    private boolean hasRoom(int slot, MachineRecipe recipe) {
        ItemStack present = inventory.getItem(slot);
        for (ItemResult result : recipe.results()) {
            if (!present.isEmpty() && (!ItemStack.isSameItemSameComponents(present, result.stack()) || present.getCount() + result.stack().getCount() > present.getMaxStackSize())) {
                return false;
            }
        }
        return true;
    }

    private void convert(int from, int to, MachineRecipe recipe) {
        inventory.removeItem(from, recipe.items().get(0).count());
        for (ItemResult result : recipe.results()) {
            ItemStack made = result.roll(level.random);
            if (!made.isEmpty()) {
                inventory.setItem(to, made.copyWithCount(made.getCount() + inventory.getItem(to).getCount()));
            }
        }
    }

    /** Uses the coolant tank and returns the heat it takes. Touching cores share their coolant, so one pipe is enough for all. */
    private float cool() {
        for (Direction direction : Direction.values()) {
            BlockPos side = worldPosition.relative(direction);
            if (!coolant.isEmpty() && level.isLoaded(side) && level.getBlockEntity(side) instanceof FissionCoreBlockEntity other && other.coolant.amount() < coolant.amount()) {
                int moved = other.coolant.add(coolant.fluid(), (coolant.amount() - other.coolant.amount()) / 4, false);
                coolant.remove(moved, false);
            }
        }
        boolean water = coolant.fluid() == Fluids.WATER;
        float loss = coolant.isEmpty() ? 0 : ReactorRules.coolantLoss(temperature, water);
        boiling = water && loss > 0;
        if (boiling) {
            int needed = Mth.ceil(loss * ReactorRules.WATER_PER_HEAT);
            loss *= coolant.remove(needed, false) / (float) needed;
        }
        return loss;
    }

    private float boilerShare(@Nullable FluidTankBlockEntity tank) {
        FluidTankBlockEntity controller = tank == null ? null : tank.getControllerBE();
        if (controller == null) {
            boiler = Boiler.NONE;
            return 0;
        }
        BoilerData data = controller.boiler;
        int size = data.getMaxHeatLevelForBoilerSize(controller.getTotalTankSize());
        int water = data.getMaxHeatLevelForWaterSupply();
        if (!data.isActive() || size == 0 || water == 0) {
            boiler = !data.isActive() ? Boiler.NO_ENGINE : size == 0 ? Boiler.TOO_SMALL : Boiler.NO_WATER;
            return 0;
        }
        float share = Math.min(1, Math.min(size, water) / (float) Math.max(1, data.activeHeat));
        boiler = share < 1 ? Boiler.OVERLOADED : Boiler.WORKING;
        return share;
    }

    private void heatBoiler(@Nullable FluidTankBlockEntity tank, float heat) {
        float levels = heat < 0.05f || temperature < 100 ? BoilerHeater.NO_HEAT : Math.round(heat);
        if (levels != boilerHeat) {
            boilerHeat = levels;
            if (tank != null) {
                tank.updateBoilerTemperature();
            }
        }
    }

    private void updateBlock() {
        int glowing = flux < 0.05f ? 0 : flux < 0.4f ? 1 : flux < 0.8f ? 2 : 3;
        if (getBlockState().getValue(FissionCoreBlock.GLOW) != glowing) {
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(FissionCoreBlock.GLOW, glowing));
        }
        int signal = Mth.clamp((int) (temperature / ReactorRules.MELTING * 15), 0, 15);
        if (signal != comparator) {
            comparator = signal;
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    /** Called by the meltdown. Everything inside is gone. */
    void melt() {
        inventory.clearContent();
        coolant.set(Fluids.EMPTY, 0);
        flux = 0;
        burned = 0;
        irradiated = 0;
        waste = 0;
        iodine = 0;
        xenon = 0;
        countdown = 0;
        temperature = ReactorRules.HOT * 0.8f;
        contentsChanged();
    }

    ItemInteractionResult use(ItemStack held, Player player, InteractionHand hand, Direction side) {
        if (held.isEmpty()) {
            return hand == InteractionHand.MAIN_HAND && take(player) ? ItemInteractionResult.SUCCESS : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (Services.STORAGE.useFluidContainer(level, worldPosition, player, hand, side)) {
            return ItemInteractionResult.SUCCESS;
        }
        ItemStack rest = inventory.addInput(held, level.isClientSide);
        if (rest.getCount() == held.getCount()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            player.setItemInHand(hand, player.hasInfiniteMaterials() ? held : rest);
            level.playSound(null, worldPosition, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.7f, 0.8f);
        }
        return ItemInteractionResult.SUCCESS;
    }

    /** Results first, then the sample, the fuel last. */
    private boolean take(Player player) {
        boolean results = !inventory.getItem(SPENT).isEmpty() || !inventory.getItem(PRODUCT).isEmpty();
        int[] slots = results ? new int[]{SPENT, PRODUCT} : !inventory.getItem(SAMPLE).isEmpty() ? new int[]{SAMPLE} : new int[]{FUEL};
        boolean taken = false;
        for (int slot : slots) {
            if (inventory.getItem(slot).isEmpty()) {
                continue;
            }
            taken = true;
            if (!level.isClientSide) {
                player.getInventory().placeItemBackInInventory(inventory.removeItemNoUpdate(slot));
                inventory.setChanged();
                level.playSound(null, worldPosition, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 0.6f, 1);
            }
        }
        return taken;
    }

    public float flux() {
        return flux;
    }

    public float temperature() {
        return temperature;
    }

    /** Heat levels for the boiler above, {@link BoilerHeater#NO_HEAT} while the core is off. */
    public float boilerHeat() {
        return boilerHeat;
    }

    /** 15 is the melting point. */
    public int comparatorSignal() {
        return comparator;
    }

    public MachineInventory inventory() {
        return inventory;
    }

    public MachineTank coolant() {
        return coolant;
    }

    boolean isBoiling() {
        return boiling;
    }

    int countdown() {
        return countdown;
    }

    float glow(float partialTicks) {
        return glow.getValue(partialTicks);
    }

    float shownTemperature(float partialTicks) {
        return shownTemperature.getValue(partialTicks);
    }

    /** Takes heat out of the core for an engine and returns how hot it was. */
    public float cool(float degrees) {
        float before = temperature;
        temperature = Math.max(ReactorRules.AMBIENT, temperature - degrees);
        return before;
    }

    void setTemperature(float temperature) {
        this.temperature = temperature;
    }

    /** For tests. */
    void setHistory(float waste, float iodine, float xenon) {
        this.waste = waste;
        this.iodine = iodine;
        this.xenon = xenon;
    }

    /** For tests. */
    void setProgress(float burned, float irradiated) {
        this.burned = burned;
        this.irradiated = irradiated;
    }

    @Override
    public List<Reading> readings() {
        ItemStack fuel = inventory.getItem(FUEL);
        float left = fuel.isEmpty() ? 0 : (fuel.getCount() - burned) / RODS;
        return List.of(
            new Reading("temperature", (temperature - ReactorRules.AMBIENT) / (ReactorRules.MELTING - ReactorRules.AMBIENT), Math.round(temperature) + " °C", temperature >= ReactorRules.HOT),
            new Reading("flux", flux, Math.round(flux * 100) + "%"),
            new Reading("fuel", left, Math.round(left * 100) + "%", left <= 0));
    }

    @Override
    public boolean isAlarm() {
        return temperature >= ReactorRules.ALARM;
    }

    @Override
    public boolean canStop() {
        return true;
    }

    /** Stops all cores that touch each other, one alone would not help. */
    @Override
    public void holdStop() {
        List<FissionCoreBlockEntity> group = new ArrayList<>(List.of(this));
        long until = level.getGameTime() + STOP_TICKS;
        stopUntil = until;
        for (int i = 0; i < group.size() && group.size() < MAX_GROUP; i++) {
            for (Direction direction : Direction.values()) {
                BlockPos side = group.get(i).worldPosition.relative(direction);
                if (level.isLoaded(side) && level.getBlockEntity(side) instanceof FissionCoreBlockEntity other && other.stopUntil != until) {
                    other.stopUntil = until;
                    group.add(other);
                }
            }
        }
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
        tag.put("Coolant", coolant.save());
        tag.putFloat("Flux", flux);
        tag.putFloat("Temperature", temperature);
        tag.putFloat("Burned", burned);
        tag.putFloat("Irradiated", irradiated);
        tag.putFloat("Waste", waste);
        tag.putFloat("Iodine", iodine);
        tag.putFloat("Xenon", xenon);
        tag.putFloat("BoilerHeat", boilerHeat);
        tag.putInt("Countdown", countdown);
        tag.putInt("Comparator", comparator);
        if (clientPacket) {
            tag.putInt("Boiler", boiler.ordinal());
            tag.putBoolean("Boiling", boiling);
            tag.putBoolean("Enclosed", enclosed);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        inventory.load(tag.getCompound("Inventory"), registries);
        coolant.load(tag.getCompound("Coolant"));
        flux = tag.getFloat("Flux");
        temperature = Math.max(ReactorRules.AMBIENT, tag.getFloat("Temperature"));
        burned = tag.getFloat("Burned");
        irradiated = tag.getFloat("Irradiated");
        waste = tag.getFloat("Waste");
        iodine = tag.getFloat("Iodine");
        xenon = tag.getFloat("Xenon");
        boilerHeat = tag.contains("BoilerHeat") ? tag.getFloat("BoilerHeat") : BoilerHeater.NO_HEAT;
        countdown = tag.getInt("Countdown");
        comparator = tag.getInt("Comparator");
        if (clientPacket) {
            boiler = Boiler.values()[Mth.clamp(tag.getInt("Boiler"), 0, Boiler.values().length - 1)];
            boiling = tag.getBoolean("Boiling");
            enclosed = tag.getBoolean("Enclosed");
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        GoggleText.line(tooltip, "core_flux", ChatFormatting.GRAY, percent(flux).withStyle(ChatFormatting.AQUA));
        GoggleText.line(tooltip, "core_temperature", ChatFormatting.GRAY, Component.literal(Math.round(temperature) + " °C").withStyle(temperatureColor()));
        float poison = ReactorRules.poison(xenon);
        if (poison >= 0.01f) {
            GoggleText.line(tooltip, "core_xenon", ChatFormatting.LIGHT_PURPLE, percent(poison));
        }
        if (flux < 0.05f && decayHeat() >= 0.05f) {
            GoggleText.line(tooltip, "core_decay_heat", ChatFormatting.GOLD, String.format("%.1f", decayHeat()));
        }
        if (enclosed) {
            GoggleText.line(tooltip, "core_vessel", ChatFormatting.GRAY);
        } else if (flux > 0) {
            boolean good = boiler == Boiler.WORKING;
            GoggleText.line(tooltip, "core_boiler_" + boiler.name().toLowerCase(Locale.ROOT), good ? ChatFormatting.GRAY : ChatFormatting.GOLD,
                Component.literal(String.valueOf(Math.max(0, Math.round(boilerHeat)))).withStyle(ChatFormatting.GREEN));
        }
        ItemStack fuel = inventory.getItem(FUEL);
        if (fuel.isEmpty()) {
            GoggleText.line(tooltip, "core_no_fuel", ChatFormatting.DARK_GRAY);
        } else {
            GoggleText.line(tooltip, "core_fuel", ChatFormatting.GRAY, amount(fuel), percent(1 - burned).withStyle(ChatFormatting.GREEN));
        }
        if (!inventory.getItem(SAMPLE).isEmpty()) {
            GoggleText.line(tooltip, "core_sample", ChatFormatting.GRAY, amount(inventory.getItem(SAMPLE)), percent(irradiated).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        for (int slot : new int[]{SPENT, PRODUCT}) {
            if (!inventory.getItem(slot).isEmpty()) {
                GoggleText.line(tooltip, "core_ready", ChatFormatting.GRAY, amount(inventory.getItem(slot)));
            }
        }
        if (!coolant.isEmpty()) {
            GoggleText.tank(tooltip, coolant);
        }
        if (isPlayerSneaking && level != null) {
            Surroundings around = Surroundings.of(level, worldPosition);
            GoggleText.line(tooltip, "core_neighbours", ChatFormatting.DARK_GRAY, percent(around.cores()).withStyle(ChatFormatting.GRAY));
            GoggleText.line(tooltip, "core_moderators", ChatFormatting.DARK_GRAY, percent(around.moderators()).withStyle(ChatFormatting.GRAY));
            GoggleText.line(tooltip, "core_rods", ChatFormatting.DARK_GRAY, percent(1 - around.rods()).withStyle(ChatFormatting.GRAY));
        }
        return true;
    }

    /** Warnings are visible without goggles. */
    @Override
    public boolean addToTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        ItemStack spent = inventory.getItem(SPENT);
        if (countdown > 0) {
            warning(tooltip, ChatFormatting.RED, "core_meltdown", "core_meltdown_hint", countdown);
        } else if (temperature >= ReactorRules.ALARM) {
            warning(tooltip, ChatFormatting.RED, "core_alarm", "core_hot_hint");
        } else if (temperature >= ReactorRules.HOT) {
            warning(tooltip, ChatFormatting.GOLD, "core_hot", "core_hot_hint");
        } else if (!spent.isEmpty() && spent.getCount() >= spent.getMaxStackSize()) {
            warning(tooltip, ChatFormatting.GOLD, "core_blocked", "core_blocked_hint");
        } else {
            return false;
        }
        return true;
    }

    private static void warning(List<Component> tooltip, ChatFormatting color, String title, String hint, Object... args) {
        GoggleText.header(tooltip, Component.translatable("goggles.atomworks." + title, args).withStyle(color));
        GoggleText.line(tooltip, hint, ChatFormatting.GRAY);
    }

    private ChatFormatting temperatureColor() {
        return temperature >= ReactorRules.ALARM ? ChatFormatting.RED : temperature >= ReactorRules.HOT ? ChatFormatting.GOLD : ChatFormatting.GREEN;
    }

    private static MutableComponent percent(float value) {
        return Component.literal(Math.round(value * 100) + "%");
    }

    private static MutableComponent amount(ItemStack stack) {
        return stack.getHoverName().copy().append(" x" + stack.getCount()).withStyle(ChatFormatting.WHITE);
    }
}
