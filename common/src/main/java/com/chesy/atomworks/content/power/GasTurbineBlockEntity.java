package com.chesy.atomworks.content.power;

import com.chesy.atomworks.machine.GoggleText;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.recipe.RecipeInputs;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineTank;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Burns gas from the first tank and gives rotation at the back. Exhaust that does not fit into the second tank is vented. */
public class GasTurbineBlockEntity extends RecipeGeneratorBlockEntity {
    /** Ticks before a stopped turbine may start again, so a thin gas flow or a redstone clock does not shake the network. */
    private static final int RESTART_DELAY = 40;
    /** Degrees per tick. More would look like the blades turn backwards. */
    private static final float MAX_SPIN = 34;

    private boolean stopped;
    private int restartDelay;
    private float spool;
    private float previousSpool;
    private float angle;
    private float previousAngle;

    public GasTurbineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public MachineRecipeType recipeType() {
        return MachineRecipeType.TURBINE_FUEL;
    }

    @Override
    protected List<MachineTank> createTanks() {
        return List.of(inputTank(4000), outputTank(4000));
    }

    @Override
    protected MachineInventory createInventory() {
        return slots(0, 0, 0);
    }

    public Direction exhaustSide() {
        return getBlockState().getValue(GasTurbineBlock.HORIZONTAL_FACING).getOpposite();
    }

    @Override
    protected float defaultSpeed() {
        return convertToDirection(64, exhaustSide());
    }

    /** Pipes fit on every side except the intake and the exhaust. */
    @Override
    public List<MachineTank> getTanks(@Nullable Direction side) {
        return side != null && side.getAxis() == exhaustSide().getAxis() ? List.of() : super.getTanks(side);
    }

    @Override
    public void initialize() {
        super.initialize();
        if (!level.isClientSide) {
            updateSignal();
        }
    }

    void updateSignal() {
        boolean powered = level.hasNeighborSignal(worldPosition);
        if (powered != stopped) {
            stopped = powered;
            notifyUpdate();
        }
    }

    @Override
    protected boolean canWork(MachineRecipe recipe) {
        return !stopped && restartDelay == 0;
    }

    @Override
    protected void serverTick() {
        if (restartDelay > 0) {
            restartDelay--;
        }
        super.serverTick();
    }

    @Override
    protected void onRunningChanged(boolean running) {
        if (!running) {
            restartDelay = RESTART_DELAY;
        }
        level.setBlock(worldPosition, getBlockState().setValue(GasTurbineBlock.LIT, running), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void clientTick() {
        super.clientTick();
        previousSpool = spool;
        spool = Mth.lerp(running ? 0.05f : 0.035f, spool, running ? 1 : 0);
        float driven = Math.min(12, Math.abs(getSpeed()) * 0.15f);
        previousAngle = angle;
        angle += Math.max(spool * MAX_SPIN, driven) * direction();
        if (Math.abs(angle) > 360) {
            float turn = Math.copySign(360, angle);
            angle -= turn;
            previousAngle -= turn;
        }
        PowerEffects.tick(this);
    }

    /** Visual speed of the rotor from 0 to 1. */
    public float spool(float partialTicks) {
        return Mth.lerp(partialTicks, previousSpool, spool);
    }

    public float rotorAngle(float partialTicks) {
        return Mth.lerp(partialTicks, previousAngle, angle);
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).inflate(1);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putBoolean("Stopped", stopped);
        tag.putInt("RestartDelay", restartDelay);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        stopped = tag.getBoolean("Stopped");
        restartDelay = tag.getInt("RestartDelay");
    }

    @Override
    protected void addStatus(List<Component> tooltip) {
        if (stopped) {
            GoggleText.line(tooltip, "stopped_by_redstone", ChatFormatting.RED);
            return;
        }
        MachineTank fuel = tanks.get(0);
        for (MachineRecipe recipe : RecipeInputs.recipes(level, recipeType())) {
            if (!fuel.isEmpty() && !recipe.fluids().isEmpty() && recipe.fluids().get(0).test(fuel.fluid())) {
                int ticks = (int) ((long) fuel.amount() * recipe.duration() / recipe.fluids().get(0).amount());
                GoggleText.line(tooltip, "fuel_for", ChatFormatting.GRAY, Component.literal(StringUtil.formatTickDuration(ticks, 20)).withStyle(ChatFormatting.AQUA));
                return;
            }
        }
    }
}
