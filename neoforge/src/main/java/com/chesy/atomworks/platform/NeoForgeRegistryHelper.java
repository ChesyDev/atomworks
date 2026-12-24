package com.chesy.atomworks.platform;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.platform.services.IRegistryHelper;
import com.chesy.atomworks.registry.RegistryHandler;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public class NeoForgeRegistryHelper implements IRegistryHelper {
    private static final Map<ResourceKey<?>, DeferredRegister<?>> REGISTERS = new LinkedHashMap<>();

    @Override
    @SuppressWarnings("unchecked")
    public <R, T extends R> RegistryHandler<T> register(ResourceKey<? extends Registry<R>> registry, String name, Supplier<T> value) {
        DeferredRegister<R> register = (DeferredRegister<R>) REGISTERS.computeIfAbsent(registry, key -> DeferredRegister.create((ResourceKey<? extends Registry<R>>) key, Constants.MOD_ID));
        DeferredHolder<R, T> holder = register.register(name, value);
        return new RegistryHandler<>(holder.getId(), holder);
    }

    @Override
    public <T extends BlockEntity> BlockEntityType<T> createBlockEntityType(BlockEntityFactory<T> factory, Block... blocks) {
        BlockEntityType<?>[] self = new BlockEntityType<?>[1];
        BlockEntityType<T> type = BlockEntityType.Builder.of((pos, state) -> factory.create(self[0], pos, state), blocks).build(null);
        self[0] = type;
        return type;
    }

    @Override
    public CreativeModeTab.Builder tabBuilder() {
        return CreativeModeTab.builder();
    }

    public static void attach(IEventBus modBus) {
        REGISTERS.values().forEach(register -> register.register(modBus));
    }
}
