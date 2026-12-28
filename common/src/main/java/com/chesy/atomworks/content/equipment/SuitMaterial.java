package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.registry.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.Locale;
import java.util.function.Supplier;

/** Armour materials. Defense in the order helmet, chestplate, leggings, boots. */
public enum SuitMaterial implements ArmorMaterial {
    HAZMAT(new int[]{2, 4, 3, 1}, 18, 10, SoundEvents.ARMOR_EQUIP_LEATHER, 0, () -> Ingredient.of(ModItems.get("polymer_sheet"))),
    TITANIUM(new int[]{3, 8, 6, 3}, 35, 14, SoundEvents.ARMOR_EQUIP_IRON, 2.5F, () -> EquipmentTiers.ingot("titanium")),
    HYDROGEN_JETPACK(new int[]{0, 4, 0, 0}, 0, 9, SoundEvents.ARMOR_EQUIP_CHAIN, 0, () -> EquipmentTiers.ingot("titanium"));

    private static final int[] DURABILITY = {11, 16, 15, 13};

    private final int[] defense;
    private final int durability;
    private final int enchantmentValue;
    private final SoundEvent sound;
    private final float toughness;
    private final Supplier<Ingredient> repair;
    private final ResourceLocation outerTexture;
    private final ResourceLocation innerTexture;

    SuitMaterial(int[] defense, int durability, int enchantmentValue, SoundEvent sound, float toughness, Supplier<Ingredient> repair) {
        this.defense = defense;
        this.durability = durability;
        this.enchantmentValue = enchantmentValue;
        this.sound = sound;
        this.toughness = toughness;
        this.repair = repair;
        String path = "textures/models/armor/" + name().toLowerCase(Locale.ROOT) + "_layer_";
        outerTexture = Constants.id(path + "1.png");
        innerTexture = Constants.id(path + "2.png");
    }

    /** Sheet of the worn armour, the inner one is for the leggings. */
    public ResourceLocation texture(boolean inner) {
        return inner ? innerTexture : outerTexture;
    }

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        return DURABILITY[type.ordinal()] * durability;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return defense[type.ordinal()];
    }

    @Override
    public int getEnchantmentValue() {
        return enchantmentValue;
    }

    @Override
    public SoundEvent getEquipSound() {
        return sound;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return repair.get();
    }

    @Override
    public String getName() {
        return Constants.MOD_ID + ":" + name().toLowerCase(Locale.ROOT);
    }

    @Override
    public float getToughness() {
        return toughness;
    }

    @Override
    public float getKnockbackResistance() {
        return 0;
    }
}
