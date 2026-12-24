package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.Constants;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/** Light armour, every piece makes the wearer a little faster. */
public class TitaniumArmorItem extends ArmorItem {
    private static final double SPEED = 0.03;

    private ItemAttributeModifiers modifiers;

    public TitaniumArmorItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
    }

    @Override
    @SuppressWarnings("deprecation")
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        if (modifiers == null) {
            modifiers = super.getDefaultAttributeModifiers().withModifierAdded(Attributes.MOVEMENT_SPEED,
                new AttributeModifier(Constants.id("titanium_speed." + type.getName()), SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                EquipmentSlotGroup.bySlot(type.getSlot()));
        }
        return modifiers;
    }
}
