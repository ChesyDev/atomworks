package com.chesy.atomworks.content.accelerator;

import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.storage.MachineInventory;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

/** Shows the target in its glass sphere, the beam that hits it and the burst of a collision. */
public class CollisionChamberRenderer extends SafeBlockEntityRenderer<CollisionChamberBlockEntity> {
    private static final int BEAM_PARTS = 6;

    private final ItemRenderer items;

    public CollisionChamberRenderer(BlockEntityRendererProvider.Context context) {
        items = context.getItemRenderer();
    }

    @Override
    protected void renderSafe(CollisionChamberBlockEntity chamber, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        IonInjectorBlockEntity injector = chamber.injector();
        float level = injector == null ? 0 : injector.glow(partialTicks);
        float charge = level > 0 ? injector.energyFraction() : 0;
        boolean alongX = chamber.getBlockState().getValue(CollisionChamberBlock.AXIS) == Direction.Axis.X;
        contents(chamber, charge, alongX, pose, buffers, light, overlay);
        float burst = chamber.burst(partialTicks);
        if (level > 0.01f || burst < 1) {
            Glow glow = new Glow(chamber, pose, buffers);
            if (level > 0.01f) {
                beam(injector, partialTicks, charge, level, glow);
            }
            if (burst < 1) {
                burst(chamber, burst, alongX, glow);
            }
        }
        CachedBuffers.partial(AcceleratorClient.CHAMBER_GLASS, chamber.getBlockState()).rotateCentered(alongX ? Mth.HALF_PI : 0, Direction.UP)
            .light(light).renderInto(pose, buffers.getBuffer(RenderType.translucentMovingBlock()));
    }

    private void contents(CollisionChamberBlockEntity chamber, float charge, boolean alongX, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        MachineInventory inventory = chamber.inventory();
        if (inventory.isEmpty()) {
            return;
        }
        float time = AnimationTickHolder.getRenderTime(chamber.getLevel());
        ItemStack target = inventory.getItem(CollisionChamberBlockEntity.TARGET);
        if (!target.isEmpty()) {
            pose.pushPose();
            float shake = charge * charge * 0.012f;
            pose.translate(0.5 + Mth.sin(time * 3.1f) * shake, 0.52 + Mth.sin(time * 0.08f) * 0.01, 0.5 + Mth.cos(time * 2.7f) * shake);
            pose.mulPose(Axis.YP.rotationDegrees(time * 2 % 360));
            pose.scale(0.34f, 0.34f, 0.34f);
            items.renderStatic(target, ItemDisplayContext.FIXED, light, overlay, pose, buffers, chamber.getLevel(), 0);
            pose.popPose();
        }
        ItemStack trap = inventory.getItem(CollisionChamberBlockEntity.TRAP);
        ItemStack result = inventory.getItem(CollisionChamberBlockEntity.RESULT);
        for (int side = 0; side < 2; side++) {
            shelf(chamber, trap, side, -0.19f, alongX, light, pose, buffers, overlay);
            shelf(chamber, result, side, 0.19f, alongX, LightTexture.FULL_BRIGHT, pose, buffers, overlay);
        }
    }

