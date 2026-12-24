package com.chesy.atomworks.content.equipment;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import java.util.HashSet;
import java.util.Set;

/** Looping sound that follows a player. It goes to the wanted volume and pitch step by step and ends once the volume is 0. */
final class PlayerLoop extends AbstractTickableSoundInstance {
    interface Source {
        /** Volume while the sound should be heard, 0 lets it fade out. */
        float volume(Player player);

        float pitch(Player player);
    }

    private record Key(int player, SoundEvent sound) {
    }

    private static final float SILENT = 0.02F;
    private static final Set<Key> PLAYING = new HashSet<>();

    private final Player player;
    private final Key key;
    private final Source source;

    private PlayerLoop(Player player, Key key, Source source) {
        super(key.sound, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.player = player;
        this.key = key;
        this.source = source;
        looping = true;
        delay = 0;
        volume = SILENT;
        pitch = source.pitch(player);
        follow();
    }

    /** Starts the sound if this player does not have it yet. Call it as often as you like. */
    static void play(Player player, SoundEvent sound, Source source) {
        Key key = new Key(player.getId(), sound);
        if (PLAYING.add(key)) {
            Minecraft.getInstance().getSoundManager().play(new PlayerLoop(player, key, source));
        }
    }

    /** The game stops all sounds when the level is left, without telling them. */
    static void reset() {
        PLAYING.clear();
    }

    private void follow() {
        x = player.getX();
        y = player.getY();
        z = player.getZ();
    }

    @Override
    public void tick() {
        float wanted = player.isRemoved() ? 0 : source.volume(player);
        volume = Mth.lerp(0.25F, volume, wanted);
        pitch = Mth.lerp(0.2F, pitch, source.pitch(player));
        follow();
        if (wanted == 0 && volume < SILENT) {
            PLAYING.remove(key);
            stop();
        }
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }
}
