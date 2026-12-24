package com.chesy.atomworks.content.power;

import com.chesy.atomworks.machine.GoggleText;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Small generator that needs open sky. The output changes in a few steps, so the network is only updated some times per day. */
public class SolarArrayBlockEntity extends GeneratingKineticBlockEntity {
    public static final int SPEED = 16;
    public static final int STEPS = 4;
    /** Stress units per step. */
    public static final int STEP_OUTPUT = 8;
    private static final int CHECK_INTERVAL = 40;
    private static final float MAX_TILT = 52;

    private final ShaftTakeover takeover = new ShaftTakeover();
    private int step;
    private float direction = 1;
    private boolean covered;
    private float tilt;
    private float previousTilt;
    /** Set by Ponder scenes, which have no sun of their own. */
    private float sceneSun = Float.NaN;

    public SolarArrayBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setLazyTickRate(CHECK_INTERVAL);
    }

    /** Position of the sun in degrees, zero at noon and positive in the west. */
    private float sun() {
        return isVirtual() && !Float.isNaN(sceneSun) ? sceneSun : Mth.wrapDegrees(level.getTimeOfDay(1) * 360);
    }

    /** Light on the panel from 0 to 1, highest at noon. Rain takes half of it, a thunderstorm half of the rest. */
    float sunlight() {
        if (covered) {
            return 0;
        }
        float height = Math.max(0, Mth.cos(sun() * Mth.DEG_TO_RAD));
        return height * (1 - 0.5f * level.getRainLevel(1)) * (1 - 0.5f * level.getThunderLevel(1));
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        covered = !isVirtual() && (!level.dimensionType().hasSkyLight() || !level.canSeeSky(worldPosition.above()));
        if (level.isClientSide) {
            return;
        }
        int next = Mth.clamp((int) (sunlight() * (STEPS + 1)), 0, STEPS);
        if (next != step) {
            step = next;
            updateGeneratedRotation();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!level.isClientSide) {
            if (takeover.isDue(this)) {
                updateGeneratedRotation();
            }
            return;
        }
        previousTilt = tilt;
        tilt += Mth.clamp(targetTilt() - tilt, -0.6f, 0.6f);
    }

    /** The panel follows the sun from east to west, lies flat in the dark and looks east again before the morning. */
    private float targetTilt() {
        float sun = sun();
        if (covered || sun > 110 || sun < -120) {
            return 0;
        }
        return Mth.clamp(sun, -MAX_TILT, MAX_TILT);
    }

    /** Angle of the panel around the north south axis in degrees, positive to the west. */
    public float tilt(float partialTicks) {
        return Mth.lerp(partialTicks, previousTilt, tilt);
    }

    public int step() {
        return step;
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

    @Override
    public float getGeneratedSpeed() {
        return step == 0 ? 0 : SPEED * direction;
    }

    @Override
    public float calculateAddedStressCapacity() {
        lastCapacityProvided = step * STEP_OUTPUT / (float) SPEED;
        return lastCapacityProvided;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.putInt("Step", step);
        tag.putFloat("Direction", direction);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        step = tag.getInt("Step");
        direction = tag.getFloat("Direction") < 0 ? -1 : 1;
        if (clientPacket && tag.contains("Sun")) {
            sceneSun = tag.getFloat("Sun");
        }
        super.read(tag, registries, clientPacket);
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).inflate(1);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.header(tooltip, getBlockState().getBlock().getName());
        if (covered) {
            GoggleText.line(tooltip, "solar_covered", ChatFormatting.RED);
        } else {
            GoggleText.line(tooltip, "solar_light", ChatFormatting.GRAY, Component.literal(Math.round(sunlight() * 100) + "%").withStyle(step == 0 ? ChatFormatting.DARK_GRAY : ChatFormatting.GOLD));
        }
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }
}
