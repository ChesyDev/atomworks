package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.compat.Ships;
import com.chesy.atomworks.content.reaction.GasExposure;
import com.chesy.atomworks.content.reaction.GasClouds;
import com.chesy.atomworks.content.reaction.Blasts;
import com.chesy.atomworks.Constants;
import com.chesy.atomworks.content.nuclear.Radiation;
import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.fluid.FluidKind;
import com.chesy.atomworks.registry.ModSounds;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.BaseTorchBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;

/** What happens when a fluid gets out of a canister, a pipe or a tank. Call it on the server, amounts are in mB. */
public final class FluidRelease {
    public static final ResourceKey<DamageType> CORROSION = ResourceKey.create(Registries.DAMAGE_TYPE, Constants.id("corrosion"));

    private static final Set<String> BREATHABLE = Set.of("oxygen", "liquid_oxygen", "air", "liquid_air");
    private static final Set<String> LIGHT = Set.of("helium", "liquid_helium");
    private static final float FULL_DOSE = 250;
    private static final int HOT = 500;
    private static final int MAX_BLOCKS = 512;

    private FluidRelease() {
    }

    /** Applies the hazards and benefits of the fluid to everything in the area. Small amounts work too, only weaker. */
    public static void effects(ServerLevel level, AABB place, Fluid fluid, int amount) {
        AABB area = Ships.instance.toWorld(level, place);
        FluidDefinition definition = ChemicalFluid.definitionOf(fluid);
        List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, area, entity -> entity.isAlive() && !entity.isInvulnerable() && !entity.isSpectator());
        if (definition == null) {
            vanilla(level, area, fluid, entities);
            return;
        }
        float power = Mth.clamp(Mth.sqrt(amount / FULL_DOSE), 0.15F, 1);
        boolean explosive = definition.flammable() && (definition.isGas() || definition.kind() == FluidKind.CRYO);
        boolean burning = definition.flammable() && hasFlame(level, area, entities);
        DamageSource corrosion = definition.corrosive() ? Blasts.damage(level, CORROSION) : null;
        for (LivingEntity entity : entities) {
            breathe(entity, definition, power);
            if (burning || definition.temperature() > HOT || definition.hazards().contains("oxidizer") && entity.isOnFire()) {
                entity.igniteForSeconds(2 + 4 * power);
            }
            if (LIGHT.contains(definition.id())) {
                refresh(entity, MobEffects.SLOW_FALLING, 80 + (int) (120 * power));
            }
            if (HazmatArmor.isProtected(entity)) {
                continue;
            }
            if (definition.toxic()) {
                GasExposure.breathe(level, entity, power);
            }
            if (corrosion != null) {
                entity.hurt(corrosion, 1 + 2 * power);
            }
            if (definition.cryogenic()) {
                chill(entity, power);
            }
        }
        if (explosive && !burning) {
            GasClouds.add(level, area.getCenter(), fluid, amount);
        }
        if (definition.radioactive()) {
            Radiation.contaminate(level, BlockPos.containing(area.getCenter()), 0.3F + 1.7F * power, 600);
        }
        if (burning) {
            flash(level, area, power);
            if (explosive) {
                GasClouds.light(level, area);
            }
        } else if (definition.cryogenic()) {
            blocks(level, area, (pos, state) -> freeze(level, pos, state, power) || douse(level, pos, state));
        } else if (smothers(definition)) {
            blocks(level, area, (pos, state) -> douse(level, pos, state));
        }
    }

    /** Coloured cloud that is blown in a direction, without sound. */
    public static void puff(ServerLevel level, Vec3 pos, Vec3 direction, Fluid fluid, int amount) {
        GasParticleOptions particle = GasParticleOptions.of(fluid);
        RandomSource random = level.random;
        Vec3 way = direction.normalize();
        int count = Mth.clamp(Mth.ceil(amount / 40F), 1, 6);
        for (int i = 0; i < count; i++) {
            Vec3 speed = way.scale(0.12 + 0.2 * random.nextFloat()).add(random.triangle(0, 0.05), random.triangle(0, 0.05), random.triangle(0, 0.05));
            level.sendParticles(particle, pos.x, pos.y, pos.z, 0, speed.x, speed.y, speed.z, 1);
        }
    }

    public static void hiss(ServerLevel level, Vec3 pos, float volume) {
        level.playSound(null, pos.x, pos.y, pos.z, ModSounds.GAS_HISS.get(), SoundSource.BLOCKS, volume, 0.9F + level.random.nextFloat() * 0.2F);
    }

    private static void vanilla(ServerLevel level, AABB area, Fluid fluid, List<LivingEntity> entities) {
        if (fluid.is(FluidTags.WATER)) {
            entities.forEach(LivingEntity::clearFire);
            blocks(level, area, (pos, state) -> douse(level, pos, state));
        } else if (fluid.is(FluidTags.LAVA)) {
            entities.forEach(entity -> entity.igniteForSeconds(5));
        }
    }

    /** Oxygen and air fill the lungs, every other gas pushes them away. Nobody dies from that as long as there is air around. */
    private static void breathe(LivingEntity entity, FluidDefinition fluid, float power) {
        int air = switch (fluid.id()) {
            case "oxygen", "liquid_oxygen" -> 40 + (int) (260 * power);
            case "air", "liquid_air" -> 20 + (int) (80 * power);
            default -> smothers(fluid) || fluid.flammable() && fluid.isGas() ? -10 - (int) (50 * power) : 0;
        };
        if (air > 0) {
            entity.setAirSupply(Math.min(entity.getMaxAirSupply(), entity.getAirSupply() + air));
        } else if (air < 0 && entity.getAirSupply() > 0 && !entity.canBreatheUnderwater() && !entity.hasEffect(MobEffects.WATER_BREATHING) && !HazmatArmor.isProtected(entity)) {
            entity.setAirSupply(Math.max(0, entity.getAirSupply() + air));
        }
    }

    /** Harmless gases without oxygen, they put out fires. */
    private static boolean smothers(FluidDefinition fluid) {
        return (fluid.isGas() || fluid.kind() == FluidKind.CRYO) && !fluid.flammable() && !fluid.toxic() && !BREATHABLE.contains(fluid.id()) && !LIGHT.contains(fluid.id());
    }

    private static void chill(LivingEntity entity, float power) {
        if (entity.canFreeze()) {
            entity.clearFire();
            entity.setTicksFrozen(Math.min(entity.getTicksRequiredToFreeze() + 80, entity.getTicksFrozen() + 20 + (int) (100 * power)));
            refresh(entity, MobEffects.MOVEMENT_SLOWDOWN, 40 + (int) (80 * power));
        }
    }

    /** Waits until half of the time is over, constant restarts would keep poison from ticking. */
    private static void refresh(LivingEntity entity, Holder<MobEffect> effect, int duration) {
        MobEffectInstance current = entity.getEffect(effect);
        if (current == null || current.getDuration() < duration / 2) {
            entity.addEffect(new MobEffectInstance(effect, duration));
        }
    }

    /** Fire, lava, torches or somebody who burns. */
    public static boolean hasFlame(ServerLevel level, AABB area) {
        return hasFlame(level, area, level.getEntitiesOfClass(LivingEntity.class, area));
    }

    private static boolean hasFlame(ServerLevel level, AABB area, List<LivingEntity> entities) {
        return entities.stream().anyMatch(LivingEntity::isOnFire) || blocks(level, area.inflate(1), (pos, state) -> isFlame(state));
    }

    private static boolean isFlame(BlockState state) {
        return state.is(BlockTags.FIRE) || state.getFluidState().is(FluidTags.LAVA)
            || state.getBlock() instanceof BaseTorchBlock && !(state.getBlock() instanceof RedstoneTorchBlock)
            || (state.getBlock() instanceof CampfireBlock || state.getBlock() instanceof AbstractCandleBlock) && state.getValue(BlockStateProperties.LIT)
            || state.hasProperty(BlazeBurnerBlock.HEAT_LEVEL) && state.getValue(BlazeBurnerBlock.HEAT_LEVEL).isAtLeast(BlazeBurnerBlock.HeatLevel.FADING);
    }

    public static void flash(ServerLevel level, AABB area, float power) {
        Vec3 center = area.getCenter();
        level.sendParticles(ParticleTypes.FLAME, center.x, center.y, center.z, 4 + (int) (24 * power), area.getXsize() / 4, area.getYsize() / 4, area.getZsize() / 4, 0.03);
        if (level.random.nextFloat() < power) {
            level.playSound(null, center.x, center.y, center.z, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.3F + 0.5F * power, 0.8F + level.random.nextFloat() * 0.3F);
        }
        if (power > 0.6F && level.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK)) {
            BlockPos pos = BlockPos.containing(Mth.lerp(level.random.nextDouble(), area.minX, area.maxX), Mth.lerp(level.random.nextDouble(), area.minY, area.maxY),
                Mth.lerp(level.random.nextDouble(), area.minZ, area.maxZ));
            if (level.isEmptyBlock(pos) && BaseFireBlock.getState(level, pos).canSurvive(level, pos)) {
                level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
            }
        }
    }

    private static boolean freeze(ServerLevel level, BlockPos pos, BlockState state, float power) {
        if (state.is(Blocks.WATER) && state.getFluidState().isSource() && level.random.nextFloat() < power * 0.7F && level.isEmptyBlock(pos.above())) {
            level.setBlockAndUpdate(pos, Blocks.FROSTED_ICE.defaultBlockState());
            level.scheduleTick(pos, Blocks.FROSTED_ICE, Mth.nextInt(level.random, 200, 400));
        }
        return false;
    }

    private static boolean douse(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.is(BlockTags.FIRE)) {
            level.removeBlock(pos, false);
            level.levelEvent(1009, pos, 0);
        }
        return false;
    }

    /** Runs the action for the blocks of the area until one returns true. */
    private static boolean blocks(ServerLevel level, AABB area, BiPredicate<BlockPos, BlockState> action) {
        int left = MAX_BLOCKS;
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(area.minX, area.minY, area.minZ), BlockPos.containing(area.maxX, area.maxY, area.maxZ))) {
            if (left-- <= 0) {
                return false;
            }
            if (level.isLoaded(pos) && action.test(pos, level.getBlockState(pos))) {
                return true;
            }
        }
        return false;
    }
}
