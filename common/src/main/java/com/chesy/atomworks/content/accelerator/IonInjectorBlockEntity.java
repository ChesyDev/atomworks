package com.chesy.atomworks.content.accelerator;

import com.chesy.atomworks.machine.MachineBlockEntity;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.recipe.RecipeInputs;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineTank;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Heart of the accelerator. It knows the ring, builds up the beam and fires the projectile at the target in the collision chamber. */
public class IonInjectorBlockEntity extends MachineBlockEntity {
    public static final int TANK = 2000;
    private static final int RESCAN_INTERVAL = 100;
    private static final int PAUSE_AFTER_COLLISION = 20;

    /** What is missing, in the order a player should fix it. With TOO_WEAK the beam runs but never gets strong enough. */
    public enum Problem {
        NO_TARGET, NO_PROJECTILE, WRONG_PAIR, NOT_ENOUGH, NO_TRAP, FULL, NO_ROTATION, TOO_WEAK, NONE;

        public String key() {
            return "beam_" + name().toLowerCase(Locale.ROOT);
        }
    }

    private BeamRing ring = BeamRing.NONE;
    private Problem missing = Problem.NO_TARGET;
    @Nullable
    private MachineRecipe recipe;
    private float energy;
    private int needed;
    private int ramp;
    private boolean stale = true;
    private int rescanIn;
    private int seenChanges = -1;
    private int seenChamber = -1;
    private int heliumIn;
    private int pause;

    private float glow;
    private float previousGlow;
    private double travel;
    private double previousTravel;
    private int pulseIn;
    @Nullable
    private BeamTrack track;

    public IonInjectorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public MachineRecipeType recipeType() {
        return MachineRecipeType.COLLISION;
    }

    @Override
    protected List<MachineTank> createTanks() {
        return List.of(inputTank(TANK));
    }

    @Override
    protected MachineInventory createInventory() {
        return slots(1, 0, 0);
    }

    /** Only projectiles, the target belongs into the collision chamber. */
    @Override
    protected boolean acceptsItem(MachineInventory.Role role, ItemStack stack) {
        return level == null || RecipeInputs.recipes(level, recipeType()).stream().anyMatch(candidate -> candidate.items().size() > 1 && candidate.items().get(1).test(stack));
    }

    @Override
    protected void contentsChanged() {
        stale = true;
        super.contentsChanged();
    }

    @Override
    protected void serverTick() {
        watchRing();
        CollisionChamberBlockEntity chamber = chamber();
        int revision = chamber == null ? -1 : chamber.revision();
        if (revision != seenChamber) {
            seenChamber = revision;
            stale = true;
        }
        if (stale) {
            stale = false;
            findRecipe(chamber);
        }
        boolean on = chamber != null && recipe != null && getSpeed() != 0;
        if (on != running) {
            running = on;
            sync();
        }
        BlockState state = getBlockState();
        if (state.getValue(IonInjectorBlock.LIT) != on) {
            level.setBlock(worldPosition, state.setValue(IonInjectorBlock.LIT, on), Block.UPDATE_ALL);
        }
        if (on) {
            accelerate(chamber);
        } else {
            energy = Math.max(0, energy - 1 - energy * 0.03f);
        }
    }

    private void sync() {
        super.contentsChanged();
    }

    private void watchRing() {
        int changes = RingChanges.count(level);
        if (changes == seenChanges && rescanIn-- > 0) {
            return;
        }
        seenChanges = changes;
        rescanIn = RESCAN_INTERVAL;
        stale = true;
        BeamRing next = BeamRing.scan(level, worldPosition);
        if (!next.isSame(ring)) {
            ring = next;
            sync();
        }
        CollisionChamberBlockEntity chamber = chamber();
        if (chamber != null) {
            chamber.link(worldPosition);
        }
    }

    /** Chamber of a complete ring, null without one. */
    @Nullable
    private CollisionChamberBlockEntity chamber() {
        BlockPos pos = ring.isClosed() ? ring.chamber() : null;
        return pos != null && level.isLoaded(pos) && level.getBlockEntity(pos) instanceof CollisionChamberBlockEntity chamber ? chamber : null;
    }

