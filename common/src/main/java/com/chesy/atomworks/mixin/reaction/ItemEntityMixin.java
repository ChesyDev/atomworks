package com.chesy.atomworks.mixin.reaction;

import com.chesy.atomworks.content.reaction.WaterReactions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
    @Unique
    private int atomworks$wetTicks;

    @Inject(method = "tick", at = @At("TAIL"))
    private void atomworks$reactWithWater(CallbackInfo info) {
        ItemEntity entity = (ItemEntity) (Object) this;
        if (entity.isAlive() && entity.level() instanceof ServerLevel level) {
            atomworks$wetTicks = WaterReactions.tick(level, entity, atomworks$wetTicks);
        }
    }
}