    /** Ion traps stand on the base plate below the windows, on both sides. */
    private void shelf(CollisionChamberBlockEntity chamber, ItemStack stack, int side, float offset, boolean alongX, int light, PoseStack pose, MultiBufferSource buffers, int overlay) {
        if (stack.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5, 0.215, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(side * 180 + (alongX ? 0 : 90)));
        pose.translate(offset, 0, 0.455);
        pose.scale(0.27f, 0.27f, 0.27f);
        items.renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffers, chamber.getLevel(), 0);
        pose.popPose();
    }

    /** Beam line through the sphere and a glow at the target that grows until the collision. */
    private static void beam(IonInjectorBlockEntity injector, float partialTicks, float charge, float level, Glow glow) {
        BeamTrack track = injector.track();
        int cell = track == null ? -1 : track.chamber();
        if (cell < 0) {
            return;
        }
        BeamLight light = injector.light(partialTicks);
        Direction direction = track.ring.direction(cell);
        for (int i = 0; i < BEAM_PARTS; i++) {
            float from = 0.1f + 0.8f * i / BEAM_PARTS;
            float to = 0.1f + 0.8f * (i + 1) / BEAM_PARTS;
            light.at(cell + (from + to) / 2);
            float ax = 0.5f + direction.getStepX() * (from - 0.5f);
            float az = 0.5f + direction.getStepZ() * (from - 0.5f);
            float bx = 0.5f + direction.getStepX() * (to - 0.5f);
            float bz = 0.5f + direction.getStepZ() * (to - 0.5f);
            float white = (0.25f + 0.6f * light.core) * level;
            glow.strip(ax, 0.5f, az, bx, 0.5f, bz, 0.12f, light.red * 0.9f + 0.1f, light.green * 0.9f + 0.02f, light.blue * 0.9f + 0.08f);
            glow.strip(ax, 0.5f, az, bx, 0.5f, bz, 0.045f, light.red * 0.5f + white, light.green * 0.5f + white, light.blue * 0.5f + white);
        }
        float beat = 1 + 0.12f * Mth.sin((float) injector.travel(partialTicks) * 1.3f);
        float power = (0.25f + 0.75f * charge) * level * beat;
        glow.sprite(Glow.Sprite.SOFT, 0.5f, 0.5f, 0.5f, 0.18f + 0.42f * charge, 0, 0.64f * power, 0.42f * power, 0.88f * power);
        glow.sprite(Glow.Sprite.SOFT, 0.5f, 0.5f, 0.5f, 0.10f + 0.22f * charge, 0, power, power, power);
    }

    /** Flash, a pink ring across the beam and a wider one along the floor. A caught atom gives them its own colour. */
    private static void burst(CollisionChamberBlockEntity chamber, float t, boolean alongX, Glow glow) {
        Element element = chamber.burstElement();
        int color = element == null ? 0x8FA8FF : element.color;
        float r = (color >> 16 & 255) / 255f;
        float g = (color >> 8 & 255) / 255f;
        float b = (color & 255) / 255f;
        float fade = (1 - t) * (1 - t);
        float grow = 1 - (1 - t) * (1 - t) * (1 - t);
        Vector3f up = new Vector3f(0, 1, 0);
        Vector3f along = alongX ? new Vector3f(1, 0, 0) : new Vector3f(0, 0, 1);
        Vector3f across = alongX ? new Vector3f(0, 0, 1) : new Vector3f(1, 0, 0);
        float strength = element == null ? 0.7f : 1.3f;
        float ring = fade * strength;
        glow.ring(0.5f, 0.5f, 0.5f, across, up, 0.4f + 2.3f * grow, 0.45f, (0.5f + r * 0.5f) * ring, (0.08f + g * 0.5f) * ring, (0.4f + b * 0.5f) * ring);
        float late = Math.max(0, t - 0.12f) / 0.88f;
        if (late > 0) {
            float lateFade = (1 - late) * (1 - late) * strength;
            float radius = 0.3f + 3.1f * (1 - (1 - late) * (1 - late) * (1 - late));
            glow.ring(0.5f, 0.5f, 0.5f, across, along, radius, 0.4f, (0.06f + r * 0.4f) * lateFade, (0.48f + g * 0.4f) * lateFade, (0.6f + b * 0.4f) * lateFade);
        }
        glow.sprite(Glow.Sprite.SOFT, 0.5f, 0.5f, 0.5f, 0.7f + 1.3f * grow, 0.8f, fade * strength, 0.7f * fade * strength, 0.93f * fade * strength);
        float star = (1 - t) * fade * strength;
        glow.sprite(Glow.Sprite.FLARE, 0.5f, 0.5f, 0.5f, 0.9f + 1.1f * grow, 0.85f, (0.7f + r * 0.3f) * star, (0.7f + g * 0.3f) * star, (0.7f + b * 0.3f) * star);
        // The floor takes the light too, this hides the edge where the flash cuts into it.
        float floor = fade * 0.55f * strength;
        float size = 1.6f + 1.2f * grow;
        glow.vertex(0.5f - size, 0.015f, 0.5f - size, Glow.Sprite.SOFT, 0, 0, floor, floor * 0.7f, floor * 0.93f);
        glow.vertex(0.5f - size, 0.015f, 0.5f + size, Glow.Sprite.SOFT, 0, 1, floor, floor * 0.7f, floor * 0.93f);
        glow.vertex(0.5f + size, 0.015f, 0.5f + size, Glow.Sprite.SOFT, 1, 1, floor, floor * 0.7f, floor * 0.93f);
        glow.vertex(0.5f + size, 0.015f, 0.5f - size, Glow.Sprite.SOFT, 1, 0, floor, floor * 0.7f, floor * 0.93f);
    }
}
