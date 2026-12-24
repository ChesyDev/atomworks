package com.chesy.atomworks.platform;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.platform.services.IRegistryHelper;
import com.chesy.atomworks.registry.RegistryHandler;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Supplier;

public class FabricRegistryHelper implements IRegistryHelper {
    @Override
    @SuppressWarnings("unchecked")
    public <R, T extends R> RegistryHandler<T> register(ResourceKey<? extends Registry<R>> registry, String name, Supplier<T> value) {
        ResourceLocation id = Constants.id(name);
        T registered = Registry.register((Registry<R>) BuiltInRegistries.REGISTRY.get(registry.location()), id, value.get());
        return new RegistryHandler<>(id, () -> registered);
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
        return FabricItemGroup.builder();
    }
}
