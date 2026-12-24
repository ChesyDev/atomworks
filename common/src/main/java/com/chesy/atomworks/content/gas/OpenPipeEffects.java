package com.chesy.atomworks.content.gas;

import com.chesy.atomworks.content.equipment.FluidRelease;
import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.fluid.FluidKind;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.registry.RegistryHandler;
import com.simibubi.create.api.effect.OpenPipeEffectHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What our fluids do when they leave an open pipe end. Create calls the handler every tick with one mB, the effects are shared with canisters. */
final class OpenPipeEffects {
    private static final int EFFECT_INTERVAL = 5;
    /** Contamination adds up, faster calls would make every leak deadly within seconds. */
    private static final int RADIOACTIVE_INTERVAL = 100;
    private static final int CLOUD_INTERVAL = 2;
    private static final int HISS_INTERVAL = 40;
    private static final int STRENGTH = 20;

    private OpenPipeEffects() {
    }

    static void register() {
        for (RegistryHandler<ChemicalFluid> handler : ModFluids.all()) {
            ChemicalFluid fluid = handler.get();
            if (isNoticeable(fluid.definition())) {
                OpenPipeEffectHandler.REGISTRY.register(fluid, (level, area, stack) -> apply(level, area, fluid));
            }
        }
    }

    /** Harmless liquids get no handler, because Create slows a pipe end down to one mB per tick as soon as it has one. */
    private static boolean isNoticeable(FluidDefinition definition) {
        return definition.isGas() || definition.kind() == FluidKind.CRYO || definition.kind() == FluidKind.MOLTEN || !definition.hazards().isEmpty();
    }

    /** The area is the block in front of the pipe and the one below it. Gas spreads to the blocks around it. */
    static void apply(Level level, AABB area, ChemicalFluid fluid) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        long time = level.getGameTime();
        FluidDefinition definition = fluid.definition();
        boolean cloud = definition.isGas() || definition.kind() == FluidKind.CRYO;
        if (time % (definition.radioactive() ? RADIOACTIVE_INTERVAL : EFFECT_INTERVAL) == 0) {
            FluidRelease.effects(server, cloud ? area.inflate(1) : area, fluid, STRENGTH);
        }
        if (!cloud) {
            return;
        }
        Vec3 end = new Vec3(area.getCenter().x, area.maxY - 0.5, area.getCenter().z);
        if (time % CLOUD_INTERVAL == 0) {
            FluidRelease.puff(server, end, Vec3.ZERO, fluid, STRENGTH);
        }
        if (time % HISS_INTERVAL == 0) {
            FluidRelease.hiss(server, end, 0.25f);
        }
    }
}
