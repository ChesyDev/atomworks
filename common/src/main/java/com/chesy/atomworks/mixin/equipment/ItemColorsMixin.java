package com.chesy.atomworks.mixin.equipment;

import com.chesy.atomworks.content.equipment.EquipmentClient;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.item.ItemColors;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemColors.class)
public abstract class ItemColorsMixin {
    @Inject(method = "createDefault", at = @At("RETURN"))
    private static void atomworks$registerTanks(BlockColors colors, CallbackInfoReturnable<ItemColors> info) {
        EquipmentClient.registerColors(info.getReturnValue());
    }
}
