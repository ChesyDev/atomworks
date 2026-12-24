package com.chesy.atomworks.content.chemistry;

import com.chesy.atomworks.machine.MachineBlockEntity;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineTank;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Mixes up to three items and three fluids, with a catalyst that stays inside and heat from below. */
public class ChemicalReactorBlockEntity extends MachineBlockEntity {
    private static final int CAPACITY = 4000;
    private static final float FULL = 10000;
    private static final float DEGREES_PER_RPM = 0.18f;
    private static final float IDLE_SPIN = 0.35f;

    private final Mixture liquids = new Mixture(false);
    private final Mixture gases = new Mixture(true);
    private final LerpedFloat pressure = LerpedFloat.linear();
    private final LerpedFloat glow = LerpedFloat.linear();
    private HeatLevel heat = HeatLevel.NONE;
    private float spin;
    private float angle;
    private float previousAngle;

    public ChemicalReactorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public MachineRecipeType recipeType() {
        return MachineRecipeType.REACTING;
    }

    @Override
    protected List<MachineTank> createTanks() {
        return List.of(inputTank(CAPACITY), inputTank(CAPACITY), inputTank(CAPACITY), outputTank(CAPACITY), outputTank(CAPACITY));
    }

    @Override
    protected MachineInventory createInventory() {
        return slots(3, 1, 2);
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return super.createRenderBoundingBox().expandTowards(0, 1, 0);
    }

    @Override
    protected void clientTick() {
        super.clientTick();
        liquids.tick(tanks);
        gases.tick(tanks);
        HeatLevel now = heatBelow();
        if (now.isAtLeast(HeatLevel.FADING)) {
            heat = now;
        }
        glow.chase(now == HeatLevel.SEETHING ? 1 : now.isAtLeast(HeatLevel.FADING) ? 0.7 : 0, 0.05, LerpedFloat.Chaser.EXP);
        glow.tickChaser();
        pressure.chase(running ? 0.55 + 0.25 * progressFraction(0) + 0.2 * glow.getValue() : 0.15 * glow.getValue(), 0.1, LerpedFloat.Chaser.EXP);
        pressure.tickChaser();
        spin = Mth.lerp(0.1f, spin, getSpeed() * DEGREES_PER_RPM * (running ? 1 : IDLE_SPIN));
        previousAngle = angle;
        angle += spin;
        if (Math.abs(angle) > 360) {
            float turn = Math.copySign(360, angle);
            angle -= turn;
            previousAngle -= turn;
        }
        if (running) {
            ChemistryEffects.reactor(this);
        }
    }

    Mixture liquids() {
        return liquids;
    }

    Mixture gases() {
        return gases;
    }

    /** Height of the liquid from 0 to 1. Small amounts are easy to see, a bucket fills about a third. */
    public float liquidLevel(float partialTicks) {
        return Mth.sqrt(Mth.clamp(liquids.amount(partialTicks) / FULL, 0, 1));
    }

    public float agitatorAngle(float partialTicks) {
        return Mth.lerp(partialTicks, previousAngle, angle);
    }

    /** Needle of the gauge from 0 to 1. */
    public float pressure(float partialTicks) {
        return pressure.getValue(partialTicks);
    }

    /** Strength of the red heat below the vessel from 0 to 1. */
    public float glow(float partialTicks) {
        return glow.getValue(partialTicks);
    }

    /** True for the blue flame of a super heated burner. */
    public boolean superheated() {
        return heat == HeatLevel.SEETHING;
    }
}
