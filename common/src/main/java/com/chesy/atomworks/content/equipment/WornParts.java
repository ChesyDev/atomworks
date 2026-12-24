package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.Constants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Solid models on worn armour, drawn with the normal item renderer so glint and tint work. */
public final class WornParts {
    private static final PartialModel FILTER = PartialModel.of(Constants.id("item/hazmat_filter/worn"));

    private WornParts() {
    }

    /** Only loads the class, its model has to be known before the game bakes models. */
    static void init() {
    }

    public static void render(HumanoidModel<?> model, PoseStack pose, MultiBufferSource buffers, int light, LivingEntity entity) {
        ItemRenderer renderer = Minecraft.getInstance().getItemRenderer();
        ItemStack jetpack = HydrogenJetpackItem.worn(entity);
        if (!jetpack.isEmpty()) {
            pose.pushPose();
            model.body.translateAndRotate(pose);
            place(pose, 5.5F, 5.2F, true);
            renderer.renderStatic(entity, jetpack, ItemDisplayContext.NONE, false, pose, buffers, entity.level(), light, OverlayTexture.NO_OVERLAY, entity.getId());
            pose.popPose();
        }
        ItemStack mask = entity.getItemBySlot(EquipmentSlot.HEAD);
        if (mask.is(EquipmentContent.HAZMAT_HELMET.get())) {
            pose.pushPose();
            model.head.translateAndRotate(pose);
            place(pose, -2, -5, false);
            renderer.render(mask, ItemDisplayContext.NONE, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, FILTER.get());
            pose.popPose();
        }
    }

    /** Entity models are upside down. Puts the middle of a block model at the given pixels, its north side looks backwards or forwards. */
    private static void place(PoseStack pose, float down, float back, boolean backwards) {
        pose.translate(0, down / 16, back / 16);
        pose.mulPose(backwards ? Axis.XP.rotationDegrees(180) : Axis.ZP.rotationDegrees(180));
    }
}
