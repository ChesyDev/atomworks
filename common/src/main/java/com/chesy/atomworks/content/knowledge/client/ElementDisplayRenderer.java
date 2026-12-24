package com.chesy.atomworks.content.knowledge.client;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.content.knowledge.ElementDisplayBlock;
import com.chesy.atomworks.content.knowledge.ElementDisplayBlockEntity;
import com.chesy.atomworks.element.Element;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** Light, writing and the turning sample behind the glass. Far away only the light and the symbol are left. */
public class ElementDisplayRenderer implements BlockEntityRenderer<ElementDisplayBlockEntity> {
    private static final RenderType GLOW = RenderType.text(Constants.id("textures/effect/element_display.png"));
    private static final int DETAIL_DISTANCE = 20;
    private static final int VIEW_DISTANCE = 72;
    /** Height above the wall in block pixels. */
    private static final float GLOW_Z = 1.12F;
    private static final float TEXT_Z = 1.34F;
    private static final float SAMPLE_Z = 1.95F;
    /** The sample is pressed flat, otherwise its corners would stick through the glass while it turns. */
    private static final float SAMPLE_DEPTH = 0.2F;

    private final Font font;
    private final ItemRenderer items;

    public ElementDisplayRenderer(BlockEntityRendererProvider.Context context) {
        font = context.getFont();
        items = context.getItemRenderer();
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public boolean shouldRender(ElementDisplayBlockEntity entity, Vec3 camera) {
        if (entity.element() == null || !BlockEntityRenderer.super.shouldRender(entity, camera)) {
            return false;
        }
        Direction front = ElementDisplayBlock.front(entity.getBlockState());
        BlockPos pos = entity.getBlockPos();
        double side = (camera.x - pos.getX() - 0.5) * front.getStepX() + (camera.y - pos.getY() - 0.5) * front.getStepY() + (camera.z - pos.getZ() - 0.5) * front.getStepZ();
        return side > -0.4;
    }

    @Override
    public void render(ElementDisplayBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Element element = entity.element();
        if (element == null) {
            return;
        }
        float flash = entity.flash(partialTicks);
        pose.pushPose();
        orient(entity.getBlockState(), pose);
        drawGlow(pose, buffers, element, flash);
        DisplayWriting.Pen pen = pen(pose, buffers);
        DisplayWriting.symbol(pen, element, flash);
        Minecraft minecraft = Minecraft.getInstance();
        // Ponder scenes have their own level, there the camera of the player means nothing.
        if (entity.getLevel() != minecraft.level || minecraft.gameRenderer.getMainCamera().getPosition().closerThan(Vec3.atCenterOf(entity.getBlockPos()), DETAIL_DISTANCE)) {
            DisplayWriting.details(pen, element, TableView.name(element));
            drawSample(entity, partialTicks, pose, buffers);
        }
        pose.popPose();
    }

    /** Turns the space so that x points right, y up and z out of the glass, one unit is a block pixel and the origin the lower left corner. */
    private static void orient(BlockState state, PoseStack pose) {
        Direction right = ElementDisplayBlock.right(state);
        Direction top = ElementDisplayBlock.top(state);
        Direction front = ElementDisplayBlock.front(state);
        Matrix3f axes = new Matrix3f(right.getStepX(), right.getStepY(), right.getStepZ(), top.getStepX(), top.getStepY(), top.getStepZ(), front.getStepX(), front.getStepY(), front.getStepZ());
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf().setFromNormalized(axes));
        pose.translate(-0.5F, -0.5F, -0.5F);
        pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
    }

    private static void drawGlow(PoseStack pose, MultiBufferSource buffers, Element element, float flash) {
        int color = Colors.alpha(Colors.mix(Colors.of(element.category), GuiCanvas.WHITE, flash * 0.7F), 0.8F + 0.2F * flash);
        VertexConsumer consumer = buffers.getBuffer(GLOW);
        Matrix4f matrix = pose.last().pose();
        vertex(consumer, matrix, 2, 14, color, 0, 0);
        vertex(consumer, matrix, 2, 2, color, 0, 1);
        vertex(consumer, matrix, 14, 2, color, 1, 1);
        vertex(consumer, matrix, 14, 14, color, 1, 0);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, float x, float y, int color, float u, float v) {
        consumer.addVertex(matrix, x, y, GLOW_Z).setColor(color).setUv(u, v).setLight(LightTexture.FULL_BRIGHT);
    }

    private DisplayWriting.Pen pen(PoseStack pose, MultiBufferSource buffers) {
        return new DisplayWriting.Pen() {
            @Override
            public int width(GuiCanvas.Face face, String text) {
                return font.width(face.apply(text));
            }

            @Override
            public void write(GuiCanvas.Face face, String text, float x, float y, float scale, int color) {
                pose.pushPose();
                pose.translate(x, y, TEXT_Z);
                pose.scale(scale, -scale, scale);
                font.drawInBatch(face.apply(text), 0, face.shift, color, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
                pose.popPose();
            }
        };
    }

    private void drawSample(ElementDisplayBlockEntity entity, float partialTicks, PoseStack pose, MultiBufferSource buffers) {
        ItemStack stack = entity.sample();
        boolean block = items.getModel(stack, entity.getLevel(), null, 0).isGui3d();
        float size = DisplayWriting.SAMPLE_SIZE * (block ? 1.45F : 1);
        float time = entity.getLevel().getGameTime() % 24000 + partialTicks;
        pose.pushPose();
        pose.translate(DisplayWriting.SAMPLE_X, DisplayWriting.SAMPLE_Y + Math.sin(time * 0.05F + entity.element().number) * 0.18F, SAMPLE_Z);
        pose.scale(size, size, size * SAMPLE_DEPTH);
        pose.mulPose(Axis.YP.rotationDegrees((time * 1.6F + entity.element().number * 37) % 360));
        items.renderStatic(stack, ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffers, entity.getLevel(), 0);
        pose.popPose();
    }
}
