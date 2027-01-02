package com.chesy.atomworks.compat.sable;

import com.chesy.atomworks.client.MachineSounds;
import com.chesy.atomworks.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Sound and smoke of a running engine, client only. */
final class EngineEffects {
    private static final double RANGE = 64;

    private EngineEffects() {
    }

    static void tick(EngineBlockEntity engine) {
        float flame = engine.flame(1);
        if (flame < 0.05f) {
            return;
        }
        MachineSounds.loop(engine, ModSounds.TURBINE_LOOP, 0.4f + 0.6f * flame, 0.5f + 0.2f * flame, RANGE);
        RandomSource random = engine.getLevel().random;
        Vec3 out = Vec3.atLowerCornerOf(engine.nozzle().getNormal());
        Vec3 pos = Vec3.atCenterOf(engine.getBlockPos()).add(out.scale(0.8 + 1.6 * flame))
            .add(random.nextDouble() * 0.4 - 0.2, random.nextDouble() * 0.4 - 0.2, random.nextDouble() * 0.4 - 0.2);
        boolean nuclear = engine instanceof NuclearEngineBlockEntity;
        if (random.nextFloat() < flame) {
            Vec3 speed = out.scale(0.35 + 0.35 * flame);
            engine.getLevel().addParticle(nuclear ? ParticleTypes.CLOUD : ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.x, pos.y, pos.z, speed.x, speed.y, speed.z);
        }
    }
}
