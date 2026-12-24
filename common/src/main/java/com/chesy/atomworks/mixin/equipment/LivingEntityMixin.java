package com.chesy.atomworks.mixin.equipment;

import com.chesy.atomworks.content.equipment.PlasmaCutterItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The plasma cutter is held still while it cuts. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "swing(Lnet/minecraft/world/InteractionHand;Z)V", at = @At("HEAD"), cancellable = true)
    private void atomworks$holdCutterStill(InteractionHand hand, boolean updateSelf, CallbackInfo info) {
        if (((LivingEntity) (Object) this).getItemInHand(hand).getItem() instanceof PlasmaCutterItem) {
            info.cancel();
        }
    }
}
