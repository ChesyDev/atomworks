package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.config.ModConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The end of a reactor that stayed too hot: one explosion for all touching cores, fire and a contaminated area. */
final class Meltdown {
    static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Constants.id("meltdown"));
    private static final int MAX_CORES = 64;
    private static final float MAX_POWER = 6;
    private static final int CONTAMINATION_TICKS = 36000;

    private Meltdown() {
    }

    static void start(ServerLevel level, FissionCoreBlockEntity origin) {
        boolean destroy = ModConfig.meltdownDestroysBlocks && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        List<FissionCoreBlockEntity> cores = hotCores(level, origin);
        for (FissionCoreBlockEntity core : cores) {
            core.melt();
            if (destroy) {
                level.removeBlock(core.getBlockPos(), false);
            }
        }
        float power = Math.min(MAX_POWER, 3.5f + 0.3f * cores.size());
        level.explode(null, Radiation.damage(level, DAMAGE), null, Vec3.atCenterOf(origin.getBlockPos()), power, destroy, destroy ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
        scatterFallout(level, origin.getBlockPos(), power);
    }

    private static List<FissionCoreBlockEntity> hotCores(ServerLevel level, FissionCoreBlockEntity origin) {
        List<FissionCoreBlockEntity> found = new ArrayList<>(List.of(origin));
        Set<BlockPos> seen = new HashSet<>(Set.of(origin.getBlockPos()));
        for (int i = 0; i < found.size() && found.size() < MAX_CORES; i++) {
            for (Direction direction : Direction.values()) {
                BlockPos side = found.get(i).getBlockPos().relative(direction);
                if (seen.add(side) && level.isLoaded(side) && level.getBlockEntity(side) instanceof FissionCoreBlockEntity core && core.temperature() >= ReactorRules.HOT / 2) {
                    found.add(core);
                }
            }
        }
        return found;
    }

    private static void scatterFallout(ServerLevel level, BlockPos center, float power) {
        RandomSource random = level.random;
        Radiation.contaminate(level, center, 10, CONTAMINATION_TICKS);
        for (int i = 0; i < 4 + power; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            float distance = 3 + random.nextFloat() * power * 1.5f;
            BlockPos.MutableBlockPos spot = center.offset(Math.round(Mth.cos(angle) * distance), 2, Math.round(Mth.sin(angle) * distance)).mutable();
            for (int drop = 0; drop < 8 && level.isEmptyBlock(spot.below()); drop++) {
                spot.move(Direction.DOWN);
            }
            Radiation.contaminate(level, spot, 2 + random.nextFloat() * 2, CONTAMINATION_TICKS / 2 + random.nextInt(CONTAMINATION_TICKS / 2));
        }
    }
}
