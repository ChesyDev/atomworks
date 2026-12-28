package com.chesy.atomworks.network;

import net.minecraft.core.Registry;
import net.minecraft.network.FriendlyByteBuf;

import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;

/** Writes a value to a packet and reads it again. */
public interface StreamCodec<T> {
    StreamCodec<Integer> VAR_INT = of(FriendlyByteBuf::writeVarInt, FriendlyByteBuf::readVarInt);
    StreamCodec<Float> FLOAT = of(FriendlyByteBuf::writeFloat, FriendlyByteBuf::readFloat);

    void encode(FriendlyByteBuf buffer, T value);

    T decode(FriendlyByteBuf buffer);

    static <T> StreamCodec<T> of(BiConsumer<FriendlyByteBuf, T> writer, Function<FriendlyByteBuf, T> reader) {
        return new StreamCodec<>() {
            @Override
            public void encode(FriendlyByteBuf buffer, T value) {
                writer.accept(buffer, value);
            }

            @Override
            public T decode(FriendlyByteBuf buffer) {
                return reader.apply(buffer);
            }
        };
    }

    static <T> StreamCodec<T> registry(Registry<T> registry) {
        return of((buffer, value) -> buffer.writeId(registry, value), buffer -> buffer.readById(registry));
    }

    static <T, A> StreamCodec<T> composite(StreamCodec<A> first, Function<T, A> getFirst, Function<A, T> factory) {
        return of((buffer, value) -> first.encode(buffer, getFirst.apply(value)), buffer -> factory.apply(first.decode(buffer)));
    }

    static <T, A, B> StreamCodec<T> composite(StreamCodec<A> first, Function<T, A> getFirst, StreamCodec<B> second, Function<T, B> getSecond, BiFunction<A, B, T> factory) {
        return of((buffer, value) -> {
            first.encode(buffer, getFirst.apply(value));
            second.encode(buffer, getSecond.apply(value));
        }, buffer -> {
            A a = first.decode(buffer);
            return factory.apply(a, second.decode(buffer));
        });
    }

    default StreamCodec<List<T>> list() {
        return of((buffer, values) -> buffer.writeCollection(values, this::encode), buffer -> buffer.readList(this::decode));
    }

    default StreamCodec<Optional<T>> optional() {
        return of((buffer, value) -> buffer.writeOptional(value, this::encode), buffer -> buffer.readOptional(this::decode));
    }
}
