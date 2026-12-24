package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.Constants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Cloud that slows down, grows and fades. Its sprites are taken from the particle atlas directly. */
public class GasParticle extends TextureSheetParticle {
    private static final int FRAMES = 6;
    private static final ResourceLocation[] SPRITES = new ResourceLocation[FRAMES];

    static {
        for (int i = 0; i < FRAMES; i++) {
            SPRITES[i] = Constants.id("gas_" + i);
        }
    }

    private final TextureAtlas atlas = (TextureAtlas) Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES);
    private final float lift;
    private final float startSize;
    private final float strength;
    private int frame = -1;

    private GasParticle(GasParticleOptions options, ClientLevel level, double x, double y, double z, double speedX, double speedY, double speedZ) {
        super(level, x, y, z, speedX, speedY, speedZ);
        xd = speedX;
        yd = speedY;
        zd = speedZ;
        lift = options.lift();
        startSize = 0.11F * options.size() * (0.8F + random.nextFloat() * 0.4F);
        strength = 0.55F + random.nextFloat() * 0.2F;
        friction = 0.9F;
        lifetime = 14 + random.nextInt(14);
        roll = oRoll = random.nextInt(4) * Mth.HALF_PI;
        float shade = 0.88F + random.nextFloat() * 0.12F;
        setColor(shade * (options.color() >> 16 & 255) / 255F, shade * (options.color() >> 8 & 255) / 255F, shade * (options.color() & 255) / 255F);
        update();
    }

    public static Particle create(GasParticleOptions options, ClientLevel level, double x, double y, double z, double speedX, double speedY, double speedZ) {
        return new GasParticle(options, level, x, y, z, speedX, speedY, speedZ);
    }

    private void update() {
        float progress = age / (float) lifetime;
        alpha = strength * (1 - progress * progress);
        int next = Math.min(FRAMES - 1, (int) (progress * FRAMES));
        if (next != frame) {
            frame = next;
            setSprite(sprite(next));
        }
    }

    private TextureAtlasSprite sprite(int index) {
        return atlas.getSprite(SPRITES[index]);
    }

    @Override
    public void tick() {
        super.tick();
        yd += lift;
        update();
    }

    @Override
    public float getQuadSize(float partialTicks) {
        return startSize * (1 + 2.6F * Mth.sqrt((age + partialTicks) / lifetime));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
