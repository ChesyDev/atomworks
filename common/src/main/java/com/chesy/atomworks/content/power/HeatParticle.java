package com.chesy.atomworks.content.power;

import com.chesy.atomworks.Constants;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Sparks and hot air. They change colour and size over their life and glow in the dark. Added directly to the particle engine, so they need no particle type. */
final class HeatParticle extends TextureSheetParticle {
    private static final ResourceLocation HAZE = Constants.id("block/power_haze");
    private static final ResourceLocation SPARK = Constants.id("block/power_spark");
    private static final double RANGE = 32;

    private final int from;
    private final int to;
    private final float startSize;
    private final float endSize;
    private final float peak;

    private HeatParticle(ClientLevel level, ResourceLocation sprite, Vec3 pos, Vec3 speed, int from, int to, float startSize, float endSize, float peak, int lifetime) {
        super(level, pos.x, pos.y, pos.z);
        this.from = from;
        this.to = to;
        this.startSize = startSize;
        this.endSize = endSize;
        this.peak = peak;
        this.lifetime = lifetime;
        friction = 0.94f;
        hasPhysics = false;
        roll = oRoll = random.nextInt(4) * Mth.HALF_PI;
        setParticleSpeed(speed.x, speed.y, speed.z);
        setSprite(Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(sprite));
    }

    /** Soft puff of hot air. */
    static void haze(Level level, Vec3 pos, Vec3 speed, int from, int to, float size, float alpha, int lifetime) {
        add(level, HAZE, pos, speed, from, to, size, size * 2.6f, alpha, lifetime);
    }

    static void spark(Level level, Vec3 pos, Vec3 speed, int from, int to, float size, int lifetime) {
        add(level, SPARK, pos, speed, from, to, size, size * 0.3f, 1, lifetime);
    }

    private static void add(Level level, ResourceLocation sprite, Vec3 pos, Vec3 speed, int from, int to, float startSize, float endSize, float peak, int lifetime) {
        Minecraft minecraft = Minecraft.getInstance();
        ParticleStatus status = minecraft.options.particles().get();
        if (!(level instanceof ClientLevel client) || status == ParticleStatus.MINIMAL || status == ParticleStatus.DECREASED && level.random.nextInt(3) != 0
            || !minecraft.gameRenderer.getMainCamera().getPosition().closerThan(pos, RANGE)) {
            return;
        }
        minecraft.particleEngine.add(new HeatParticle(client, sprite, pos, speed, from, to, startSize, endSize, peak, lifetime));
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        float life = Mth.clamp((age + partialTicks) / lifetime, 0, 1);
        int color = FastColor.ARGB32.lerp(life, 0xFF000000 | from, 0xFF000000 | to);
        setColor(FastColor.ARGB32.red(color) / 255f, FastColor.ARGB32.green(color) / 255f, FastColor.ARGB32.blue(color) / 255f);
        alpha = peak * Math.min(1, life * 6) * (1 - life * life);
        quadSize = Mth.lerp(life, startSize, endSize);
        super.render(buffer, camera, partialTicks);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.TERRAIN_SHEET;
    }

    @Override
    protected int getLightColor(float partialTicks) {
        return LightTexture.FULL_BRIGHT;
    }
}
