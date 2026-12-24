package com.chesy.atomworks.registry;

import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

public record RegistryHandler<T>(ResourceLocation id, Supplier<T> value) implements Supplier<T> {
    @Override
    public T get() {
        return value.get();
    }
}
