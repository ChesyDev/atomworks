package com.chesy.atomworks.content.knowledge;

import com.chesy.atomworks.Constants;
import com.google.gson.JsonObject;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;

/** Fires with the number of elements a player has found so far. */
public class ElementsFoundTrigger extends SimpleCriterionTrigger<ElementsFoundTrigger.Instance> {
    private static final ResourceLocation ID = Constants.id("elements_found");

    public static class Instance extends AbstractCriterionTriggerInstance {
        private final int count;

        Instance(ContextAwarePredicate player, int count) {
            super(ID, player);
            this.count = count;
        }

        @Override
        public JsonObject serializeToJson(SerializationContext context) {
            JsonObject json = super.serializeToJson(context);
            json.addProperty("count", count);
            return json;
        }
    }

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    protected Instance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext context) {
        return new Instance(player, GsonHelper.getAsInt(json, "count"));
    }

    public void trigger(ServerPlayer player, int count) {
        trigger(player, instance -> count >= instance.count);
    }
}
