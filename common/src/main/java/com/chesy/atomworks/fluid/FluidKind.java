package com.chesy.atomworks.fluid;

import java.util.Locale;

public enum FluidKind {
    GAS, LIQUID, CRYO, MOLTEN, METAL, SLURRY;

    public String texture(boolean flowing) {
        return "fluid/" + name().toLowerCase(Locale.ROOT) + (flowing ? "_flow" : "_still");
    }
}
