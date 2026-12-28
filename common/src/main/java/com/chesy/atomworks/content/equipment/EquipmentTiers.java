package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.Constants;
import com.google.common.base.Suppliers;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.function.Supplier;

/** Titanium is light and fast, tungsten carbide is heavy, strong and lasts very long. */
public enum EquipmentTiers implements Tier {
    TITANIUM(Tiers.DIAMOND.getLevel(), 1820, 10, 3.5F, 16, "titanium"),
    TUNGSTEN_CARBIDE(Tiers.NETHERITE.getLevel(), 4600, 7, 5, 7, "tungsten_carbide");

    private final int level;
    private final int uses;
    private final float speed;
    private final float damage;
    private final int enchantmentValue;
    private final Supplier<Ingredient> repair;
    final String metal;

    EquipmentTiers(int level, int uses, float speed, float damage, int enchantmentValue, String metal) {
        this.level = level;
        this.uses = uses;
        this.speed = speed;
        this.damage = damage;
        this.enchantmentValue = enchantmentValue;
        this.metal = metal;
        repair = Suppliers.memoize(() -> ingot(metal));
    }

    public static Ingredient ingot(String metal) {
        return Ingredient.of(TagKey.create(Registries.ITEM, Constants.id("ingots/" + metal)));
    }

    @Override
    public int getUses() {
        return uses;
    }

    @Override
    public float getSpeed() {
        return speed;
    }

    @Override
    public float getAttackDamageBonus() {
        return damage;
    }

    @Override
    public int getLevel() {
        return level;
    }

    @Override
    public int getEnchantmentValue() {
        return enchantmentValue;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return repair.get();
    }
}
