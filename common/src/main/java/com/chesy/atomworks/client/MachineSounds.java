package com.chesy.atomworks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Looping sounds of running machines. Call {@link #loop} in every client tick while the machine works, the sound starts and fades out on its own.
 * Only the nearest machines of a kind are heard, so a large factory does not get louder and louder.
 */
public final class MachineSounds {
    private static final int VOICES = 4;
    private static final double RANGE = 18;
    private static final double SWAP_DISTANCE = 3;
    private static final Map<SoundEvent, List<Loop>> LOOPS = new HashMap<>();

    private MachineSounds() {
    }

    /** Volume is 0 to 1, pitch 0.5 to 2. Both may change from tick to tick, for example with the speed. */
    public static void loop(BlockEntity entity, Supplier<SoundEvent> sound, float volume, float pitch) {
        loop(entity, sound, volume, pitch, RANGE);
    }

    public static void loop(BlockEntity entity, Supplier<SoundEvent> sound, float volume, float pitch, double range) {
        Minecraft minecraft = Minecraft.getInstance();
        if (entity.getLevel() != minecraft.level || minecraft.options.getSoundSourceVolume(SoundSource.BLOCKS) <= 0 || minecraft.options.getSoundSourceVolume(SoundSource.MASTER) <= 0) {
            return;
        }
        BlockPos pos = entity.getBlockPos();
        Vec3 ear = minecraft.gameRenderer.getMainCamera().getPosition();
        double distance = ear.distanceTo(Vec3.atCenterOf(pos));
        if (distance > range) {
            return;
        }
        List<Loop> voices = LOOPS.computeIfAbsent(sound.get(), key -> new ArrayList<>());
        voices.removeIf(voice -> voice.isStopped() || !minecraft.getSoundManager().isActive(voice));
        int playing = 0;
        Loop farthest = null;
        for (Loop voice : voices) {
            if (voice.pos.equals(pos)) {
                voice.refresh(volume, pitch);
                return;
            }
            if (!voice.released) {
                playing++;
                if (farthest == null || voice.distance(ear) > farthest.distance(ear)) {
                    farthest = voice;
                }
            }
        }
        if (playing >= VOICES) {
            if (farthest.distance(ear) <= distance + SWAP_DISTANCE) {
                return;
            }
            farthest.released = true;
        }
        Loop voice = new Loop(sound.get(), pos, volume, pitch);
        voices.add(voice);
        minecraft.getSoundManager().play(voice);
    }

    private static class Loop extends AbstractTickableSoundInstance {
        private static final int PATIENCE = 4;
        private static final float FADE = 0.06f;

        private final BlockPos pos;
        private final float detune;
        private float wantedVolume;
        private float wantedPitch;
        private int remaining = PATIENCE;
        /** A nearer machine took the place, this one fades out and can not come back. */
        private boolean released;

        Loop(SoundEvent sound, BlockPos pos, float volume, float pitch) {
            super(sound, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
            this.pos = pos.immutable();
            detune = 1 + (Math.floorMod(pos.asLong() * 31, 25) - 12) * 0.001f;
            x = pos.getX() + 0.5;
            y = pos.getY() + 0.5;
            z = pos.getZ() + 0.5;
            looping = true;
            this.volume = 0;
            refresh(volume, pitch);
            this.pitch = wantedPitch;
        }

        void refresh(float volume, float pitch) {
            wantedVolume = Mth.clamp(volume, 0, 1);
            wantedPitch = Mth.clamp(pitch * detune, 0.5f, 2);
            remaining = PATIENCE;
        }

        double distance(Vec3 ear) {
            return ear.distanceTo(Vec3.atCenterOf(pos));
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            boolean playing = remaining-- > 0 && !released;
            volume = Mth.approach(volume, playing ? wantedVolume : 0, FADE);
            pitch = Mth.lerp(0.15f, pitch, wantedPitch);
            if (!playing && volume <= 0) {
                stop();
            }
        }
    }
}
