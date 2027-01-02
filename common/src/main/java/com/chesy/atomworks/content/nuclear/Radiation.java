package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.compat.Ships;
import com.chesy.atomworks.config.ModConfig;
import com.chesy.atomworks.event.CommonEvents;
import com.chesy.atomworks.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Entry points for everything that deals with radiation. Players are measured once per second. What they take in adds up to a dose,
 * the dose is the number of seconds until the body is clean again and decides how bad the radiation sickness is.
 */
public final class Radiation {
    /** Every worn piece from this tag stops a quarter of the dose. */
    public static final TagKey<Item> ARMOR = TagKey.create(Registries.ITEM, Constants.id("radiation_armor"));
    /** Blocks between a source and the player that let only a fifth through. */
    public static final TagKey<Block> SHIELDING = TagKey.create(Registries.BLOCK, Constants.id("radiation_shielding"));
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Constants.id("radiation"));

    static final float WEAK_DOSE = 100;
    static final float DEADLY_DOSE = 300;
    static final float MAX_DOSE = 600;
    private static final float SHOWN_DOSE = 10;
    private static final float DOSE_PER_EXPOSURE = 3;
    private static final int INTERVAL = 20;

    private static final Map<UUID, Float> MEASURED = new ConcurrentHashMap<>();
    private static float clientExposure;

    private Radiation() {
    }

    static void init() {
        Services.NETWORK.toClient(ExposurePayload.TYPE, ExposurePayload.CODEC, payload -> clientExposure = payload.exposure());
        Services.NETWORK.toClient(DecayPayload.TYPE, DecayPayload.CODEC, payload -> Decay.shown = payload.enabled());
        CommonEvents.PLAYER_TICK.add(player -> {
            if ((player.tickCount + player.getId()) % INTERVAL == 0) {
                update(player);
            }
        });
        CommonEvents.PLAYER_JOIN.add(player -> MEASURED.remove(player.getUUID()));
        CommonEvents.SERVER_STOPPED.add(server -> {
            MEASURED.clear();
            RadiationSources.clear();
        });
    }

    /** Dose the player would take right now without armour, 0 is clean, 1 is noticeable, 10 is deadly. Works on both sides, on the client only for its own player. */
    public static float exposure(Player player) {
        return player.level().isClientSide ? clientExposure : MEASURED.getOrDefault(player.getUUID(), 0f);
    }

    /** Share of the dose that gets through worn armour, 0 is full protection. */
    public static float armorFactor(LivingEntity entity) {
        float factor = 1;
        for (ItemStack piece : entity.getArmorSlots()) {
            if (piece.is(ARMOR)) {
                factor -= 0.25f;
            }
        }
        return Math.max(0, factor);
    }

    /** Dose one stack gives to its carrier. */
    public static float ofStack(ItemStack stack) {
        return RadiationSources.ofStack(stack);
    }

    /** Leaves a contaminated spot that fades over the given ticks. */
    public static void contaminate(ServerLevel level, BlockPos pos, float strength, int ticks) {
        RadiationData.of(level).contaminate(level.getGameTime(), Ships.instance.toWorld(level, pos), strength, ticks);
    }

    /** Dose from contaminated ground at this place. */
    public static float contamination(ServerLevel level, Vec3 pos) {
        return RadiationData.of(level).strengthAt(level, pos);
    }

    /** Lets a machine radiate for the next two seconds. The strength is the dose right next to it. */
    public static void emit(ServerLevel level, BlockPos pos, float strength) {
        RadiationSources.emit(level, pos, strength);
    }

    /** Removes the collected dose and the sickness. */
    public static void cure(ServerPlayer player) {
        RadiationData.ofPlayers(player.server).setDose(player.getUUID(), 0);
        player.removeEffect(sickness());
    }

    /** Dose the player has collected, see the constants for what it does. */
    public static float dose(ServerPlayer player) {
        return RadiationData.ofPlayers(player.server).dose(player.getUUID());
    }

    static Holder<MobEffect> sickness() {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(NuclearContent.RADIATION_SICKNESS.get());
    }

    static DamageSource damage(Level level) {
        return damage(level, DAMAGE);
    }

    static DamageSource damage(Level level, ResourceKey<DamageType> type) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type));
    }

    private static void update(ServerPlayer player) {
        float exposure = Math.round(RadiationSources.measure(player) * 100) / 100f;
        Float before = MEASURED.put(player.getUUID(), exposure);
        if (before == null || before != exposure) {
            Services.NETWORK.sendToPlayer(player, new ExposurePayload(exposure));
        }
        RadiationData.of(player.serverLevel()).showSpots(player);
        if (ModConfig.radiation) {
            absorb(player, exposure);
        }
    }

    /** One second of exposure. */
    static void absorb(ServerPlayer player, float exposure) {
        RadiationData data = RadiationData.ofPlayers(player.server);
        float before = data.dose(player.getUUID());
        if (!player.isAlive()) {
            data.setDose(player.getUUID(), 0);
            return;
        }
        boolean immune = player.isCreative() || player.isSpectator();
        float taken = immune ? 0 : exposure * armorFactor(player) * ModConfig.doseFactor * DOSE_PER_EXPOSURE;
        float dose = Mth.clamp(before + taken - 1, 0, MAX_DOSE);
        if (dose == 0 && before == 0) {
            return;
        }
        data.setDose(player.getUUID(), dose);
        if (!immune) {
            showSickness(player, dose);
        }
    }

    /** The effect lasts as long as the dose. It is only sent again when it does not fit any more. */
    private static void showSickness(ServerPlayer player, float dose) {
        MobEffectInstance present = player.getEffect(sickness());
        if (dose < SHOWN_DOSE && present == null) {
            return;
        }
        int stage = dose >= DEADLY_DOSE ? 2 : dose >= WEAK_DOSE ? 1 : 0;
        int ticks = Math.round(dose * 20);
        if (ticks > 0 && (present == null || present.getAmplifier() != stage || Math.abs(present.getDuration() - ticks) > 30)) {
            player.forceAddEffect(new MobEffectInstance(sickness(), ticks, stage, false, false, true), null);
        }
    }
}
