package com.chesy.atomworks.content.bomb;

import com.chesy.atomworks.registry.ModSounds;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** What a player sees and hears of a blast. Client only. */
final class BlastEffects {
    private static final int FLASH_TICKS = 70;
    private static final float QUIET_FLASH = 0.25f;
    /** Blocks that sound travels per tick, the boom comes after the light. */
    private static final double SOUND_SPEED = 17;
    private static final double HEARD_DISTANCE = 768;

    private static final class Boom {
        private final Vec3 center;
        private final int radius;
        private int age;

        private Boom(Vec3 center, int radius) {
            this.center = center;
            this.radius = radius;
        }
    }

    private static final List<Boom> BOOMS = new ArrayList<>();
    private static int flash;
    private static float flashPower;

    private BlastEffects() {
    }

    static void start(BlastPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        Vec3 center = Vec3.atCenterOf(payload.center());
        BOOMS.add(new Boom(center, payload.radius()));
        double distance = minecraft.gameRenderer.getMainCamera().getPosition().distanceTo(center);
        flash = FLASH_TICKS;
        flashPower = (float) Mth.clamp(1.25 - distance / (payload.radius() * 12), 0.2, 1);
        if (minecraft.options.hideLightningFlash().get()) {
            flashPower *= QUIET_FLASH;
        }
        cloud(minecraft, minecraft.level, center, payload.radius());
    }

    static void tick(Minecraft minecraft) {
        if (minecraft.level == null) {
            BOOMS.clear();
            flash = 0;
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }
        if (flash > 0) {
            flash--;
        }
        BOOMS.removeIf(boom -> sound(minecraft, boom));
    }

    private static boolean sound(Minecraft minecraft, Boom boom) {
        double distance = minecraft.gameRenderer.getMainCamera().getPosition().distanceTo(boom.center);
        if (boom.age++ < distance / SOUND_SPEED) {
            return false;
        }
        float volume = (float) Math.max(0.15, 1 - distance / HEARD_DISTANCE);
        float pitch = (float) Mth.clamp(1.05 - distance / 1500, 0.7, 1.05);
        minecraft.getSoundManager().play(new SimpleSoundInstance(ModSounds.NUCLEAR_BLAST.get().getLocation(), SoundSource.BLOCKS, volume, pitch, SoundInstance.createUnseededRandom(), false, 0,
            SoundInstance.Attenuation.NONE, 0, 0, 0, true));
        return true;
    }

    /** White light that fades out, almost everything is white in the first moment. */
    static void flash(GuiGraphics graphics, DeltaTracker time) {
        if (flash <= 0) {
            return;
        }
        float left = Mth.clamp((flash - time.getGameTimeDeltaPartialTick(false)) / FLASH_TICKS, 0, 1);
        int alpha = (int) (255 * flashPower * left * left);
        if (alpha > 3) {
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), FastColor.ARGB32.color(alpha, 255, 250, 232));
        }
    }

    private static void cloud(Minecraft minecraft, ClientLevel level, Vec3 center, int radius) {
        float density = switch (minecraft.options.particles().get()) {
            case ALL -> 1;
            case DECREASED -> 0.6f;
            case MINIMAL -> 0.3f;
        };
        RandomSource random = level.random;
        for (BlastParticle.Shape shape : BlastParticle.Shape.values()) {
            for (int i = 0; i < shape.count * density; i++) {
                minecraft.particleEngine.add(new BlastParticle(level, center, radius, shape, random));
            }
        }
    }
}
