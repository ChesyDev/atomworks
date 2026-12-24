package com.chesy.atomworks.content.heat;

import com.chesy.atomworks.client.MachineSounds;
import com.chesy.atomworks.machine.HorizontalMachineBlock;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.registry.ModSounds;
import com.chesy.atomworks.storage.MachineInventory;
import com.chesy.atomworks.storage.MachineTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class ArcFurnaceBlockEntity extends GlowingMachineBlockEntity {
    /** Places of the three electrodes in pixels from the middle, for a furnace that faces north. */
    static final float[][] ELECTRODES = {{0, -2.5f}, {-2.75f, 1.75f}, {2.75f, 1.75f}};
    private static final float LIFT_SPEED = 0.06f;
    private static final float POUR_SPEED = 0.08f;

    private float lowered;
    private float previousLowered;
    private float melt;
    private float previousMelt;

    public ArcFurnaceBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 0.025f, 0.01f);
    }

    @Override
    public MachineRecipeType recipeType() {
        return MachineRecipeType.ARC_SMELTING;
    }

    @Override
    protected List<MachineTank> createTanks() {
        return List.of(inputTank(4000));
    }

    @Override
    protected MachineInventory createInventory() {
        return slots(4, 0, 2);
    }

    @Override
    protected void clientTick() {
        super.clientTick();
        previousLowered = lowered;
        lowered = Mth.approach(lowered, running ? 1 : 0, LIFT_SPEED);
        previousMelt = melt;
        float full = running ? 0.25f + 0.75f * Math.min(1, progressFraction(0) * 1.4f) : 0;
        melt = Mth.approach(melt, full, POUR_SPEED);
        if (running) {
            MachineSounds.loop(this, ModSounds.ARC_CRACKLE, 0.25f + 0.3f * lowered, 0.92f + Math.min(0.2f, Math.abs(getSpeed()) / 1280));
            if (lowered == 1) {
                emitParticles(level.random);
            }
        }
    }

    private void emitParticles(RandomSource random) {
        double x = worldPosition.getX() + 0.5;
        double y = worldPosition.getY() + 0.8;
        double z = worldPosition.getZ() + 0.5;
        if (random.nextInt(3) == 0) {
            float[] place = ELECTRODES[random.nextInt(ELECTRODES.length)];
            double turn = Math.toRadians(getBlockState().getValue(HorizontalMachineBlock.HORIZONTAL_FACING).toYRot() - 180);
            double sparkX = (place[0] * Math.cos(turn) - place[1] * Math.sin(turn)) / 16;
            double sparkZ = (place[0] * Math.sin(turn) + place[1] * Math.cos(turn)) / 16;
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, x + sparkX, y, z + sparkZ, random.nextGaussian() * 0.35, 0.2 + random.nextFloat() * 0.5, random.nextGaussian() * 0.35);
        }
        if (random.nextInt(6) == 0) {
            level.addParticle(ParticleTypes.SMOKE, x + (random.nextFloat() - 0.5) * 0.5, y, z + (random.nextFloat() - 0.5) * 0.5, 0, 0.04, 0);
        }
        if (random.nextInt(50) == 0) {
            level.addParticle(ParticleTypes.LAVA, x, y - 0.15, z, 0, 0, 0);
        }
    }

    /** Zero when the electrodes are up, one when they are down. */
    public float lowered(float partialTicks) {
        float value = Mth.lerp(partialTicks, previousLowered, lowered);
        return value * value * (3 - 2 * value);
    }

    /** Fill level of the crucible, it starts low and is full before the batch is done. */
    public float melt(float partialTicks) {
        return Mth.lerp(partialTicks, previousMelt, melt);
    }
}
