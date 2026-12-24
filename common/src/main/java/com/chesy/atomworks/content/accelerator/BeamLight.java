package com.chesy.atomworks.content.accelerator;

import net.minecraft.util.Mth;

/** Brightness and colour of the beam along the ring at one moment. Cyan and magenta bunches take turns, each pulls a fading tail. */
final class BeamLight {
    private static final float[] CYAN = {0.10f, 0.80f, 1};
    private static final float[] DEEP_CYAN = {0.05f, 0.25f, 1};
    private static final float[] MAGENTA = {1, 0.16f, 0.80f};
    private static final float[] DEEP_MAGENTA = {0.45f, 0.06f, 1};
    private static final float BLOCKS_PER_PAIR = 13;
    private static final float FRONT = 0.6f;

    final float level;
    final int bunches;
    final float spacing;
    private final float length;
    private final float tail;
    private final float travel;
    private final boolean backwards;

    float red;
    float green;
    float blue;
    /** White centre of a bunch, 0 to 1. */
    float core;

    BeamLight(int length, double travel, boolean backwards, float level) {
        this.length = length;
        this.level = level;
        this.backwards = backwards;
        this.travel = (float) Mth.positiveModulo(travel, length);
        bunches = 2 * Math.max(1, Math.round(length / BLOCKS_PER_PAIR));
        spacing = this.length / bunches;
        tail = spacing * (0.45f + 0.5f * level);
    }

    /** Place of a bunch on the ring in blocks. */
    float position(int bunch) {
        return Mth.positiveModulo(backwards ? travel + bunch * spacing : travel - bunch * spacing, length);
    }

    static float[] color(int bunch) {
        return (bunch & 1) == 0 ? CYAN : MAGENTA;
    }

    /** Fills the colour fields for a place on the ring. */
    void at(float place) {
        float behind = Mth.positiveModulo(backwards ? place - travel : travel - place, length);
        int bunch = Math.min(bunches - 1, (int) (behind / spacing));
        behind -= bunch * spacing;
        float t = behind / tail;
        float fade = Math.max(0, 1 - t);
        fade = fade * (0.3f + 0.7f * fade);
        float lead = Math.max(0, 1 - (spacing - behind) / FRONT);
        lead *= lead;
        float[] near = color(bunch);
        float[] far = (bunch & 1) == 0 ? DEEP_CYAN : DEEP_MAGENTA;
        float[] next = color(bunch + 1);
        float mix = Math.min(1, t * 1.3f);
        float strength = 0.35f + 0.65f * level;
        red = (Mth.lerp(mix, near[0], far[0]) * fade + next[0] * lead + 0.063f) * strength;
        green = (Mth.lerp(mix, near[1], far[1]) * fade + next[1] * lead + 0.025f) * strength;
        blue = (Mth.lerp(mix, near[2], far[2]) * fade + next[2] * lead + 0.108f) * strength;
        float front = (spacing - behind) / 0.25f;
        core = Math.min(1, (float) (Math.exp(-behind * behind / 0.49f) + Math.exp(-front * front))) * (0.5f + 0.5f * level);
    }
}
