package com.chesy.atomworks.content.gas;

import com.chesy.atomworks.client.MachineSounds;
import com.chesy.atomworks.content.equipment.GasParticleOptions;
import com.chesy.atomworks.machine.GoggleText;
import com.chesy.atomworks.machine.MachineBlockEntity;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.registry.ModSounds;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineTank;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Turns gas into cold liquid. The pistons follow the shaft, frost grows on the cold head while it works. */
public class CryocoolerBlockEntity extends MachineBlockEntity {
    private static final int CAPACITY = 4000;
    /** Degrees per tick at 1 RPM, half a piston cycle per turn of the shaft. */
    private static final float GEAR = 0.15f;
    private static final GasParticleOptions MIST = new GasParticleOptions(0xE4F3FC, 0.5f, -0.0025f);

    private float phase;
    private float previousPhase;
    private float chill;
    private float previousChill;

    public CryocoolerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public MachineRecipeType recipeType() {
        return MachineRecipeType.LIQUEFACTION;
    }

    @Override
    protected List<MachineTank> createTanks() {
        return List.of(inputTank(CAPACITY), outputTank(CAPACITY));
    }

    @Override
    protected MachineInventory createInventory() {
        return slots(0, 0, 0);
    }

    @Override
    protected void clientTick() {
        super.clientTick();
        previousPhase = phase;
        previousChill = chill;
        phase += getSpeed() * GEAR;
        if (Math.abs(phase) > 3600) {
            float turns = Math.round(phase / 360) * 360f;
            phase -= turns;
            previousPhase -= turns;
        }
        chill = Mth.approach(chill, running ? 1 : 0, running ? 0.012f : 0.005f);
        if (running) {
            MachineSounds.loop(this, ModSounds.CRYO_PUMP, 0.45f, Math.abs(getSpeed()) * 0.02f);
        }
        if (chill > 0.1f) {
            coldAir(level.random);
        }
    }

    /** Snowflakes that fall from the cold head and mist that rolls down from it. */
    private void coldAir(RandomSource random) {
        if (random.nextFloat() > chill * 0.45f) {
            return;
        }
        Vec3 head = Vec3.atCenterOf(worldPosition).add(Vec3.atLowerCornerOf(getBlockState().getValue(HorizontalKineticBlock.HORIZONTAL_FACING).getNormal()).scale(0.22));
        float turn = random.nextFloat() * Mth.TWO_PI;
        Vec3 out = new Vec3(Mth.cos(turn), 0, Mth.sin(turn));
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.SNOWFLAKE, head.x + out.x * 0.24, head.y + 0.25 + random.nextFloat() * 0.2, head.z + out.z * 0.24, out.x * 0.02, 0.02, out.z * 0.02);
        } else {
            level.addParticle(MIST, head.x + out.x * 0.22, head.y + 0.05 + random.nextFloat() * 0.15, head.z + out.z * 0.22, out.x * 0.015, -0.01, out.z * 0.015);
        }
    }

    /** Piston position from minus one to one. */
    public float stroke(float partialTicks) {
        return Mth.sin((float) Math.toRadians(Mth.lerp(partialTicks, previousPhase, phase)));
    }

    /** How much frost is on the cold head, from 0 to 1. */
    public float chill(float partialTicks) {
        return Mth.lerp(partialTicks, previousChill, chill);
    }

    @Override
    protected void addStatus(List<Component> tooltip) {
        super.addStatus(tooltip);
        MachineRecipe recipe = Hints.recipeFor(level, recipeType(), tanks.get(0).fluid());
        if (recipe == null) {
            return;
        }
        Hints.speed(tooltip, recipe, getSpeed());
        if (!hasRoom(recipe)) {
            GoggleText.line(tooltip, "hint_output", ChatFormatting.GOLD);
        }
    }
}
