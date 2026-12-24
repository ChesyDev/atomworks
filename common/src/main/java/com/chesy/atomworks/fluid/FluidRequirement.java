package com.chesy.atomworks.fluid;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;

import java.util.List;
import java.util.Optional;

/** Fluid input of a recipe, a single fluid or a tag, amount in mB. */
public record FluidRequirement(Either<Fluid, TagKey<Fluid>> match, int amount) {
    private record Raw(Optional<Fluid> fluid, Optional<TagKey<Fluid>> tag, int amount) {
    }

    public static final Codec<FluidRequirement> CODEC = RecordCodecBuilder.<Raw>create(instance -> instance.group(
        BuiltInRegistries.FLUID.byNameCodec().optionalFieldOf("fluid").forGetter(Raw::fluid),
        TagKey.codec(Registries.FLUID).optionalFieldOf("fluid_tag").forGetter(Raw::tag),
        Codec.intRange(1, Integer.MAX_VALUE).fieldOf("amount").forGetter(Raw::amount)
    ).apply(instance, Raw::new)).comapFlatMap(FluidRequirement::fromRaw, FluidRequirement::toRaw);

    public static final StreamCodec<RegistryFriendlyByteBuf, FluidRequirement> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.either(ByteBufCodecs.registry(Registries.FLUID),
            net.minecraft.resources.ResourceLocation.STREAM_CODEC.map(id -> TagKey.create(Registries.FLUID, id), TagKey::location)), FluidRequirement::match,
        ByteBufCodecs.VAR_INT, FluidRequirement::amount,
        FluidRequirement::new);

    private static DataResult<FluidRequirement> fromRaw(Raw raw) {
        if (raw.fluid.isPresent() == raw.tag.isPresent()) {
            return DataResult.error(() -> "Set either fluid or fluid_tag");
        }
        Either<Fluid, TagKey<Fluid>> match = raw.fluid.<Either<Fluid, TagKey<Fluid>>>map(Either::left).orElseGet(() -> Either.right(raw.tag.get()));
        return DataResult.success(new FluidRequirement(match, raw.amount));
    }

    private Raw toRaw() {
        return new Raw(match.left(), match.right(), amount);
    }

    public boolean test(Fluid fluid) {
        return match.map(single -> single == fluid, fluid::is);
    }

    public List<Fluid> options() {
        return match.map(List::of, tag -> {
            List<Fluid> fluids = new java.util.ArrayList<>();
            for (Holder<Fluid> holder : BuiltInRegistries.FLUID.getTagOrEmpty(tag)) {
                if (holder.value().isSource(holder.value().defaultFluidState())) {
                    fluids.add(holder.value());
                }
            }
            return fluids;
        });
    }
}
