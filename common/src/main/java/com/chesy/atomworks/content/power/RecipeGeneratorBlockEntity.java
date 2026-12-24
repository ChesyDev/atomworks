package com.chesy.atomworks.content.power;

import com.chesy.atomworks.machine.MachineBlockEntity;
import com.chesy.atomworks.recipe.MachineRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Machine that turns recipes into rotation. The energy of the recipe is the whole stress capacity, its speed the rotation speed,
 * and the duration counts real ticks. Output and speed are saved, so the network does not notice when a chunk is loaded again.
 * The generator follows the direction of a shaft that already turns.
 */
public abstract class RecipeGeneratorBlockEntity extends MachineBlockEntity {
    private final ShaftTakeover takeover = new ShaftTakeover();
    private float output;
    private float rpm;
    private float direction;

    protected RecipeGeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Speed for recipes that do not set one. The sign is the direction for a shaft that never turned before. */
    protected abstract float defaultSpeed();

    @Override
    protected boolean canWork(MachineRecipe recipe) {
        return hasRoom(recipe);
    }

    @Override
    protected float progressPerTick() {
        return 1;
    }

    @Override
    protected void serverTick() {
        super.serverTick();
        MachineRecipe recipe = running ? currentRecipe() : null;
        float newOutput = recipe == null ? 0 : recipe.energy();
        float newRpm = recipe == null ? 0 : recipe.speed() > 0 ? recipe.speed() : Math.abs(defaultSpeed());
        if (newOutput != output || newRpm != rpm) {
            output = newOutput;
            rpm = newRpm;
            updateGeneratedRotation();
        } else if (takeover.isDue(this)) {
            updateGeneratedRotation();
        }
    }

    @Override
    public void setSpeed(float speed) {
        super.setSpeed(speed);
        if (speed != 0) {
            direction = Math.signum(speed);
        }
    }

    @Override
    public void removeSource() {
        super.removeSource();
        reActivateSource = false;
    }

    /** Direction the shaft turns or turned last, 1 or minus 1. */
    protected float direction() {
        return direction == 0 ? Math.signum(defaultSpeed()) : direction;
    }

    @Override
    public float getGeneratedSpeed() {
        return rpm == 0 ? 0 : rpm * direction();
    }

    @Override
    public float calculateAddedStressCapacity() {
        lastCapacityProvided = rpm == 0 ? 0 : output / rpm;
        return lastCapacityProvided;
    }

    /** Stress capacity of the current recipe, zero when the generator stands still. */
    public float output() {
        return output;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.putFloat("Output", output);
        tag.putFloat("Rpm", rpm);
        tag.putFloat("Direction", direction);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        output = tag.getFloat("Output");
        rpm = tag.getFloat("Rpm");
        direction = tag.getFloat("Direction");
        super.read(tag, registries, clientPacket);
    }
}
