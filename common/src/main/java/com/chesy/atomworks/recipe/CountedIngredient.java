package com.chesy.atomworks.recipe;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public record CountedIngredient(Ingredient ingredient, int count, Optional<Either<Item, TagKey<Item>>> source) {
    private record Raw(Optional<Item> item, Optional<TagKey<Item>> tag, int count) {
    }

    public static final Codec<CountedIngredient> CODEC = RecordCodecBuilder.<Raw>create(instance -> instance.group(
        BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("item").forGetter(Raw::item),
        TagKey.codec(Registries.ITEM).optionalFieldOf("tag").forGetter(Raw::tag),
        Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(Raw::count)
    ).apply(instance, Raw::new)).flatXmap(CountedIngredient::fromRaw, CountedIngredient::toRaw);

    public static final StreamCodec<RegistryFriendlyByteBuf, CountedIngredient> STREAM_CODEC = StreamCodec.composite(
        Ingredient.CONTENTS_STREAM_CODEC, CountedIngredient::ingredient,
        ByteBufCodecs.VAR_INT, CountedIngredient::count,
        (ingredient, count) -> new CountedIngredient(ingredient, count, Optional.empty()));

    private static DataResult<CountedIngredient> fromRaw(Raw raw) {
        if (raw.item.isPresent() == raw.tag.isPresent()) {
            return DataResult.error(() -> "Set either item or tag");
        }
        return DataResult.success(raw.item
            .map(item -> new CountedIngredient(Ingredient.of(item), raw.count, Optional.of(Either.left(item))))
            .orElseGet(() -> new CountedIngredient(Ingredient.of(raw.tag.get()), raw.count, Optional.of(Either.right(raw.tag.get())))));
    }

    private static DataResult<Raw> toRaw(CountedIngredient value) {
        return value.source.map(source -> DataResult.success(new Raw(source.left(), source.right(), value.count)))
            .orElseGet(() -> DataResult.error(() -> "Ingredient has no source"));
    }

    public boolean test(ItemStack stack) {
        return ingredient.test(stack);
    }

    /** Stacks to show in recipe viewers. */
    public List<ItemStack> displayStacks() {
        return Stream.of(ingredient.getItems()).map(stack -> stack.copyWithCount(count)).toList();
    }
}
