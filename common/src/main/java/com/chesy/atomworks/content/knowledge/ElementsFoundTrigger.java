package com.chesy.atomworks.content.knowledge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/** Fires with the number of elements a player has found so far. */
public class ElementsFoundTrigger extends SimpleCriterionTrigger<ElementsFoundTrigger.Instance> {
    public record Instance(Optional<ContextAwarePredicate> player, int count) implements SimpleInstance {
        public static final Codec<Instance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Instance::player),
            Codec.intRange(1, 118).fieldOf("count").forGetter(Instance::count)
        ).apply(instance, Instance::new));
    }

    @Override
    public Codec<Instance> codec() {
        return Instance.CODEC;
    }

    public void trigger(ServerPlayer player, int count) {
        trigger(player, instance -> count >= instance.count);
    }
}
