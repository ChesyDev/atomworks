package com.chesy.atomworks.content.equipment;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.item.render.PartialItemModelRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map;

/** Moving parts on top of the baked item models. */
public final class ItemParts {
    @FunctionalInterface
    public interface Renderer {
        /** The pose is at the corner of the model, 16 pixels are 1. Holder is null in the inventory and on the ground. */
        void render(Context context);
    }

    /** One frame of one stack. */
    public record Context(ItemStack stack, ItemDisplayContext display, @Nullable LivingEntity holder, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        /** Draws a part at its place in the model. Turn the pose around the pivot before. */
        public void draw(PartialModel part, boolean glowing) {
            pose.pushPose();
            pose.translate(0.5F, 0.5F, 0.5F);
            PartialItemModelRenderer renderer = PartialItemModelRenderer.of(stack, display, pose, buffers, overlay);
            if (glowing) {
                renderer.renderGlowing(part.get(), LightTexture.FULL_BRIGHT);
            } else {
                renderer.render(part.get(), light);
            }
            pose.popPose();
        }
    }

    private static final Map<Item, Renderer> RENDERERS = new IdentityHashMap<>();
    @Nullable
    private static LivingEntity holder;

    private ItemParts() {
    }

    public static void register(Item item, Renderer renderer) {
        RENDERERS.put(item, renderer);
    }

    public static void setHolder(@Nullable LivingEntity entity) {
        holder = entity;
    }

    public static void render(ItemStack stack, ItemDisplayContext display, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Renderer renderer = RENDERERS.get(stack.getItem());
        if (renderer != null) {
            pose.pushPose();
            renderer.render(new Context(stack, display, holder, pose, buffers, light, overlay));
            pose.popPose();
        }
    }
}
