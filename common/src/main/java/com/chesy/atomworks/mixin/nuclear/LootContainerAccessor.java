package com.chesy.atomworks.mixin.nuclear;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RandomizableContainerBlockEntity.class)
public interface LootContainerAccessor {
    @Accessor("lootTable")
    ResourceLocation atomworks$lootTable();
}
