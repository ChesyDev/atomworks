package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.Constants;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/** Level 1 is a warning, level 2 makes hungry, weak and slow, level 3 kills. */
class RadiationSickness extends MobEffect {
    private static final int INTERVAL = 40;

    RadiationSickness() {
        super(MobEffectCategory.HARMFUL, 0xA8D83C);
        addAttributeModifier(Attributes.ATTACK_DAMAGE, Constants.id("radiation_weakness"), -2, AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, Constants.id("radiation_slowness"), -0.08, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public void addAttributeModifiers(AttributeMap attributes, int amplifier) {
        if (amplifier > 0) {
            super.addAttributeModifiers(attributes, amplifier - 1);
        }
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return amplifier > 0;
    }

    /** Counts with the age of the entity, the duration jumps around while the dose changes. */
    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide || entity.tickCount % INTERVAL != 0) {
            return true;
        }
        if (entity instanceof Player player) {
            player.causeFoodExhaustion(0.5f * amplifier);
        }
        if (amplifier > 1) {
            entity.hurt(Radiation.damage(entity.level()), 1);
        }
        return true;
    }
}
