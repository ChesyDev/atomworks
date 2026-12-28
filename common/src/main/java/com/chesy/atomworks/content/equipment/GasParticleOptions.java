package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.fluid.FluidKind;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** Soft cloud in the color of a fluid. Lift is the upward push per tick, heavy gases have a negative one. */
public record GasParticleOptions(int color, float size, float lift) implements ParticleOptions {
    private static final float AIR = 29;

    public static final Codec<GasParticleOptions> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.INT.fieldOf("color").forGetter(GasParticleOptions::color),
        Codec.FLOAT.optionalFieldOf("size", 1F).forGetter(GasParticleOptions::size),
        Codec.FLOAT.optionalFieldOf("lift", 0F).forGetter(GasParticleOptions::lift)
    ).apply(instance, GasParticleOptions::new));

    @SuppressWarnings("deprecation")
    public static final Deserializer<GasParticleOptions> DESERIALIZER = new Deserializer<>() {
        @Override
        public GasParticleOptions fromCommand(ParticleType<GasParticleOptions> type, StringReader reader) throws CommandSyntaxException {
            reader.expect(' ');
            int color = reader.readInt();
            reader.expect(' ');
            float size = reader.readFloat();
            reader.expect(' ');
            return new GasParticleOptions(color, size, reader.readFloat());
        }

        @Override
        public GasParticleOptions fromNetwork(ParticleType<GasParticleOptions> type, FriendlyByteBuf buffer) {
            return new GasParticleOptions(buffer.readInt(), buffer.readFloat(), buffer.readFloat());
        }
    };

    public static GasParticleOptions of(Fluid fluid) {
        FluidDefinition definition = ChemicalFluid.definitionOf(fluid);
        if (definition == null) {
            return new GasParticleOptions(fluid.isSame(Fluids.WATER) ? 0x3F76E4 : fluid.isSame(Fluids.LAVA) ? 0xF07A24 : 0xE4ECF2, 0.5F, -0.03F);
        }
        if (definition.kind() == FluidKind.CRYO) {
            return new GasParticleOptions(definition.color(), 1.3F, -0.004F);
        }
        if (!definition.isGas()) {
            return new GasParticleOptions(definition.color(), 0.5F, -0.03F);
        }
        float lightness = (float) (AIR - Formula.molarMass(definition.formula())) / AIR;
        return new GasParticleOptions(definition.color(), 1, Mth.clamp(lightness, -1, 1) * 0.004F);
    }

    @Override
    public ParticleType<?> getType() {
        return EquipmentContent.GAS_PARTICLE.get();
    }

    @Override
    public void writeToNetwork(FriendlyByteBuf buffer) {
        buffer.writeInt(color);
        buffer.writeFloat(size);
        buffer.writeFloat(lift);
    }

    @Override
    public String writeToString() {
        return BuiltInRegistries.PARTICLE_TYPE.getKey(getType()) + " " + color + " " + size + " " + lift;
    }
}
