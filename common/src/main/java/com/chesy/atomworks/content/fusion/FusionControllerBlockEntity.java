package com.chesy.atomworks.content.fusion;

import com.chesy.atomworks.content.control.Monitored;
import com.chesy.atomworks.machine.GoggleText;
import com.chesy.atomworks.machine.MachineBlockEntity;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.registry.ModSounds;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineTank;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Brain of the reactor. Outside rotation heats the plasma, after the ignition it burns on its own and the coil on top of the middle column
 * gives rotation. Without fuel, coolant or room for the exhaust the plasma collapses and the reactor has to cool down.
 */
public class FusionControllerBlockEntity extends MachineBlockEntity implements Monitored {
    public enum Phase {
        COLD, HEATING, BURNING, COOLDOWN
    }

    static final int START_SPEED = 128;
    static final int HOTTEST = 150;
    private static final int CAPACITY = 8000;
    private static final int HEATING_TICKS = 1200;
    private static final int HEAT_LOSS_TICKS = 600;
    private static final int COOLDOWN_TICKS = 300;
    private static final int PATIENCE = 60;
    private static final int COOLANT_AMOUNT = 5;
    private static final int COOLANT_TICKS = 50;
    private static final int CHECK_TICKS = 100;
    private static final int HEAT_SYNC_TICKS = 20;
    private static final int SWEEP_TICKS = 26;

    private final FusionVisuals visuals = new FusionVisuals();
    private Phase phase = Phase.COLD;
    private float heat;
    private float boost = 1;
    private int cooldown;
    private int shortage;
    private int coolantTimer;
    private int neededSpeed = START_SPEED;
    private int glow;
    private boolean fuelled;
    private boolean drawsPower;
    private boolean changing;
    private long stopUntil;
    @Nullable
    private FusionReport report;

    public FusionControllerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public MachineRecipeType recipeType() {
        return MachineRecipeType.FUSION;
    }

    @Override
    protected List<MachineTank> createTanks() {
        MachineTank coolant = new MachineTank(CAPACITY, true, false, this::contentsChanged).filter(FusionControllerBlockEntity::isCoolant);
        return List.of(inputTank(CAPACITY), inputTank(CAPACITY), coolant, outputTank(CAPACITY));
    }

    @Override
    protected MachineInventory createInventory() {
        return slots(0, 0, 0);
    }

    static boolean isCoolant(Fluid fluid) {
        return fluid == ModFluids.get("liquid_helium");
    }

    MachineTank coolant() {
        return tanks.get(2);
    }

    MachineTank exhaust() {
        return tanks.get(3);
    }

    @Override
    public List<MachineTank> getTanks(@Nullable Direction side) {
        return isFormed() ? tanks : List.of();
    }

    public boolean isFormed() {
        return getBlockState().getValue(FusionControllerBlock.FORMED);
    }

    public Direction front() {
        return getBlockState().getValue(FusionControllerBlock.HORIZONTAL_FACING);
    }

    /** Middle of the lowest layer. */
    public BlockPos center() {
        return FusionPattern.center(worldPosition, front());
    }

    public Phase phase() {
        return phase;
    }

    public FusionVisuals visuals() {
        return visuals;
    }

    /** From 0 to 1, at 1 the plasma ignites. */
    public float heat() {
        return heat;
    }

    public boolean isUnstable() {
        return shortage > 0;
    }

    /** Makes the start faster, only for tests. */
    void boost(float factor) {
        boost = factor;
    }

    @Nullable
    FusionOutputBlockEntity output() {
        BlockPos top = center().above(FusionPattern.spot(FusionPattern.Kind.COIL, FusionPattern.outputPart()).up());
        return level != null && level.getBlockEntity(top) instanceof FusionOutputBlockEntity output ? output : null;
    }

    // building

    /** What is still missing, looked up twice a second because goggles and the screen ask in every frame. */
    FusionReport report() {
        if (report == null || report.isOutdated(level)) {
            report = new FusionReport(level, worldPosition, front());
        }
        return report;
    }

