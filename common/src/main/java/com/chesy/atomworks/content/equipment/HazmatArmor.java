package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.content.nuclear.Radiation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class HazmatArmor {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private HazmatArmor() {
    }

    /** True with a full protective suit. It keeps out toxic, corrosive and cold gases. */
    public static boolean isProtected(LivingEntity entity) {
        for (EquipmentSlot slot : SLOTS) {
            if (!entity.getItemBySlot(slot).is(Radiation.ARMOR)) {
                return false;
            }
        }
        return true;
    }

    /** The visor of the mask shows the same information as the goggles of Create. */
    public static boolean hasVisor(Player player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).is(EquipmentContent.HAZMAT_HELMET.get());
    }
}
