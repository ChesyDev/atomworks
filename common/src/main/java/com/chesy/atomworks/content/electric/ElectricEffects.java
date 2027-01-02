package com.chesy.atomworks.content.electric;

import com.chesy.atomworks.client.MachineSounds;
import com.chesy.atomworks.registry.ModSounds;
import net.minecraft.util.Mth;

/** Client only. */
final class ElectricEffects {
    private ElectricEffects() {
    }

    static void tick(GeneratorBlockEntity generator) {
        if (generator.output() > 0) {
            float speed = Math.abs(generator.getSpeed()) / 256;
            MachineSounds.loop(generator, ModSounds.ELECTROLYZER_HUM, 0.25f + 0.35f * speed, Mth.lerp(speed, 0.9f, 1.4f));
        }
    }
}
