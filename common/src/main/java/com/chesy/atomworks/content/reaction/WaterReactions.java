package com.chesy.atomworks.content.reaction;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.content.decor.FlameColors;
import com.chesy.atomworks.content.equipment.HazmatArmor;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Alkali metals in water. Dropped ones blow up, held ones burn the hand. Everything inside of an inventory stays dry. */
public final class WaterReactions {
    public static final ResourceKey<DamageType> ALKALI = ResourceKey.create(Registries.DAMAGE_TYPE, Constants.id("alkali"));
    private static final TagKey<Item> NUGGETS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "nuggets"));
    private static final int FIZZ_INTERVAL = 2;
    private static final int LITHIUM_INTERVAL = 20;
    private static final int HAND_INTERVAL = 20;
    private static final int RAIN_INTERVAL = 100;

    private WaterReactions() {
    }

    /** Called for every dropped item on the server. Gets and returns how long it is already in water. */
    public static int tick(ServerLevel level, ItemEntity entity, int contact) {
        if (!entity.isInWaterRainOrBubble()) {
            return 0;
        }
        ItemStack stack = entity.getItem();
        Alkali metal = Alkali.of(stack);
        if (metal == null) {
            return 0;
        }
        Vec3 pos = entity.position().add(0, 0.2, 0);
        if (!entity.isInWaterOrBubble()) {
            if ((entity.tickCount + entity.getId()) % RAIN_INTERVAL == 0) {
                pop(level, pos, metal);
                use(entity, stack, 1);
            }
            return 0;
        }
        if (contact % FIZZ_INTERVAL == 0) {
            fizz(level, pos, metal);
        }
        if (contact < metal.fuse) {
            return contact + 1;
        }
        float blast = metal.explosion(ingots(stack));
        if (blast > 0) {
            entity.discard();
            Blasts.explode(level, pos, blast);
            flame(level, pos, metal, 30);
        } else if (contact % LITHIUM_INTERVAL == 0) {
            use(entity, stack, Math.max(1, stack.getCount() / 8));
        }
        return contact + 1;
    }

    private static void use(ItemEntity entity, ItemStack stack, int count) {
        ItemStack rest = stack.copy();
        rest.shrink(count);
        if (rest.isEmpty()) {
            entity.discard();
        } else {
            entity.setItem(rest);
        }
    }

    public static void tick(ServerPlayer player) {
        boolean swims = player.isInWaterOrBubble();
        if (player.tickCount % (swims ? HAND_INTERVAL : RAIN_INTERVAL) != 0 || player.isCreative() || player.isSpectator() || !player.isAlive() || !player.isInWaterRainOrBubble()) {
            return;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            Alkali metal = Alkali.of(stack);
            if (metal == null) {
                continue;
            }
            ServerLevel level = player.serverLevel();
            Vec3 pos = player.getEyePosition().add(player.getLookAngle().scale(0.6)).add(0, -0.3, 0);
            float size = Math.min(1, ingots(stack));
            stack.shrink(1);
            pop(level, pos, metal);
            if (!HazmatArmor.isProtected(player)) {
                player.hurt(Blasts.damage(level, ALKALI), swims ? Math.max(1, metal.damage * size) : 1);
            }
        }
    }

    /** The size of a stack in ingots. */
    private static float ingots(ItemStack stack) {
        return stack.getCount() * (stack.getItem() instanceof BlockItem ? 9 : stack.is(NUGGETS) ? 1 / 9F : 1);
    }

    static void fizz(ServerLevel level, Vec3 pos, Alkali metal) {
        level.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y, pos.z, 1, 0.1, 0.05, 0.1, 0.02);
        level.sendParticles(ParticleTypes.BUBBLE_POP, pos.x, pos.y, pos.z, 3, 0.2, 0.05, 0.2, 0.02);
        flame(level, pos, metal, 2);
        if (level.random.nextInt(5) == 0) {
            level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.3F, 1.4F + level.random.nextFloat() * 0.4F);
        }
    }

    private static void pop(ServerLevel level, Vec3 pos, Alkali metal) {
        flame(level, pos, metal, 12);
        level.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y, pos.z, 4, 0.1, 0.1, 0.1, 0.03);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.6F, 1.3F + level.random.nextFloat() * 0.3F);
    }

    /** Dust in the colour of the flame test: red, yellow, violet. */
    static void flame(ServerLevel level, Vec3 pos, Alkali metal, int count) {
        level.sendParticles(new DustParticleOptions(Vec3.fromRGB24(FlameColors.of(metal.element)).toVector3f(), 1.2F), pos.x, pos.y + 0.1, pos.z, count, 0.15, 0.12, 0.15, 0.02);
    }
}
