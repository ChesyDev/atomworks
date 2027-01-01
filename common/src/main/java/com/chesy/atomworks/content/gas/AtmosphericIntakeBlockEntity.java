package com.chesy.atomworks.content.gas;

import com.chesy.atomworks.client.MachineSounds;
import com.chesy.atomworks.content.equipment.GasParticleOptions;
import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.machine.GoggleText;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.registry.ModSounds;
import com.chesy.atomworks.storage.MachineStorage;
import com.chesy.atomworks.storage.MachineTank;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.particle.AirParticleData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Takes in whatever is in front of the fan: the air of the dimension, water, or gas from a vent close by. */
public class AtmosphericIntakeBlockEntity extends KineticBlockEntity implements MachineStorage {
    /** Amount in mB per tick at 64 RPM. */
    public static final float RATE = 10;
    private static final int CAPACITY = 4000;
    private static final int VENT_REACH = 3;
    private static final int BATCH = 5;

    private final MachineTank tank = new MachineTank(CAPACITY, false, true, this::tankChanged);
    private final List<MachineTank> tanks = List.of(tank);
    private final ThrottledSync sync = new ThrottledSync();
    private Fluid product = Fluids.EMPTY;
    private boolean running;
    private float pending;
    private int batch;

    private final Spin fan = new Spin(0.12f);
    private float needle;
    private float previousNeedle;