    /** Turns the loose blocks into the finished reactor when all of them are in place. */
    boolean assemble() {
        if (isFormed()) {
            return false;
        }
        Direction front = FusionPattern.bestFront(level, worldPosition, front());
        BlockPos center = FusionPattern.center(worldPosition, front);
        if (!FusionPattern.check(level, center, front).isEmpty()) {
            return false;
        }
        changing = true;
        KineticBlockEntity.switchToBlockState(level, worldPosition, getBlockState().setValue(FusionControllerBlock.HORIZONTAL_FACING, front).setValue(FusionControllerBlock.FORMED, true));
        place(center, front, true);
        changing = false;
        // Tells pipes that looked before that there are tanks now.
        clearRemoved();
        play(SoundEvents.BEACON_POWER_SELECT, 1, 0.8f);
        play(SoundEvents.IRON_DOOR_CLOSE, 1, 0.6f);
        contentsChanged();
        sendData();
        return true;
    }

    /** Falls back into loose blocks. Blocks that are already gone stay gone. */
    void breakUp() {
        if (changing || !isFormed()) {
            return;
        }
        changing = true;
        if (phase == Phase.BURNING) {
            collapseSounds();
        }
        phase = Phase.COLD;
        heat = 0;
        shortage = 0;
        glow = 0;
        progress = 0;
        drawsPower = false;
        BlockPos center = center();
        Direction front = front();
        place(center, front, false);
        if (level.getBlockState(worldPosition).is(getBlockState().getBlock())) {
            KineticBlockEntity.switchToBlockState(level, worldPosition, getBlockState().setValue(FusionControllerBlock.FORMED, false));
            clearRemoved();
            sendData();
        }
        changing = false;
    }

