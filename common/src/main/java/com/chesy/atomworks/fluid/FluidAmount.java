package com.chesy.atomworks.fluid;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** Amount of a fluid in mB. */
public record FluidAmount(Fluid fluid, int amount) {
    public static final FluidAmount EMPTY = new FluidAmount(Fluids.EMPTY, 0);

    public static final Codec<FluidAmount> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        BuiltInRegistries.FLUID.byNameCodec().fieldOf("id").forGetter(FluidAmount::fluid),
        Codec.intRange(1, Integer.MAX_VALUE).fieldOf("amount").forGetter(FluidAmount::amount)
    ).apply(instance, FluidAmount::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, FluidAmount> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.registry(Registries.FLUID), FluidAmount::fluid,
        ByteBufCodecs.VAR_INT, FluidAmount::amount,
        FluidAmount::new);

    public boolean isEmpty() {
        return amount <= 0 || fluid == Fluids.EMPTY;
    }
}
