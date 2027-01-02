package com.chesy.atomworks.content.bomb;

import com.chesy.atomworks.Constants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** One puff of the mushroom cloud. Its place only depends on its age, so the whole cloud keeps its shape. */
final class BlastParticle extends TextureSheetParticle {
    /** Parts of the cloud. */
    enum Shape {
        FIREBALL(90, 90), STEM(190, 760), CAP(330, 800), SKIRT(70, 640), WAVE(150, 110);

        final int count;
        private final int lifetime;

        Shape(int count, int lifetime) {
            this.count = count;
            this.lifetime = lifetime;
        }
    }

    /** Without fog, the cloud is much higher than the view distance of most players. */
    private static final ParticleRenderType CLOUD = new ParticleRenderType() {
        @Override
        public BufferBuilder begin(Tesselator tesselator, TextureManager textures) {
            RenderSystem.depthMask(true);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, InventoryMenu.BLOCK_ATLAS);
            return tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public String toString() {
            return "ATOMWORKS_BLAST";
        }
    };

    private static final int[] HOT = {0xFFFFFBE8, 0xFFFFE08A, 0xFFFF9A35, 0xFFC8481C, 0xFF5B3A30};
    private static final int VARIANTS = 3;
    private static final float RISE_TICKS = 170;

    private final Vec3 center;
    private final int radius;
    private final Shape shape;
    private final float angle;
    private final float turn;
    private final float spread;
    private final float height;
    private final float size;
    private final float cooling;
    private final int smoke;

    BlastParticle(ClientLevel level, Vec3 center, int radius, Shape shape, RandomSource random) {
        super(level, center.x, center.y, center.z);
        this.center = center;
        this.radius = radius;
        this.shape = shape;
        angle = random.nextFloat() * Mth.TWO_PI;
        turn = random.nextFloat() * Mth.TWO_PI;
        spread = random.nextFloat();
        height = random.nextFloat();
        size = 0.75f + 0.5f * random.nextFloat();
        cooling = 0.7f + 0.7f * random.nextFloat();
        int grey = 0x8A + random.nextInt(0x30);
        smoke = FastColor.ARGB32.color(255, grey, grey * 94 / 100, grey * 87 / 100);
        lifetime = (int) (shape.lifetime * (0.8f + 0.2f * random.nextFloat()));
        hasPhysics = false;
        roll = oRoll = random.nextInt(4) * Mth.HALF_PI;
        setSprite(Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(Constants.id("block/blast_cloud_" + random.nextInt(VARIANTS))));
        place();
        xo = x;
        yo = y;
        zo = z;
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        place();
    }

    private static float ease(float ticks, float length) {
        return 1 - (float) Math.exp(-ticks / length);
    }

    private void place() {
        float r = radius;
        float rise = ease(age, RISE_TICKS);
        float top = r * (0.35f + 1.75f * rise);
        float wide;
        float up;
        float puff;
        switch (shape) {
            case FIREBALL -> {
                float ball = r * 0.62f * ease(age, 9) * (float) Math.cbrt(spread);
                wide = ball * Mth.sin(turn);
                up = ball * Mth.cos(turn) + r * 0.9f * ease(age, 110);
                puff = r * 0.2f * ease(age + 2, 6);
            }
            case STEM -> {
                float way = Math.min(1, height * (0.15f + 1.1f * ease(age, 110)));
                float waist = 1 - 0.55f * Mth.sin(Mth.clamp(way, 0, 1) * Mth.PI);
                wide = r * (0.1f + 0.2f * waist) * Mth.sqrt(spread) * (1 + 0.5f * ease(age, 500));
                up = way * top - 0.25f * r * (1 - way);
                puff = r * 0.13f * ease(age + 4, 14);
            }
            case CAP -> {
                float ring = r * (0.22f + 0.62f * ease(age, 150) + 0.12f * ease(age, 700));
                float thick = r * (0.3f + 0.16f * rise) * Mth.sqrt(spread);
                float roll = turn - age * 0.022f * (1.2f - rise);
                wide = ring + thick * Mth.cos(roll);
                if (height < 0.3f) {
                    wide *= height / 0.3f;
                }
                up = top + thick * 0.72f * Mth.sin(roll) + r * 0.16f * (1 - wide / (ring + thick + 0.01f));
                puff = r * (0.17f + 0.07f * rise);
            }
            case SKIRT -> {
                wide = r * (0.35f + 0.5f * ease(age, 200)) * (0.85f + 0.3f * spread);
                up = top * 0.55f + r * 0.08f * Mth.sin(turn);
                puff = r * 0.1f * ease(Math.max(0, age - 60), 60);
            }
            default -> {
                wide = r * 2.6f * ease(age, 40) * (0.9f + 0.1f * spread);
                up = r * 0.06f * height * ease(age, 20) + 0.6f;
                puff = r * 0.11f * ease(age + 2, 12);
            }
        }
        float swing = angle + age * 0.0012f;
        setPos(center.x + Mth.cos(swing) * wide, center.y + up, center.z + Mth.sin(swing) * wide);
        float left = 1 - age / (float) lifetime;
        quadSize = Math.max(0.01f, puff * size * Math.min(1, left * 4));
        alpha = Math.min(1, left * 5);
        color(up / (top + 0.01f));
    }

    /** First white, then fire, then smoke. The inside of the cap stays hot for longer. */
    private void color(float relative) {
        float heat = (float) Math.exp(-age / (shape == Shape.WAVE || shape == Shape.SKIRT ? 12f : 95f) * cooling);
        if (shape == Shape.CAP) {
            heat = Math.min(1, heat * (1.35f - 0.6f * spread));
        }
        float step = (1 - heat) * HOT.length;
        int index = Math.min(HOT.length - 1, (int) step);
        int now = FastColor.ARGB32.lerp(Mth.clamp(step - index, 0, 1), HOT[index], index + 1 < HOT.length ? HOT[index + 1] : smoke);
        if (index == HOT.length - 1) {
            now = FastColor.ARGB32.lerp(Mth.clamp((step - index) * 1.6f, 0, 1), HOT[index], smoke);
        }
        float shade = shape == Shape.CAP || shape == Shape.STEM ? Mth.lerp(1 - heat, 1, Mth.clamp(0.62f + 0.38f * relative, 0.55f, 1)) : 1;
        // Glows while it is hot, later it takes the light of the sky.
        shade *= Math.max((float) Math.exp(-age / 200f), level.getSkyDarken(1));
        setColor(FastColor.ARGB32.red(now) / 255f * shade, FastColor.ARGB32.green(now) / 255f * shade, FastColor.ARGB32.blue(now) / 255f * shade);
    }

    /** NeoForge asks for it to hide particles outside of the view. */
    public AABB getRenderBoundingBox(float partialTicks) {
        return AABB.ofSize(new Vec3(x, y, z), quadSize * 3, quadSize * 3, quadSize * 3);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return CLOUD;
    }

    @Override
    protected int getLightColor(float partialTicks) {
        return LightTexture.FULL_BRIGHT;
    }
}
