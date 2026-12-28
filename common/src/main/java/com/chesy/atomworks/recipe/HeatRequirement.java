package com.chesy.atomworks.recipe;

import com.mojang.serialization.Codec;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

public enum HeatRequirement implements StringRepresentable {
    NONE(0xFFFFFF), HEATED(0xE8923C), SUPERHEATED(0x5C93E8);

    public static final Codec<HeatRequirement> CODEC = StringRepresentable.fromEnum(HeatRequirement::values);

    public final int color;

    HeatRequirement(int color) {
        this.color = color;
    }

    public boolean test(HeatLevel level) {
        return switch (this) {
            case NONE -> true;
            case HEATED -> level.isAtLeast(HeatLevel.FADING);
            case SUPERHEATED -> level == HeatLevel.SEETHING;
        };
    }

    public MutableComponent displayName() {
        return Component.translatable("heat.atomworks." + getSerializedName()).withStyle(style -> style.withColor(color));
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
