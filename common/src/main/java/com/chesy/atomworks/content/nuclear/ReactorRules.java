package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.recipe.MachineRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * The numbers of the fission reactor. A flux of 1 is full power, temperatures are in degrees Celsius and heat is counted in boiler heat levels.
 * Everything is calculated in steps of one second.
 */
final class ReactorRules {
    static final float AMBIENT = 20;
    static final float HOT = 800;
    static final float ALARM = 1000;
    static final float MELTING = 1200;
    static final float MAX_FLUX = 2;
    /** Water used up for one level of heat. */
    static final int WATER_PER_HEAT = 20;

    private static final float PER_CORE = 0.2f;
    private static final float PER_MODERATOR = 0.08f;
    private static final float AIR_COOLING = 0.002f;
    private static final float BOILER_COOLING = 0.012f;
    private static final float WATER_COOLING = 0.02f;
    private static final float SALT_COOLING = 0.01f;
    private static final float COOLANT_START = 500;
    private static final float DEGREES_PER_HEAT = 4.5f;
    /** A cold core reacts faster, so it starts within seconds while a meltdown still leaves time to act. */
    private static final float COLD_BOOST = 2.5f;
    private static final float WARM = 300;

    /** What the six blocks around a core add. The rod factor is 1 without control rods and 0 with a rod that is all the way in. */
    record Surroundings(float cores, float moderators, float rods) {
        static Surroundings of(Level level, BlockPos pos) {
            float cores = 0, moderators = 0, rods = 1;
            for (Direction direction : Direction.values()) {
                BlockPos side = pos.relative(direction);
                if (!level.isLoaded(side)) {
                    continue;
                }
                if (level.getBlockState(side).is(NuclearContent.MODERATORS)) {
                    moderators += PER_MODERATOR;
                    continue;
                }
                BlockEntity entity = level.getBlockEntity(side);
                if (entity instanceof FissionCoreBlockEntity core) {
                    cores += PER_CORE * core.flux();
                } else if (entity instanceof ControlRodDriveBlockEntity drive) {
                    rods *= 1 - drive.depth();
                }
            }
            return new Surroundings(cores, moderators, rods);
        }

        /** An empty core only gets what its neighbours send. */
        float flux(float fuel) {
            return Mth.clamp((fuel > 0 ? fuel + moderators + cores : cores) * rods, 0, MAX_FLUX);
        }
    }

    private ReactorRules() {
    }

    /** Flux of a single core without neighbours. Hot fuel is also more reactive, recipes can set their own percentage as speed. */
    static float fuelFlux(MachineRecipe fuel) {
        return fuel.speed() > 0 ? fuel.speed() / 100f : 0.05f + 0.05f * fuel.energy();
    }

    /** The reaction dies faster than it grows. */
    static float nextFlux(float flux, float target) {
        float next = Mth.lerp(target < flux ? 0.5f : 0.25f, flux, target);
        return Math.abs(target - next) < 0.003f ? target : next;
    }

    static float coolantLoss(float temperature, boolean water) {
        return (water ? WATER_COOLING : SALT_COOLING) * Math.max(0, temperature - COOLANT_START);
    }

    /** The boiler share is the part of the offered heat that the boiler really takes. */
    static float nextTemperature(float temperature, float heat, float boilerShare, float coolantLoss) {
        float loss = AIR_COOLING * (temperature - AMBIENT) + BOILER_COOLING * boilerShare * Math.max(0, temperature - 100) + coolantLoss;
        float next = temperature + (heat - loss) * DEGREES_PER_HEAT * (temperature < WARM ? COLD_BOOST : 1);
        return Math.abs(next - AMBIENT) < 0.5f && heat == 0 ? AMBIENT : Math.max(AMBIENT, next);
    }
}
