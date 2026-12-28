package com.chesy.atomworks.recipe;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.fluid.FluidRequirement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.FriendlyByteBuf;
import com.chesy.atomworks.network.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.crafting.RecipeSerializer;

import java.util.List;
import java.util.Optional;

public class MachineRecipeSerializer implements RecipeSerializer<MachineRecipe> {
    private static final StreamCodec<List<CountedIngredient>> ITEMS = CountedIngredient.STREAM_CODEC.list();
    private static final StreamCodec<Optional<CountedIngredient>> OPTIONAL_ITEM = CountedIngredient.STREAM_CODEC.optional();
    private static final StreamCodec<List<FluidRequirement>> FLUIDS = FluidRequirement.STREAM_CODEC.list();
    private static final StreamCodec<List<ItemResult>> RESULTS = ItemResult.STREAM_CODEC.list();
    private static final StreamCodec<List<FluidAmount>> FLUID_RESULTS = FluidAmount.STREAM_CODEC.list();

    private final MachineRecipeType kind;

    public MachineRecipeSerializer(MachineRecipeType kind) {
        this.kind = kind;
    }

    private static Codec<MachineRecipe> codec(ResourceLocation id, MachineRecipeType kind) {
        return RecordCodecBuilder.<MachineRecipe>create(instance -> instance.group(
            CountedIngredient.CODEC.listOf().optionalFieldOf("ingredients", List.of()).forGetter(MachineRecipe::items),
            CountedIngredient.CODEC.optionalFieldOf("catalyst").forGetter(MachineRecipe::catalyst),
            CountedIngredient.CODEC.optionalFieldOf("container").forGetter(MachineRecipe::container),
            FluidRequirement.CODEC.listOf().optionalFieldOf("fluid_ingredients", List.of()).forGetter(MachineRecipe::fluids),
            ItemResult.CODEC.listOf().optionalFieldOf("results", List.of()).forGetter(MachineRecipe::results),
            FluidAmount.CODEC.listOf().optionalFieldOf("fluid_results", List.of()).forGetter(MachineRecipe::fluidResults),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("duration", 200).forGetter(MachineRecipe::duration),
            HeatRequirement.CODEC.optionalFieldOf("heat", HeatRequirement.NONE).forGetter(MachineRecipe::heat),
            Codec.INT.optionalFieldOf("min_speed", 0).forGetter(MachineRecipe::minSpeed),
            Codec.INT.optionalFieldOf("energy", 0).forGetter(MachineRecipe::energy),
            Codec.INT.optionalFieldOf("speed", 0).forGetter(MachineRecipe::speed)
        ).apply(instance, (items, catalyst, container, fluids, results, fluidResults, duration, heat, minSpeed, energy, speed) ->
            new MachineRecipe(id, kind, items, catalyst, container, fluids, results, fluidResults, duration, heat, minSpeed, energy, speed)));
    }

    /** The codecs of this Minecraft version skip optional fields with mistakes, so the number of entries is compared with the file. */
    @Override
    public MachineRecipe fromJson(ResourceLocation id, JsonObject json) {
        MachineRecipe recipe = codec(id, kind).parse(JsonOps.INSTANCE, json).flatMap(value -> validate(kind, value))
            .getOrThrow(false, message -> Constants.LOG.error("Recipe {}: {}", id, message));
        if (size(json, "ingredients") != recipe.items().size() || size(json, "fluid_ingredients") != recipe.fluids().size() || size(json, "results") != recipe.results().size()
            || size(json, "fluid_results") != recipe.fluidResults().size() || json.has("catalyst") != recipe.catalyst().isPresent() || json.has("container") != recipe.container().isPresent()) {
            throw new JsonParseException("Recipe " + id + " has an unknown item, fluid or tag");
        }
        return recipe;
    }

    private static int size(JsonObject json, String key) {
        return json.has(key) ? json.getAsJsonArray(key).size() : 0;
    }

    private static DataResult<MachineRecipe> validate(MachineRecipeType kind, MachineRecipe recipe) {
        if (recipe.items().size() > kind.itemInputs || recipe.fluids().size() > kind.fluidInputs
            || recipe.results().size() > kind.itemOutputs || recipe.fluidResults().size() > kind.fluidOutputs) {
            return DataResult.error(() -> "Too many inputs or outputs for " + kind.id());
        }
        return DataResult.success(recipe);
    }

    @Override
    public void toNetwork(FriendlyByteBuf buffer, MachineRecipe recipe) {
        ITEMS.encode(buffer, recipe.items());
        OPTIONAL_ITEM.encode(buffer, recipe.catalyst());
        OPTIONAL_ITEM.encode(buffer, recipe.container());
        FLUIDS.encode(buffer, recipe.fluids());
        RESULTS.encode(buffer, recipe.results());
        FLUID_RESULTS.encode(buffer, recipe.fluidResults());
        buffer.writeVarInt(recipe.duration());
        buffer.writeEnum(recipe.heat());
        buffer.writeVarInt(recipe.minSpeed());
        buffer.writeVarInt(recipe.energy());
        buffer.writeVarInt(recipe.speed());
    }

    @Override
    public MachineRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
        return new MachineRecipe(id, kind, ITEMS.decode(buffer), OPTIONAL_ITEM.decode(buffer), OPTIONAL_ITEM.decode(buffer), FLUIDS.decode(buffer),
            RESULTS.decode(buffer), FLUID_RESULTS.decode(buffer), buffer.readVarInt(), buffer.readEnum(HeatRequirement.class),
            buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
    }
}
