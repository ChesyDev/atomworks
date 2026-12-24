package com.chesy.atomworks.content.gas;

import com.chesy.atomworks.content.equipment.GasParticleOptions;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;

/** Crack in the ground that never runs dry. An atmospheric intake in front of it collects the gas. */
public class GasVentBlock extends Block {
    private static final int CLOUDS = 5;

    private final String gas;
    private final boolean hot;

    public GasVentBlock(Properties properties, String gas, boolean hot) {
        super(properties);
        this.gas = gas;
        this.hot = hot;
    }

    public Fluid gas() {
        return ModFluids.get(gas);
    }

    /** Runs at random moments, more often close to the player. Every call draws a whole plume, so it also looks alive from far away. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        BlockPos above = pos.above();
        BlockState cover = level.getBlockState(above);
        if (cover.isCollisionShapeFullBlock(level, above)) {
            return;
        }
        boolean underWater = cover.getFluidState().is(FluidTags.WATER);
        ParticleOptions cloud = underWater ? ParticleTypes.BUBBLE_COLUMN_UP : GasParticleOptions.of(gas());
        for (int i = 0; i < CLOUDS; i++) {
            float height = i * 0.28f;
            particle(level, pos, random, cloud, 0.25f + height * 0.15f, 1 + height, 0.03f + random.nextFloat() * 0.05f);
        }
        if (hot) {
            particle(level, pos, random, ParticleTypes.SMALL_FLAME, 0.2f, 1.05f, 0.01f);
            particle(level, pos, random, ParticleTypes.SMOKE, 0.2f, 1.1f, 0.02f);
            if (random.nextInt(4) == 0) {
                particle(level, pos, random, ParticleTypes.LAVA, 0.15f, 1.05f, 0);
                sound(level, pos, SoundEvents.LAVA_POP, 0.25f, 0.9f + random.nextFloat() * 0.3f);
            }
        } else {
            particle(level, pos, random, ParticleTypes.BUBBLE_POP, 0.2f, 1.02f, 0);
            if (random.nextInt(3) == 0) {
                sound(level, pos, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 0.2f, 0.4f + random.nextFloat() * 0.3f);
            }
        }
        if (random.nextInt(12) == 0) {
            sound(level, pos, ModSounds.GAS_HISS.get(), 0.12f, 0.6f + random.nextFloat() * 0.2f);
        }
    }

    private static void particle(Level level, BlockPos pos, RandomSource random, ParticleOptions particle, float spread, float height, float speed) {
        level.addParticle(particle, pos.getX() + 0.5 + random.triangle(0, spread), pos.getY() + height, pos.getZ() + 0.5 + random.triangle(0, spread),
            random.triangle(0, 0.008), speed, random.triangle(0, 0.008));
    }

    private static void sound(Level level, BlockPos pos, SoundEvent sound, float volume, float pitch) {
        level.playLocalSound(pos, sound, SoundSource.BLOCKS, volume, pitch, false);
    }
}
