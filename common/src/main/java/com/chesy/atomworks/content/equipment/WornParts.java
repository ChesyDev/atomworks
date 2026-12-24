package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.Constants;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Solid models on worn armour, drawn with the normal item renderer so glint and tint work. */
public final class WornParts {
    private static final PartialModel MASK = PartialModel.of(Constants.id("item/hazmat_helmet/filter"));

    private WornParts() {
    }

    public static void render(HumanoidModel<?> model, PoseStack pose, MultiBufferSource buffers, int light, LivingEntity entity, float partialTicks) {
        ItemStack jetpack = HydrogenJetpackItem.worn(entity);
        if (!jetpack.isEmpty()) {
            pose.pushPose();
            model.body.translateAndRotate(pose);
            upright(pose, 0, 5.5F, 5.2F);
            Minecraft.getInstance().getItemRenderer().renderStatic(entity, jetpack, ItemDisplayContext.NONE, false, pose, buffers, entity.level(), light, OverlayTexture.NO_OVERLAY, entity.getId());
            pose.popPose();
        }
        ItemStack mask = entity.getItemBySlot(EquipmentSlot.HEAD);
        if (mask.is(EquipmentContent.HAZMAT_HELMET.get())) {
            pose.pushPose();
            model.head.translateAndRotate(pose);
            upright(pose, 0, -2, -5);
            BakedModel filter = MASK.get();
            Minecraft.getInstance().getItemRenderer().render(mask, ItemDisplayContext.NONE, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, filter);
            pose.popPose();
        }
    }

    /** Entity models are upside down. Afterwards the middle of a block model sits at the given pixel, its front points forward. */
    private static void upright(PoseStack pose, float x, float y, float z) {
        pose.translate(x / 16, y / 16, z / 16);
        pose.scale(1, -1, -1);
    }
}
