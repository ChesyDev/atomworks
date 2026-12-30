package com.chesy.atomworks.content.reaction;

import com.chesy.atomworks.config.ModConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Explosions of metals and gases. */
public final class Blasts {
    private Blasts() {
    }

    /** Blocks only break when the config and the game rule mobGriefing allow it. */
    public static void explode(ServerLevel level, Vec3 pos, float power) {
        level.explode(null, null, null, pos, power, false, ModConfig.explosionsBreakBlocks ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
    }

    public static DamageSource damage(ServerLevel level, ResourceKey<DamageType> type) {
        return level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolder(type).map(DamageSource::new).orElseGet(() -> level.damageSources().magic());
    }
}