    private void place(BlockPos center, Direction front, boolean formed) {
        for (FusionPattern.Cell cell : FusionPattern.CELLS) {
            BlockPos pos = center.offset(cell.offset(front));
            if (cell.kind().block() instanceof FusionPart && level.getBlockState(pos).is(cell.kind().block())) {
                level.setBlock(pos, cell.state(front, formed), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        for (FusionPattern.Cell cell : FusionPattern.CELLS) {
            BlockPos pos = center.offset(cell.offset(front));
            BlockState state = level.getBlockState(pos);
            if (cell.kind() == FusionPattern.Kind.VESSEL && state.getBlock() instanceof FusionPart) {
                state.updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
                level.updateNeighborsAt(pos, state.getBlock());
            }
        }
    }

    private boolean isIntact() {
        BlockPos center = center();
        return !level.hasChunksAt(center.offset(-4, 0, -4), center.offset(4, 2, 4)) || FusionPattern.isIntact(level, center, front());
    }

    // running

    @Override
    protected void serverTick() {
        if (!isFormed()) {
            return;
        }
        if (Math.floorMod(level.getGameTime() + worldPosition.asLong(), CHECK_TICKS) == 0 && !isIntact()) {
            breakUp();
            return;
        }
        super.serverTick();
        MachineRecipe fuel = currentRecipe();
        if (level.getGameTime() < stopUntil) {
            shutDown();
        }
        switch (phase) {
            case COLD, HEATING -> warmUp(fuel);
            case BURNING -> burn(fuel);
            case COOLDOWN -> {
                setPowerDemand(false);
                if (--cooldown <= 0) {
                    setPhase(Phase.COLD);
                }
            }
        }
        updateGlow();
    }

    @Override
    protected boolean canWork(MachineRecipe recipe) {
        return phase == Phase.BURNING && !coolant().isEmpty() && hasRoom(recipe);
    }

    @Override
    protected float progressPerTick() {
        return 1;
    }

    private float heatingRate() {
        return Math.abs(getSpeed()) / START_SPEED / HEATING_TICKS * boost;
    }

    private void warmUp(@Nullable MachineRecipe fuel) {
        int speed = fuel == null ? START_SPEED : Math.max(START_SPEED, fuel.minSpeed());
        if (fuelled != (fuel != null) || speed != neededSpeed) {
            fuelled = fuel != null;
            neededSpeed = speed;
            sendData();
        }
        boolean supplied = fuel != null && !coolant().isEmpty();
        // The demand stays while the shaft is too weak. Otherwise an overstressed network would switch on and off all the time.
        setPowerDemand(supplied);
        float before = heat;
        if (supplied && Math.abs(getSpeed()) >= speed) {
            setPhase(Phase.HEATING);
            useCoolant();
            float rate = heatingRate();
            heat += rate;
            if (before < 1 - SWEEP_TICKS * rate && heat >= 1 - SWEEP_TICKS * rate) {
                play(ModSounds.ACCELERATOR_PULSE.get(), 1.2f, 0.9f);
            }
            if (heat >= 1) {
                ignite(fuel);
                return;
            }
        } else {
            setPhase(Phase.COLD);
            heat = Math.max(0, heat - 1f / HEAT_LOSS_TICKS);
        }
        if (heat != before && level.getGameTime() % HEAT_SYNC_TICKS == 0) {
            sendData();
        }
    }

    private void ignite(MachineRecipe fuel) {
        heat = 1;
        shortage = 0;
        setPowerDemand(false);
        setPhase(Phase.BURNING);
        drive(fuel.energy());
        play(SoundEvents.LIGHTNING_BOLT_IMPACT, 1.5f, 0.6f);
        play(SoundEvents.BEACON_ACTIVATE, 1.5f, 0.7f);
    }

    /** Short gaps in the supply only make the plasma flicker. */
    private void burn(@Nullable MachineRecipe fuel) {
        boolean wasUnstable = isUnstable();
        shortage = running && useCoolant() ? 0 : shortage + 1;
        if (shortage > PATIENCE) {
            collapse();
            return;
        }
        if (isUnstable() != wasUnstable) {
            sendData();
        }
        if (fuel != null) {
            drive(fuel.energy());
        }
    }

    private void collapse() {
        shutDown();
        collapseSounds();
    }

    private void shutDown() {
        heat = 0;
        shortage = 0;
        progress = 0;
        cooldown = COOLDOWN_TICKS;
        drive(0);
        setPhase(Phase.COOLDOWN);
    }

    @Override
    public List<Reading> readings() {
        return List.of(
            new Reading("plasma", heat, Math.round(heat * 100) + "%", isUnstable()),
            new Reading("coolant", coolant().fill(), Math.round(coolant().fill() * 100) + "%", coolant().fill() < 0.1f));
    }

    @Override
    public boolean isAlarm() {
        return isUnstable();
    }

    @Override
    public boolean canStop() {
        return true;
    }

    @Override
    public void holdStop() {
        stopUntil = level.getGameTime() + STOP_TICKS;
    }

    private void collapseSounds() {
        play(SoundEvents.BEACON_DEACTIVATE, 1.5f, 0.6f);
        play(SoundEvents.FIRE_EXTINGUISH, 1, 0.5f);
    }

    private void drive(float stress) {
        FusionOutputBlockEntity output = output();
        if (output != null) {
            output.drive(stress);
        }
    }

    /** Takes a sip of coolant every few seconds. False when the tank is dry. */
    private boolean useCoolant() {
        if (coolant().isEmpty()) {
            return false;
        }
        if (++coolantTimer >= COOLANT_TICKS) {
            coolantTimer = 0;
            coolant().remove(COOLANT_AMOUNT, false);
        }
        return true;
    }

    private void setPhase(Phase next) {
        if (phase != next) {
            phase = next;
            setChanged();
            sendData();
        }
    }

    private void setPowerDemand(boolean demand) {
        if (drawsPower != demand) {
            drawsPower = demand;
            if (hasNetwork()) {
                getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
            }
            sendData();
        }
    }

    @Override
    public float calculateStressApplied() {
        if (drawsPower) {
            return super.calculateStressApplied();
        }
        lastStressApplied = 0;
        return 0;
    }

    private void updateGlow() {
        int wanted = phase == Phase.BURNING ? 3 : phase == Phase.HEATING ? heat < 0.4f ? 1 : 2 : 0;
        if (wanted == glow) {
            return;
        }
        glow = wanted;
        BlockPos center = center();
        for (FusionPattern.Cell cell : FusionPattern.CELLS) {
            if (cell.kind() == FusionPattern.Kind.GLASS) {
                BlockPos pos = center.offset(cell.offset(front()));
                BlockState state = level.getBlockState(pos);
                if (FusionPart.isFormed(state) && state.getBlock() instanceof FusionGlassBlock) {
                    level.setBlock(pos, state.setValue(FusionGlassBlock.GLOW, glow), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
    }

    private void play(SoundEvent sound, float volume, float pitch) {
        level.playSound(null, center().above(), sound, SoundSource.BLOCKS, volume, pitch);
    }

    @Override
    protected void clientTick() {
        super.clientTick();
        if (phase == Phase.HEATING) {
            heat = Math.min(1, heat + heatingRate());
        }
        visuals.tick(phase, heat, isUnstable());
        if (isFormed()) {
            FusionEffects.tick(this);
        }
    }

    // saving

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putString("Phase", phase.name());
        tag.putFloat("Heat", heat);
        tag.putInt("Cooldown", cooldown);
        tag.putInt("Shortage", shortage);
        tag.putInt("NeededSpeed", neededSpeed);
        tag.putInt("Glow", glow);
        tag.putBoolean("Fuelled", fuelled);
        tag.putBoolean("DrawsPower", drawsPower);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        Phase before = phase;
        phase = Phase.COLD;
        for (Phase value : Phase.values()) {
            if (value.name().equals(tag.getString("Phase"))) {
                phase = value;
            }
        }
        heat = Mth.clamp(tag.getFloat("Heat"), 0, 1);
        cooldown = tag.getInt("Cooldown");
        shortage = tag.getInt("Shortage");
        neededSpeed = Math.max(START_SPEED, tag.getInt("NeededSpeed"));
        glow = tag.getInt("Glow");
        fuelled = tag.getBoolean("Fuelled");
        drawsPower = tag.getBoolean("DrawsPower");
        if (clientPacket) {
            visuals.phaseChanged(before, phase);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void setBlockState(BlockState state) {
        super.setBlockState(state);
        invalidateRenderBoundingBox();
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return isFormed() ? new AABB(center().above()).inflate(8, 2, 8) : new AABB(worldPosition).expandTowards(0, 1, 0);
    }

    // goggles

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        if (!isFormed()) {
            GoggleText.header(tooltip, getBlockState().getBlock().getName());
            report().addTo(tooltip);
            return true;
        }
        addSummary(tooltip);
        addTank(tooltip, "fuel", tanks.get(0));
        if (!tanks.get(1).isEmpty()) {
            addTank(tooltip, "fuel", tanks.get(1));
        }
        addTank(tooltip, "coolant", coolant());
        addTank(tooltip, "exhaust", exhaust());
        FusionOutputBlockEntity output = output();
        if (output != null && output.output() > 0) {
            GoggleText.line(tooltip, "fusion_output", ChatFormatting.AQUA, String.format("%,d", Math.round(output.output())));
        }
        float stress = calculateStressApplied();
        if (stress > 0) {
            addStressImpactStats(tooltip, stress);
        }
        return true;
    }

    private static void addTank(List<Component> tooltip, String label, MachineTank tank) {
        MutableComponent text = text(label, ChatFormatting.GRAY);
        GoggleText.line(tooltip, tank.isEmpty() ? text.append(Component.translatable("goggles.atomworks.empty").withStyle(ChatFormatting.DARK_GRAY))
            : text.append(Services.FLUIDS.name(tank.fluid()).copy().withStyle(ChatFormatting.WHITE)).append(Component.literal(" " + tank.amount() + " mB").withStyle(ChatFormatting.GOLD)));
    }

    /** State and temperature, also shown on the generator of the middle column. */
    void addSummary(List<Component> tooltip) {
        GoggleText.header(tooltip, Component.translatable("goggles.atomworks.fusion_reactor"));
        GoggleText.line(tooltip, status());
        if (phase != Phase.COLD || heat > 0) {
            GoggleText.line(tooltip, "fusion_temperature", ChatFormatting.LIGHT_PURPLE, Math.round(visuals.temperature()));
        }
        if (phase == Phase.HEATING || phase == Phase.COLD && heat > 0) {
            GoggleText.progress(tooltip, heat);
        }
    }

    /** What the reactor does, or what it is waiting for. */
    MutableComponent status() {
        return switch (phase) {
            case BURNING -> isUnstable() ? text("unstable", ChatFormatting.RED) : text("burning", ChatFormatting.AQUA);
            case HEATING -> text("heating", ChatFormatting.LIGHT_PURPLE);
            case COOLDOWN -> text("cooldown", ChatFormatting.RED);
            case COLD -> {
                if (coolant().isEmpty()) {
                    yield text("needs_coolant", ChatFormatting.GOLD, Services.FLUIDS.name(ModFluids.get("liquid_helium")));
                }
                yield fuelled ? text("needs_rotation", ChatFormatting.GOLD, neededSpeed) : text("needs_fuel", ChatFormatting.GOLD);
            }
        };
    }

    private static MutableComponent text(String key, ChatFormatting style, Object... args) {
        return Component.translatable("goggles.atomworks.fusion_" + key, args).withStyle(style);
    }
}
