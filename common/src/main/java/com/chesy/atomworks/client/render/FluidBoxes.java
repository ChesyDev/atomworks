package com.chesy.atomworks.client.render;

import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.fluid.FluidKind;
import com.chesy.atomworks.platform.ClientServices;
import com.chesy.atomworks.storage.MachineTank;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.material.Fluid;
import org.joml.Matrix4f;

/** Draws fluids inside machines. All coordinates are in blocks, a box may not be larger than one block per side. */
public final class FluidBoxes {
    private FluidBoxes() {
    }

    /** Liquids fill the box from below, gases fill all of it and get denser with the amount. */
    public static void tank(MachineTank tank, float x0, float y0, float z0, float x1, float y1, float z1, PoseStack pose, MultiBufferSource buffers, int light) {
        if (tank.isEmpty()) {
            return;
        }
        boolean gas = ChemicalFluid.isGas(tank.fluid());
        float top = gas ? y1 : y0 + (y1 - y0) * Math.max(tank.fill(), 0.04f);
        box(tank.fluid(), x0, y0, z0, x1, top, z1, gas ? 0.25f + 0.75f * tank.fill() : 1, pose, buffers, light);
    }

    public static void box(Fluid fluid, float x0, float y0, float z0, float x1, float y1, float z1, float alpha, PoseStack pose, MultiBufferSource buffers, int light) {
        TextureAtlasSprite sprite = ClientServices.CLIENT.fluidSprite(fluid, false);
        int color = ClientServices.CLIENT.fluidColor(fluid);
        FluidDefinition definition = ChemicalFluid.definitionOf(fluid);
        if (definition != null && (definition.kind() == FluidKind.MOLTEN || definition.radioactive())) {
            light = LightTexture.FULL_BRIGHT;
        }
        VertexConsumer consumer = buffers.getBuffer(RenderType.translucentMovingBlock());
        int argb = (Math.round(((color >>> 24) & 255) * alpha) << 24) | (color & 0xFFFFFF);
        for (Direction side : Direction.values()) {
            face(consumer, pose, sprite, side, x0, y0, z0, x1, y1, z1, argb, light);
        }
    }

    /** Larger box that is drawn from pieces of one block. It is drawn before glass blocks, so it can be seen through them. */
    public static void pool(Fluid fluid, float x0, float y0, float z0, float x1, float y1, float z1, PoseStack pose, MultiBufferSource buffers, int light) {
        TextureAtlasSprite sprite = ClientServices.CLIENT.fluidSprite(fluid, false);
        int color = ClientServices.CLIENT.fluidColor(fluid);
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucentCull(InventoryMenu.BLOCK_ATLAS));
        for (float x = x0; x < x1; x++) {
            for (float y = y0; y < y1; y++) {
                for (float z = z0; z < z1; z++) {
                    float right = Math.min(x + 1, x1), top = Math.min(y + 1, y1), back = Math.min(z + 1, z1);
                    for (Direction side : Direction.values()) {
                        boolean outside = switch (side) {
                            case DOWN -> y == y0;
                            case UP -> top == y1;
                            case NORTH -> z == z0;
                            case SOUTH -> back == z1;
                            case WEST -> x == x0;
                            case EAST -> right == x1;
                        };
                        if (outside) {
                            face(consumer, pose, sprite, side, x, y, z, right, top, back, color, light);
                        }
                    }
                }
            }
        }
    }

    private static void face(VertexConsumer consumer, PoseStack pose, TextureAtlasSprite sprite, Direction side, float x0, float y0, float z0, float x1, float y1, float z1, int color, int light) {
        float width = side.getAxis() == Direction.Axis.X ? z1 - z0 : x1 - x0;
        float height = side.getAxis() == Direction.Axis.Y ? z1 - z0 : y1 - y0;
        float u0 = sprite.getU(0);
        float u1 = sprite.getU(Math.min(1, width));
        float v0 = sprite.getV(0);
        float v1 = sprite.getV(Math.min(1, height));
        float[][] corners = switch (side) {
            case UP -> new float[][]{{x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}};
            case DOWN -> new float[][]{{x0, y0, z1}, {x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}};
            case NORTH -> new float[][]{{x1, y1, z0}, {x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}};
            case SOUTH -> new float[][]{{x0, y1, z1}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}};
            case WEST -> new float[][]{{x0, y1, z0}, {x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}};
            case EAST -> new float[][]{{x1, y1, z1}, {x1, y0, z1}, {x1, y0, z0}, {x1, y1, z0}};
        };
        float[][] uvs = {{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}};
        Matrix4f matrix = pose.last().pose();
        for (int i = 0; i < 4; i++) {
            consumer.addVertex(matrix, corners[i][0], corners[i][1], corners[i][2])
                .setColor(color)
                .setUv(uvs[i][0], uvs[i][1])
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose.last(), side.getStepX(), side.getStepY(), side.getStepZ());
        }
    }
}
