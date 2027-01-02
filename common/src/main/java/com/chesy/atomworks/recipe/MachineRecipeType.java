package com.chesy.atomworks.recipe;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.registry.RegistryHandler;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Locale;

/** All machine recipe types with their limits: items in, fluids in, items out, fluids out. */
public enum MachineRecipeType {
    LIQUEFACTION(0, 1, 0, 1),
    DISTILLATION(0, 1, 1, 6),
    ELECTROLYSIS(1, 1, 2, 2),
    CENTRIFUGING(1, 1, 6, 2),
    REACTING(3, 3, 2, 2),
    ARC_SMELTING(4, 1, 2, 0),
    CRYSTAL_GROWING(3, 1, 1, 0),
    LASER_ETCHING(1, 0, 1, 0),
    TURBINE_FUEL(0, 1, 0, 1),
    DECAY(1, 0, 1, 0),
    FISSION(1, 0, 1, 0),
    IRRADIATION(1, 0, 1, 0),
    FUEL_COOLING(1, 0, 1, 0),
    BREEDING(1, 0, 0, 2),
    CONDENSING(0, 1, 0, 1),
    COLLISION(2, 1, 1, 0),
    FUSION(0, 2, 0, 1);

    public final int itemInputs;
    public final int fluidInputs;
    public final int itemOutputs;
    public final int fluidOutputs;
    private RegistryHandler<RecipeType<MachineRecipe>> type;
    private RegistryHandler<MachineRecipeSerializer> serializer;

    MachineRecipeType(int itemInputs, int fluidInputs, int itemOutputs, int fluidOutputs) {
        this.itemInputs = itemInputs;
        this.fluidInputs = fluidInputs;
        this.itemOutputs = itemOutputs;
        this.fluidOutputs = fluidOutputs;
    }

    public static void init() {
        for (MachineRecipeType value : values()) {
            ResourceLocation id = Constants.id(value.id());
            value.type = Services.REGISTRY.register(Registries.RECIPE_TYPE, value.id(), () -> new RecipeType<MachineRecipe>() {
                @Override
                public String toString() {
                    return id.toString();
                }
            });
            value.serializer = Services.REGISTRY.register(Registries.RECIPE_SERIALIZER, value.id(), () -> new MachineRecipeSerializer(value));
        }
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public RecipeType<MachineRecipe> type() {
        return type.get();
    }

    public MachineRecipeSerializer serializer() {
        return serializer.get();
    }

    public MutableComponent displayName() {
        return Component.translatable("recipe.atomworks." + id());
    }

    public List<RecipeHolder<MachineRecipe>> all(Level level) {
        return level.getRecipeManager().getAllRecipesFor(type());
    }
}