    public AtmosphericIntakeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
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
        boolean works = produce();
        if (works != running) {
            running = works;
            sync.queue();
        }
        if (sync.tick()) {
            sendData();
        }
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (level == null || level.isClientSide) {
            return;
        }
        if (getSpeed() != 0) {
            IntakePressure.push(level, worldPosition, facing().getAxis(), getSpeed());
        }
        Fluid found = findProduct(level);
        if (found != product) {
            product = found;
            pending = 0;
            sync.queue();
        }
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        if (level != null && !level.isClientSide && Math.abs(previousSpeed) != Math.abs(getSpeed())) {
            IntakePressure.release(level, worldPosition, facing().getAxis());
        }
    }

    @Override
    public void destroy() {
        super.destroy();
        if (level != null && !level.isClientSide) {
            IntakePressure.release(level, worldPosition, facing().getAxis());
        }
    }

    private boolean produce() {
        if (getSpeed() == 0 || product == Fluids.EMPTY || tank.space() <= 0 || holdsOther()) {
            return false;
        }
        pending += rate();
        if (++batch >= BATCH) {
            batch = 0;
            int amount = (int) pending;
            tank.add(product, amount, false);
            pending -= amount;
        }
        return true;
    }

    private boolean holdsOther() {
        return !tank.isEmpty() && tank.fluid() != product;
    }

    /** Current rate in mB per tick. */
    public float rate() {
        return Math.abs(getSpeed()) * RATE / 64;
    }

    /** Vents count in line with the fan, or in the ground below that line because their gas rises. Empty means the front is blocked. */
    private Fluid findProduct(Level level) {
        Direction facing = facing();
        for (int distance = 1; distance <= VENT_REACH; distance++) {
            BlockPos pos = worldPosition.relative(facing, distance);
            if (!level.isLoaded(pos)) {
                break;
            }
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof GasVentBlock vent) {
                return vent.gas();
            }
            if (!isFree(level, pos, state)) {
                break;
            }
            if (level.getBlockState(pos.below()).getBlock() instanceof GasVentBlock vent) {
                return vent.gas();
            }
        }
        BlockPos front = worldPosition.relative(facing);
        BlockState state = level.getBlockState(front);
        FluidState fluid = state.getFluidState();
        if (fluid.isSourceOfType(Fluids.WATER)) {
            Holder<Biome> biome = level.getBiome(front);
            return biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_BEACH) ? ModFluids.get("seawater") : Fluids.WATER;
        }
        return fluid.isEmpty() && isFree(level, front, state) ? air(level) : Fluids.EMPTY;
    }

    private static boolean isFree(Level level, BlockPos pos, BlockState state) {
        return state.getCollisionShape(level, pos).isEmpty();
    }

    private static Fluid air(Level level) {
        if (level.dimension() == Level.END || level.dimensionType().effectsLocation().equals(BuiltinDimensionTypes.END_EFFECTS)) {
            return ModFluids.get("end_air");
        }
        return ModFluids.get(level.dimension() == Level.NETHER || level.dimensionType().ultraWarm() ? "nether_air" : "air");
    }

    private Direction facing() {
        return getBlockState().getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
    }

    private void clientTick() {
        fan.tick(getSpeed() * 0.3f);
        previousNeedle = needle;
        needle = Mth.lerp(0.1f, needle, tank.fill());
        if (running) {
            float power = Math.min(1, Math.abs(getSpeed()) / 128);
            MachineSounds.loop(this, ModSounds.TURBINE_LOOP, 0.15f + 0.2f * power, 0.6f + 0.6f * power);
            suckIn(level.random, power);
        }
    }

    /** Streaks of air, bubbles or coloured gas that fly into the fan. */
    private void suckIn(RandomSource random, float power) {
        if (random.nextFloat() > 0.35f + 0.65f * power) {
            return;
        }
        Vec3 forward = Vec3.atLowerCornerOf(facing().getNormal());
        Vec3 side = new Vec3(forward.z, 0, forward.x);
        Vec3 target = Vec3.atCenterOf(worldPosition).add(forward.scale(0.4)).add(side.scale(random.triangle(0, 0.25))).add(0, random.triangle(-0.06, 0.25), 0);
        Vec3 start = target.add(forward.scale(0.7 + random.nextFloat() * 1.3)).add(side.scale(random.triangle(0, 0.7))).add(0, random.triangle(0, 0.7), 0);
        Vec3 way = target.subtract(start);
        ParticleOptions particle = new AirParticleData(1.8f, 0.08f + 0.12f * power);
        if (product == Fluids.WATER || product == ModFluids.get("seawater")) {
            particle = ParticleTypes.BUBBLE;
        } else if (product instanceof ChemicalFluid && product != ModFluids.get("air") && random.nextInt(3) == 0) {
            particle = GasParticleOptions.of(product);
            way = way.scale(0.11);
        }
        level.addParticle(particle, start.x, start.y, start.z, way.x, way.y, way.z);
    }

    /** Turn of the fan in degrees. */
    public float fanAngle(float partialTicks) {
        return fan.angle(partialTicks);
    }

    /** Position of the gauge needle from 0 to 1. */
    public float gauge(float partialTicks) {
        return Mth.lerp(partialTicks, previousNeedle, needle);
    }

    public MachineTank tank() {
        return tank;
    }

    private void tankChanged() {
        sync.queue();
        if (level != null && !level.isClientSide) {
            setChanged();
        }
    }

    /** No pipes at the fan and at the shaft. */
    @Override
    public List<MachineTank> getTanks(@Nullable Direction side) {
        return side != null && side.getAxis() == facing().getAxis() ? List.of() : tanks;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("Tank", tank.save());
        if (clientPacket) {
            tag.putString("Product", BuiltInRegistries.FLUID.getKey(product).toString());
            tag.putBoolean("Running", running);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        tank.load(tag.getCompound("Tank"));
        if (clientPacket) {
            product = BuiltInRegistries.FLUID.get(ResourceLocation.parse(tag.getString("Product")));
            running = tag.getBoolean("Running");
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        if (product == Fluids.EMPTY) {
            GoggleText.line(tooltip, "intake_blocked", ChatFormatting.RED);
        } else {
            GoggleText.line(tooltip, "intake_product", ChatFormatting.GRAY, Services.FLUIDS.name(product).copy().withStyle(ChatFormatting.AQUA));
            GoggleText.line(tooltip, "intake_rate", ChatFormatting.GRAY, Component.literal(String.valueOf(Math.round(rate()))).withStyle(ChatFormatting.GOLD));
        }
        if (getSpeed() != 0) {
            GoggleText.line(tooltip, "intake_reach", ChatFormatting.GRAY, Component.literal(String.valueOf(IntakePressure.reach(getSpeed()))).withStyle(ChatFormatting.GOLD));
        }
        if (tank.isEmpty()) {
            GoggleText.line(tooltip, "empty", ChatFormatting.DARK_GRAY);
        } else {
            GoggleText.tank(tooltip, tank);
        }
        if (product != Fluids.EMPTY && holdsOther()) {
            GoggleText.line(tooltip, "intake_other", ChatFormatting.RED);
        }
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }
}
