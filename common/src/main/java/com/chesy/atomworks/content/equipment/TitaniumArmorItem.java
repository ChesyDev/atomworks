package com.chesy.atomworks.content.equipment;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Light armour, every piece makes the wearer a little faster. */
public class TitaniumArmorItem extends ArmorItem {
    private static final double SPEED = 0.03;

    private final Multimap<Attribute, AttributeModifier> modifiers;

    public TitaniumArmorItem(ArmorMaterial material, Type type, Properties properties) {
        super(material, type, properties);
        String name = "atomworks:titanium_speed." + type.getName();
        modifiers = ImmutableMultimap.<Attribute, AttributeModifier>builder().putAll(super.getDefaultAttributeModifiers(type.getSlot()))
            .put(Attributes.MOVEMENT_SPEED, new AttributeModifier(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name, SPEED, AttributeModifier.Operation.MULTIPLY_BASE))
            .build();
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == type.getSlot() ? modifiers : super.getDefaultAttributeModifiers(slot);
    }
}
