package com.chesy.atomworks.content.fusion;

import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.infrastructure.config.AllConfigs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Generator on top of the middle column. The controller tells it how much stress capacity the plasma gives. */
public class FusionOutputBlockEntity extends GeneratingKineticBlockEntity {
    private static final int SPEED = 256;
    /** Ticks until the generator takes over a shaft that lost its faster source, by then a gearshift has settled. */
    private static final int TAKEOVER = 4;
    private static final float WHEEL_RATIO = 0.35f;

    private float output;
    private float direction = 1;
    private int waiting;
    private float wheelSpeed;
    private float wheel;
    private float previousWheel;

    public FusionOutputBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public boolean isValidBlockState(BlockState state) {
        return super.isValidBlockState(state) && FusionCoilBlock.isOutput(state);
    }

    void drive(float stress) {
        if (stress != output) {
            output = stress;
            updateGeneratedRotation();
        }
    }

    public float output() {
        return output;
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide) {
            previousWheel = wheel;
            wheelSpeed = Mth.lerp(0.04f, wheelSpeed, convertToAngular(getSpeed()) * WHEEL_RATIO);
            wheel += wheelSpeed;
        } else if (output > 0 && Math.abs(getTheoreticalSpeed()) < Math.abs(getGeneratedSpeed())) {
            if (++waiting % TAKEOVER == 0) {
                updateGeneratedRotation();
            }
        } else {
            waiting = 0;
        }
    }

    /** Angle of the generator wheel in degrees. It is heavy, so it needs a while to follow the shaft. */
    public float wheelAngle(float partialTicks) {
        return Mth.lerp(partialTicks, previousWheel, wheel);
    }

    /** Follows the direction of a shaft that already turns. */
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

    @Override
    public float getGeneratedSpeed() {
        return output == 0 ? 0 : direction * Math.min(SPEED, AllConfigs.server().kinetics.maxRotationSpeed.get());
    }

    @Override
    public float calculateAddedStressCapacity() {
        lastCapacityProvided = output == 0 ? 0 : output / Math.abs(getGeneratedSpeed());
        return lastCapacityProvided;
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).inflate(1);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.putFloat("Output", output);
        tag.putFloat("Direction", direction);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        output = tag.getFloat("Output");
        direction = tag.contains("Direction") ? tag.getFloat("Direction") : 1;
        super.read(tag, registries, clientPacket);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        FusionControllerBlockEntity controller = FusionPart.controller(level, worldPosition, getBlockState());
        if (controller != null) {
            controller.addSummary(tooltip);
        }
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }
}