    private void findRecipe(@Nullable CollisionChamberBlockEntity chamber) {
        MachineRecipe best = null;
        ItemStack target = chamber == null ? ItemStack.EMPTY : chamber.inventory().getItem(CollisionChamberBlockEntity.TARGET);
        Problem next = target.isEmpty() ? Problem.NO_TARGET : inventory.isEmpty() && tanks.get(0).isEmpty() ? Problem.NO_PROJECTILE : Problem.WRONG_PAIR;
        for (MachineRecipe candidate : target.isEmpty() ? List.<MachineRecipe>of() : RecipeInputs.recipes(level, recipeType())) {
            if (next != Problem.NONE && !candidate.items().isEmpty() && candidate.items().get(0).test(target) && isProjectile(candidate)) {
                best = candidate;
                next = check(candidate, chamber);
            }
        }
        int energyNeeded = best == null ? 0 : best.energy();
        if (next != missing || energyNeeded != needed) {
            sync();
        }
        recipe = next == Problem.NONE ? best : null;
        missing = next;
        needed = energyNeeded;
        ramp = best == null ? 0 : best.duration();
    }

    private Problem check(MachineRecipe candidate, CollisionChamberBlockEntity chamber) {
        MachineInventory held = chamber.inventory();
        if (held.getItem(CollisionChamberBlockEntity.TARGET).getCount() < candidate.items().get(0).count() || !hasProjectile(candidate)) {
            return Problem.NOT_ENOUGH;
        }
        ItemStack trap = held.getItem(CollisionChamberBlockEntity.TRAP);
        if (candidate.container().isPresent() && !(candidate.container().get().test(trap) && trap.getCount() >= candidate.container().get().count())) {
            return Problem.NO_TRAP;
        }
        return chamber.hasRoom(candidate) ? Problem.NONE : Problem.FULL;
    }

    private static boolean firesItem(MachineRecipe candidate) {
        return candidate.items().size() > 1;
    }

    boolean isProjectile(MachineRecipe candidate) {
        return firesItem(candidate) ? candidate.items().get(1).test(inventory.getItem(0)) : candidate.fluids().isEmpty() || candidate.fluids().get(0).test(tanks.get(0).fluid());
    }

    private boolean hasProjectile(MachineRecipe candidate) {
        return firesItem(candidate) ? inventory.getItem(0).getCount() >= candidate.items().get(1).count()
            : candidate.fluids().isEmpty() || tanks.get(0).amount() >= candidate.fluids().get(0).amount();
    }

