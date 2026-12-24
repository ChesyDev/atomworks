package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.Constants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Contaminated spots of one level. The data of the overworld also keeps the dose of every player. */
final class RadiationData extends SavedData {
    private static final String FILE = Constants.MOD_ID + "_radiation";
    private static final Factory<RadiationData> FACTORY = new Factory<>(RadiationData::new, RadiationData::load, null);
    private static final int MAX_SPOTS = 256;
    private static final float MAX_STRENGTH = 15;
    private static final double MERGE_DISTANCE = 2.5;
    private static final double SHOWN_DISTANCE = 20;
    private static final DustParticleOptions DUST = new DustParticleOptions(new Vector3f(0.62f, 0.86f, 0.24f), 0.7f);

    private record Spot(BlockPos pos, float strength, long start, int ticks) {
        float strengthAt(long now) {
            return strength * Math.max(0, 1 - (now - start) / (float) ticks);
        }

        int ticksLeft(long now) {
            return (int) (start + ticks - now);
        }
    }

    private final List<Spot> spots = new ArrayList<>();
    private final Map<UUID, Float> doses = new HashMap<>();

    static RadiationData of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, FILE);
    }

    static RadiationData ofPlayers(MinecraftServer server) {
        return of(server.overworld());
    }

    float dose(UUID player) {
        return doses.getOrDefault(player, 0f);
    }

    void setDose(UUID player, float dose) {
        Float before = dose > 0 ? doses.put(player, dose) : doses.remove(player);
        if (before == null ? dose > 0 : before != dose) {
            setDirty();
        }
    }

    /** Close spots become one stronger spot. */
    void contaminate(long now, BlockPos pos, float strength, int ticks) {
        if (strength <= 0 || ticks <= 0) {
            return;
        }
        spots.removeIf(spot -> spot.ticksLeft(now) <= 0);
        Spot spot = new Spot(pos.immutable(), Math.min(MAX_STRENGTH, strength), now, ticks);
        for (int i = 0; i < spots.size(); i++) {
            Spot other = spots.get(i);
            if (other.pos.closerThan(pos, MERGE_DISTANCE)) {
                spot = new Spot(other.pos, Math.min(MAX_STRENGTH, other.strengthAt(now) + strength), now, Math.max(ticks, other.ticksLeft(now)));
                spots.remove(i);
                break;
            }
        }
        if (spots.size() >= MAX_SPOTS) {
            spots.remove(0);
        }
        spots.add(spot);
        setDirty();
    }

    float strengthAt(ServerLevel level, Vec3 target) {
        long now = level.getGameTime();
        if (spots.removeIf(spot -> spot.ticksLeft(now) <= 0)) {
            setDirty();
        }
        float dose = 0;
        for (Spot spot : spots) {
            dose += RadiationSources.reaching(level, spot.pos, spot.strengthAt(now), target);
        }
        return dose;
    }

    /** A little glowing dust marks the ground, more of it where it is worse. */
    void showSpots(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        RandomSource random = level.random;
        for (Spot spot : spots) {
            float strength = spot.strengthAt(level.getGameTime());
            if (spot.pos.closerToCenterThan(player.position(), SHOWN_DISTANCE) && random.nextFloat() < 0.2f + strength / 5) {
                level.sendParticles(player, DUST, false, spot.pos.getX() + 0.5, spot.pos.getY() + 0.4, spot.pos.getZ() + 0.5, 1 + Math.round(strength / 3), 1.4, 0.4, 1.4, 0);
            }
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag spotList = new ListTag();
        for (Spot spot : spots) {
            CompoundTag entry = new CompoundTag();
            entry.putLong("Pos", spot.pos.asLong());
            entry.putFloat("Strength", spot.strength);
            entry.putLong("Start", spot.start);
            entry.putInt("Ticks", spot.ticks);
            spotList.add(entry);
        }
        tag.put("Spots", spotList);
        CompoundTag doseList = new CompoundTag();
        doses.forEach((player, dose) -> doseList.putFloat(player.toString(), dose));
        tag.put("Doses", doseList);
        return tag;
    }

    private static RadiationData load(CompoundTag tag, HolderLookup.Provider registries) {
        RadiationData data = new RadiationData();
        for (Tag entry : tag.getList("Spots", Tag.TAG_COMPOUND)) {
            CompoundTag spot = (CompoundTag) entry;
            data.spots.add(new Spot(BlockPos.of(spot.getLong("Pos")), spot.getFloat("Strength"), spot.getLong("Start"), Math.max(1, spot.getInt("Ticks"))));
        }
        CompoundTag doses = tag.getCompound("Doses");
        for (String player : doses.getAllKeys()) {
            try {
                data.doses.put(UUID.fromString(player), doses.getFloat(player));
            } catch (IllegalArgumentException e) {
                Constants.LOG.warn("Skipping the radiation dose of unknown player {}", player);
            }
        }
        return data;
    }
}
