package com.chesy.atomworks.content.fusion;

import com.chesy.atomworks.content.fusion.FusionControllerBlockEntity.Phase;
import net.minecraft.util.Mth;

/** Smooth values for the look of the plasma, only used on the client. */
public class FusionVisuals {
    private static final int COLLAPSE_TICKS = 26;

    private final Value power = new Value();
    private final Value white = new Value();
    private final Value flash = new Value();
    private final Value shake = new Value();
    private final Value collapse = new Value();
    private final Value temperature = new Value();
    private boolean ignited;
    private boolean collapsed;

    private static final class Value {
        private float now;
        private float before;

        void set(float value) {
            before = now;
            now = value;
        }

        float at(float partialTicks) {
            return Mth.lerp(partialTicks, before, now);
        }
    }

    void phaseChanged(Phase before, Phase now) {
        if (now == Phase.BURNING && before == Phase.HEATING) {
            flash.now = 1;
            ignited = true;
        } else if (before == Phase.BURNING && now != Phase.BURNING) {
            collapse.now = 1;
            collapsed = true;
        }
    }

    void tick(Phase phase, float heat, boolean unstable) {
        boolean collapsing = collapse.now > 0;
        float wanted = phase == Phase.HEATING ? 0.2f + 0.6f * heat : phase == Phase.BURNING || collapsing ? 1 : 0;
        power.set(collapsing ? 1 : Mth.approach(power.now, wanted, phase == Phase.COLD ? 0.02f : 0.04f));
        white.set(Mth.lerp(0.08f, white.now, phase == Phase.BURNING ? 1 : 0));
        shake.set(Mth.approach(shake.now, unstable || collapsing ? 1 : 0, 0.08f));
        temperature.set(Mth.lerp(0.06f, temperature.now, phase == Phase.BURNING ? FusionControllerBlockEntity.HOTTEST : phase == Phase.COOLDOWN ? 0 : heat * 100));
        float rest = Math.max(0, collapse.now - 1f / COLLAPSE_TICKS);
        flash.set(collapsing && rest == 0 ? 1 : flash.now < 0.02f ? 0 : flash.now * 0.86f);
        if (collapsing && rest == 0) {
            power.now = 0;
            shake.now = 0;
        }
        collapse.set(rest);
    }

    /** True once after the ignition. */
    boolean takeIgnition() {
        boolean result = ignited;
        ignited = false;
        return result;
    }

    /** True once after the plasma got lost. */
    boolean takeCollapse() {
        boolean result = collapsed;
        collapsed = false;
        return result;
    }

    /** Brightness of the plasma from 0 to 1. */
    public float power(float partialTicks) {
        return power.at(partialTicks);
    }

    /** Colour from 0, pink, to 1, white and cyan. */
    public float white(float partialTicks) {
        return white.at(partialTicks);
    }

    /** Starts at 1 with the ignition and after a collapse and fades out. */
    public float flash(float partialTicks) {
        return Math.max(0, flash.at(partialTicks));
    }

    /** How much the ring wobbles. */
    public float shake(float partialTicks) {
        return shake.at(partialTicks);
    }

    /** Runs from 1 to 0 while the plasma collapses. */
    public float collapse(float partialTicks) {
        return Math.max(0, collapse.at(partialTicks));
    }

    /** In million degrees. */
    public float temperature() {
        return temperature.now;
    }
}