    private void accelerate(CollisionChamberBlockEntity chamber) {
        float strongest = strongest();
        energy = energy > strongest ? Math.max(strongest, energy - 1) : Math.min(strongest, energy + BeamEnergy.gain(strongest, ramp));
        chamber.onBeam(energyFraction());
        if (--heliumIn <= 0) {
            heliumIn = BeamEnergy.HELIUM_INTERVAL;
            for (BlockPos pos : ring.magnets()) {
                if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof SuperconductingMagnetBlockEntity magnet) {
                    magnet.boilOff(BeamEnergy.HELIUM_USE);
                }
            }
        }
        if (pause > 0) {
            pause--;
        } else if (energy >= recipe.energy()) {
            collide(chamber);
        }
    }

    private void collide(CollisionChamberBlockEntity chamber) {
        MachineRecipe fired = recipe;
        if (firesItem(fired)) {
            inventory.removeItem(0, fired.items().get(1).count());
        } else if (!fired.fluids().isEmpty()) {
            tanks.get(0).remove(fired.fluids().get(0).amount(), false);
        }
        chamber.collide(fired);
        energy = 0;
        pause = PAUSE_AFTER_COLLISION;
        stale = true;
        sync();
    }

    public BeamRing ring() {
        return ring;
    }

    /** Beam energy right now in MeV. */
    public float energy() {
        return energy;
    }

    /** Energy the current recipe needs, 0 without a recipe. */
    public int neededEnergy() {
        return needed;
    }

    /** Highest energy this ring reaches with the current speed and cooling. */
    public float strongest() {
        return ring.isClosed() ? BeamEnergy.strongest(getSpeed(), ring.length(), ring.coldMagnets()) : 0;
    }

    public float energyFraction() {
        return needed <= 0 ? 0 : Mth.clamp(energy / needed, 0, 1);
    }

    public Problem problem() {
        return missing != Problem.NONE ? missing : getSpeed() == 0 ? Problem.NO_ROTATION : strongest() < needed ? Problem.TOO_WEAK : Problem.NONE;
    }

    @Override
    public float progressFraction(float partialTicks) {
        return energyFraction();
    }

    /** The client counts the energy on its own between two updates. */
    @Override
    protected void clientTick() {
        previousGlow = glow;
        previousTravel = travel;
        if (running) {
            energy = Math.min(strongest(), energy + BeamEnergy.gain(strongest(), ramp));
        } else {
            energy = Math.max(0, energy - 1 - energy * 0.03f);
        }
        glow = Mth.approach(glow, running ? 0.35f + 0.65f * energyFraction() : 0, running ? 0.03f : 0.05f);
        if (glow > 0) {
            travel += BeamEnergy.bunchSpeed(energy) * (getSpeed() < 0 ? -1 : 1);
            BeamEffects.tick(this);
        }
    }

    /** True when it is time for the next pulse sound, a strong beam pulses faster. */
    boolean nextPulse() {
        if (--pulseIn > 0) {
            return false;
        }
        pulseIn = Math.round(Mth.lerp(energyFraction(), 44, 22));
        return true;
    }

    /** Brightness of the beam from 0 to 1. */
    public float glow(float partialTicks) {
        return Mth.lerp(partialTicks, previousGlow, glow);
    }

    /** Way of the first particle bunch in blocks since the beam started. */
    public double travel(float partialTicks) {
        return Mth.lerp(partialTicks, previousTravel, travel);
    }

    /** Points along the ring for the renderer, null as long as the ring is not complete. */
    @Nullable
    BeamTrack track() {
        if (track == null && ring.isClosed() && level != null) {
            track = new BeamTrack(ring, level);
        }
        return track;
    }

    BeamLight light(float partialTicks) {
        return new BeamLight(ring.size(), travel(partialTicks), getSpeed() < 0, glow(partialTicks));
    }

    AABB renderBounds() {
        return ring.size() == 0 ? new AABB(worldPosition) : ring.bounds();
    }

    private boolean isFree(@Nullable Direction side) {
        BlockState state = getBlockState();
        return side == null || side.getAxis() != IonInjectorBlock.beamAxis(state) && side != state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING).getOpposite();
    }

    @Override
    @Nullable
    public WorldlyContainer getItems(@Nullable Direction side) {
        return isFree(side) ? super.getItems(side) : null;
    }

    @Override
    public List<MachineTank> getTanks(@Nullable Direction side) {
        return isFree(side) ? super.getTanks(side) : List.of();
    }

    /** The whole ring is drawn from here. */
    @Override
    protected AABB createRenderBoundingBox() {
        return renderBounds().inflate(1);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putFloat("Energy", energy);
        if (clientPacket) {
            tag.put("Ring", ring.save());
            tag.putInt("Needed", needed);
            tag.putInt("Ramp", ramp);
            tag.putByte("Missing", (byte) missing.ordinal());
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        energy = tag.getFloat("Energy");
        if (clientPacket) {
            BeamRing next = BeamRing.load(worldPosition, tag.getCompound("Ring"));
            if (!next.isSame(ring)) {
                ring = next;
                track = null;
                invalidateRenderBoundingBox();
            }
            needed = tag.getInt("Needed");
            ramp = tag.getInt("Ramp");
            missing = Problem.values()[Math.floorMod(tag.getByte("Missing"), Problem.values().length)];
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        int top = tooltip.size() + 1;
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        List<Component> lines = new ArrayList<>();
        BeamGoggles.describe(lines, this);
        tooltip.addAll(Math.min(top, tooltip.size()), lines);
        return true;
    }
}
