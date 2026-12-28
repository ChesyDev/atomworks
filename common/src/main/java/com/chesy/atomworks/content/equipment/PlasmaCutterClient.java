package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.client.render.GlowRenderType;
import com.chesy.atomworks.event.ClientEvents;
import com.chesy.atomworks.mixin.equipment.LevelRendererAccessor;
import com.chesy.atomworks.registry.ModSounds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;

/** Beam, sparks and turning coil of the plasma cutter. */
public final class PlasmaCutterClient {
    private static final PartialModel COIL = PartialModel.of(Constants.id("item/plasma_cutter/coil"));
    private static final PartialModel PLASMA = PartialModel.of(Constants.id("item/plasma_cutter/plasma"));
    /** Tip of the nozzle and axis of the coil in model pixels. */
    private static final Vector3f NOZZLE = new Vector3f(8 / 16F, 8.5F / 16F, -3 / 16F);
    private static final float AXIS_Y = 8.5F / 16F;
    private static final AABB CUBE = new AABB(BlockPos.ZERO);
    private static final int ARGON_GLOW = 0x5F6EFF;
    private static final int HYDROGEN_GLOW = 0x58CCFF;

    private static final PlayerLoop.Source CRACKLE = new PlayerLoop.Source() {
        @Override
        public float volume(Player player) {
            return target(player) != null ? 0.35F : 0;
        }

        @Override
        public float pitch(Player player) {
            return 1.4F;
        }
    };

    private PlasmaCutterClient() {
    }

    static void init() {
        ClientEvents.TICK.add(PlasmaCutterClient::tick);
        ClientEvents.SETUP.add(() -> ItemParts.register(EquipmentContent.PLASMA_CUTTER.get(), PlasmaCutterClient::renderParts));
    }

