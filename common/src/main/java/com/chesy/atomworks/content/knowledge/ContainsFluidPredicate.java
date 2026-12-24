package com.chesy.atomworks.content.knowledge;

import com.chesy.atomworks.registry.ModComponents;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.critereon.ItemSubPredicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/** Item predicate for the fluid_contents component that does not care about the amount. */
public record ContainsFluidPredicate(Fluid fluid) implements ItemSubPredicate {
    public static final Codec<ContainsFluidPredicate> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        BuiltInRegistries.FLUID.byNameCodec().fieldOf("fluid").forGetter(ContainsFluidPredicate::fluid)
    ).apply(instance, ContainsFluidPredicate::new));

    @Override
    public boolean matches(ItemStack stack) {
        return ModComponents.fluid(stack).fluid() == fluid;
    }
}
