package com.chesy.atomworks.mixin.knowledge;

import com.chesy.atomworks.content.knowledge.client.SymbolOverlay;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphics.class)
public class GuiGraphicsMixin {
    @Inject(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V", at = @At("TAIL"))
    private void atomworks$drawSymbol(Font font, ItemStack stack, int x, int y, @Nullable String text, CallbackInfo info) {
        SymbolOverlay.draw((GuiGraphics) (Object) this, font, stack, x, y, text);
    }
}
