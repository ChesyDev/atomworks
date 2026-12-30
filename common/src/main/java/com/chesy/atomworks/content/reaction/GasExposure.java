package com.chesy.atomworks.content.reaction;

import com.chesy.atomworks.Constants;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.WeakHashMap;

/** How much toxic gas somebody has breathed. The body needs time to get rid of it, so a second breath is worse than the first one. */
public final class GasExposure {
    public static final ResourceKey<DamageType> TOXIC_GAS = ResourceKey.create(Registries.DAMAGE_TYPE, Constants.id("toxic_gas"));
    private static final float SICK = 2;
    private static final float DEADLY = 5;
    private static final float HIGHEST = 8;
    /** Ticks until one full breath is out of the body. */
    private static final float RECOVERY = 200;
    private static final Map<LivingEntity, Dose> DOSES = new WeakHashMap<>();

    private record Dose(float amount, long time) {
        private float at(long now) {
            return Math.max(0, amount - (now - time) / RECOVERY);
        }
    }

    private GasExposure() {
    }

    public static void clear() {
        DOSES.clear();
    }

    public static float of(LivingEntity entity) {
        Dose dose = DOSES.get(entity);
        return dose == null ? 0 : dose.at(entity.level().getGameTime());
    }

    /** Power is 1 for a full breath of a canister. */
    public static void breathe(ServerLevel level, LivingEntity entity, float power) {
        float amount = Math.min(HIGHEST, of(entity) + power);
        DOSES.put(entity, new Dose(amount, level.getGameTime()));
        poison(entity, 60 + (int) (100 * power) + (int) (30 * amount), amount >= SICK ? 1 : 0);
        if (amount < SICK || entity.canBreatheUnderwater()) {
            return;
        }
        entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160));
        entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60));
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100));
        if (entity instanceof Player player) {
            player.displayClientMessage(Component.translatable("message.atomworks.toxic_gas").withStyle(ChatFormatting.YELLOW), true);
        }
        if (amount >= DEADLY) {
            entity.hurt(Blasts.damage(level, TOXIC_GAS), 1 + 3 * power);
        }
    }

    /** Poison only hurts every few ticks, so it is not restarted all the time. */
    private static void poison(LivingEntity entity, int duration, int strength) {
        MobEffectInstance current = entity.getEffect(MobEffects.POISON);
        if (current == null || current.getAmplifier() < strength || current.getDuration() < duration / 2) {
            entity.addEffect(new MobEffectInstance(MobEffects.POISON, duration, strength));
        }
    }
}
