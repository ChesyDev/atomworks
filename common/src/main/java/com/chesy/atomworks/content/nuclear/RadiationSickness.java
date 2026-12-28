package com.chesy.atomworks.content.nuclear;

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
        addAttributeModifier(Attributes.ATTACK_DAMAGE, "6f0e4f5e-6a0e-4c55-9d0c-9a6ad3f1c201", -2, AttributeModifier.Operation.ADDITION);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, "b7a1c1c4-52f7-4f0f-8c3f-0f0f6d1b9e02", -0.08, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public void addAttributeModifiers(LivingEntity entity, AttributeMap attributes, int amplifier) {
        if (amplifier > 0) {
            super.addAttributeModifiers(entity, attributes, amplifier - 1);
        }
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return amplifier > 0;
    }

    /** Counts with the age of the entity, the duration jumps around while the dose changes. */
    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide || entity.tickCount % INTERVAL != 0) {
            return;
        }
        if (entity instanceof Player player) {
            player.causeFoodExhaustion(0.5f * amplifier);
        }
        if (amplifier > 1) {
            entity.hurt(Radiation.damage(entity.level()), 1);
        }
    }
}