    /** Block the player cuts right now, null while the beam is off. */
    @Nullable
    private static BlockHitResult target(LivingEntity holder) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(holder instanceof Player player) || !PlasmaCutterItem.hasGas(player.getMainHandItem()) || !(player.getMainHandItem().getItem() instanceof PlasmaCutterItem)) {
            return null;
        }
        if (player == minecraft.player) {
            return minecraft.options.keyAttack.isDown() && minecraft.screen == null && minecraft.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? hit : null;
        }
        BlockDestructionProgress progress = ((LevelRendererAccessor) minecraft.levelRenderer).atomworks$getDestroyingBlocks().get(player.getId());
        if (progress == null) {
            return null;
        }
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = AABB.clip(List.of(CUBE), eye, eye.add(player.getLookAngle().scale(8)), progress.getPos());
        return hit != null ? hit : new BlockHitResult(Vec3.atCenterOf(progress.getPos()), Direction.UP, progress.getPos(), false);
    }

    private static void renderParts(ItemParts.Context context) {
        PoseStack pose = context.pose();
        BlockHitResult target = context.holder() == null ? null : target(context.holder());
        float time = AnimationTickHolder.getRenderTime();
        boolean loaded = PlasmaCutterItem.hasGas(context.stack());
        pose.pushPose();
        pose.translate(0.5F, AXIS_Y, 0.5F);
        pose.mulPose(Axis.ZP.rotationDegrees(context.holder() == null ? 0 : time * (target != null ? 34 : loaded ? 3 : 0) % 360));
        pose.translate(-0.5F, -AXIS_Y, -0.5F);
        context.draw(COIL, false);
        pose.popPose();
        if (loaded) {
            context.draw(PLASMA, true);
        }
        if (target != null) {
            beam(context, target.getLocation(), time);
        }
    }

    /** Core and glow as strips that always face the camera. The pose already ends in camera space, in the first person as well. */
    private static void beam(ItemParts.Context context, Vec3 target, float time) {
        Minecraft minecraft = Minecraft.getInstance();
        Vector3f start = context.pose().last().pose().transformPosition(NOZZLE, new Vector3f());
        Camera camera = minecraft.gameRenderer.getMainCamera();
        Vector3f end = target.subtract(camera.getPosition()).toVector3f().rotateY((camera.getYRot() + 180) * Mth.DEG_TO_RAD).rotateX(camera.getXRot() * Mth.DEG_TO_RAD);
        float near = context.display().firstPerson() ? 0.45F : 1;
        VertexConsumer buffer = context.buffers().getBuffer(GlowRenderType.GLOW);
        int color = PlasmaCutterItem.isHydrogen(context.stack()) ? HYDROGEN_GLOW : ARGON_GLOW;
        float flicker = 0.85F + 0.15F * Mth.sin(time * 2.3F) * Mth.sin(time * 1.1F + 1);
        strip(buffer, start, end, 0.13F * near * flicker, 0.10F * flicker, color, 70, time, 0);
        strip(buffer, start, end, 0.055F * near, 0.05F, color, 150, time, 0.018F * near);
        strip(buffer, start, end, 0.022F * near, 0.02F, 0xF2F6FF, 255, time, 0.012F * near);
    }

    private static void strip(VertexConsumer buffer, Vector3f start, Vector3f end, float startWidth, float endWidth, int color, int alpha, float time, float shake) {
        int parts = shake == 0 ? 1 : 7;
        Vector3f way = new Vector3f(end).sub(start);
        Vector3f side = new Vector3f(way).cross(start).normalize();
        if (!side.isFinite()) {
            return;
        }
        Vector3f up = new Vector3f(way).cross(side).normalize();
        Vector3f from = new Vector3f(start);
        for (int i = 1; i <= parts; i++) {
            float progress = i / (float) parts;
            Vector3f to = new Vector3f(way).mul(progress).add(start);
            if (i < parts) {
                to.add(new Vector3f(side).mul(shake * Mth.sin(time * 5.1F + i * 2.4F))).add(new Vector3f(up).mul(shake * Mth.cos(time * 4.3F + i * 1.9F)));
            }
            Vector3f a = new Vector3f(side).mul(Mth.lerp((i - 1) / (float) parts, startWidth, endWidth));
            Vector3f b = new Vector3f(side).mul(Mth.lerp(progress, startWidth, endWidth));
            half(buffer, from, to, a, b, color, alpha);
            half(buffer, from, to, a.negate(), b.negate(), color, alpha);
            from = to;
        }
    }

    /** From the bright middle line to a transparent edge, visible from both sides. */
    private static void half(VertexConsumer buffer, Vector3f from, Vector3f to, Vector3f a, Vector3f b, int color, int alpha) {
        Vector3f outerFrom = new Vector3f(from).add(a);
        Vector3f outerTo = new Vector3f(to).add(b);
        int bright = alpha << 24 | color;
        triangle(buffer, from, bright, to, bright, outerTo, color);
        triangle(buffer, from, bright, outerTo, color, outerFrom, color);
    }

    private static void triangle(VertexConsumer buffer, Vector3f a, int colorA, Vector3f b, int colorB, Vector3f c, int colorC) {
        buffer.vertex(a.x, a.y, a.z).color(colorA).endVertex();
        buffer.vertex(b.x, b.y, b.z).color(colorB).endVertex();
        buffer.vertex(c.x, c.y, c.z).color(colorC).endVertex();
        buffer.vertex(a.x, a.y, a.z).color(colorA).endVertex();
        buffer.vertex(c.x, c.y, c.z).color(colorC).endVertex();
        buffer.vertex(b.x, b.y, b.z).color(colorB).endVertex();
    }

    private static void tick(Minecraft minecraft) {
        if (minecraft.level == null || minecraft.isPaused()) {
            return;
        }
        for (AbstractClientPlayer player : minecraft.level.players()) {
            BlockHitResult hit = player.getMainHandItem().getItem() instanceof PlasmaCutterItem ? target(player) : null;
            if (hit != null) {
                spark(minecraft, hit);
                PlayerLoop.play(player, ModSounds.ARC_CRACKLE.get(), CRACKLE);
            }
        }
    }

    private static void spark(Minecraft minecraft, BlockHitResult hit) {
        RandomSource random = minecraft.level.random;
        Vec3 pos = hit.getLocation();
        Vec3 out = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
        for (int i = 0; i < 3; i++) {
            Vec3 speed = out.scale(0.1 + 0.15 * random.nextFloat()).add(random.triangle(0, 0.18), random.triangle(0.05, 0.18), random.triangle(0, 0.18));
            minecraft.level.addParticle(i == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.ELECTRIC_SPARK, pos.x + out.x * 0.02, pos.y + out.y * 0.02, pos.z + out.z * 0.02,
                i == 0 ? speed.x * 0.4 : speed.x * 4, i == 0 ? speed.y * 0.4 : speed.y * 4, i == 0 ? speed.z * 0.4 : speed.z * 4);
        }
        if (random.nextInt(4) == 0) {
            minecraft.level.addParticle(ParticleTypes.SMOKE, pos.x, pos.y, pos.z, out.x * 0.03, 0.03, out.z * 0.03);
        }
        if (random.nextInt(9) == 0) {
            minecraft.level.addParticle(ParticleTypes.LAVA, pos.x, pos.y, pos.z, 0, 0, 0);
        }
    }
}
