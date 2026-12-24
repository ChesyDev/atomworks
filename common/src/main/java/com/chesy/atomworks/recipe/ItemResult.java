package com.chesy.atomworks.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

public record ItemResult(ItemStack stack, float chance) {
    public static final Codec<ItemResult> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        BuiltInRegistries.ITEM.byNameCodec().fieldOf("id").forGetter(result -> result.stack.getItem()),
        Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(result -> result.stack.getCount()),
        Codec.floatRange(0, 1).optionalFieldOf("chance", 1f).forGetter(ItemResult::chance)
    ).apply(instance, (item, count, chance) -> new ItemResult(new ItemStack(item, count), chance)));

    public static final StreamCodec<RegistryFriendlyByteBuf, ItemResult> STREAM_CODEC = StreamCodec.composite(
        ItemStack.STREAM_CODEC, ItemResult::stack,
        ByteBufCodecs.FLOAT, ItemResult::chance,
        ItemResult::new);

    /** Each item of the stack is rolled on its own, like Create does. */
    public ItemStack roll(RandomSource random) {
        if (chance >= 1) {
            return stack.copy();
        }
        int count = 0;
        for (int i = 0; i < stack.getCount(); i++) {
            if (random.nextFloat() < chance) {
                count++;
            }
        }
        return count == 0 ? ItemStack.EMPTY : stack.copyWithCount(count);
    }
}
