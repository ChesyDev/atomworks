package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.platform.Services;
import com.chesy.atomworks.registry.ModSounds;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Flight of the own player, flames and sound of everyone, and the fuel gauge. */
public final class JetpackClient {
    private static final PartialModel FLAME = PartialModel.of(Constants.id("item/hydrogen_jetpack/flame"));
    private static final ResourceLocation HUD = Constants.id("textures/gui/equipment.png");
    private static final GasParticleOptions VAPOUR = new GasParticleOptions(0xEEF6FF, 1.1F, 0.002F);

    private static final double LIFT_FORCE = 0.15;
    private static final double LIFT_SPEED = 0.46;
    private static final double HOVER_CLIMB = 0.14;
    private static final float LIFT_STEERING = 0.025F;
    private static final float HOVER_STEERING = 0.05F;
    /** A short tap stays a normal jump, the first rise has to be over. */
    private static final double START_BELOW = 0.2;

    private static final class Flyer {
        private JetpackMode mode;
        private int silence;
    }

    /** Players seen by this client that use their jetpack, by entity id. */
    private static final Int2ObjectMap<Flyer> FLYERS = new Int2ObjectOpenHashMap<>();
    private static LocalPlayer self;
    private static JetpackMode mode = JetpackMode.OFF;
    /** True from the first lift until the player lands. */
    private static boolean airborne;

    private JetpackClient() {
    }

    static void receive(JetpackFlight.State state) {
        if (self != null && state.entity() == self.getId()) {
            return;
        }
        if (state.mode() == JetpackMode.OFF) {
            FLYERS.remove(state.entity());
        } else {
            show(state.entity(), state.mode());
        }
    }

    private static void show(int entity, JetpackMode mode) {
        Flyer flyer = FLYERS.get(entity);
        if (flyer == null) {
            FLYERS.put(entity, flyer = new Flyer());
            if (Minecraft.getInstance().level.getEntity(entity) instanceof Player player) {
                Minecraft.getInstance().getSoundManager().play(new Roar(player));
            }
        }
        flyer.mode = mode;
        flyer.silence = 0;
    }

    static JetpackMode modeOf(Entity entity) {
        Flyer flyer = FLYERS.get(entity.getId());
        return flyer == null ? JetpackMode.OFF : flyer.mode;
    }

    static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            FLYERS.clear();
            self = null;
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }
        if (player != self) {
            self = player;
            mode = JetpackMode.OFF;
            airborne = false;
            FLYERS.clear();
        }
        JetpackMode next = choose(player);
        if (next != mode) {
            mode = next;
            Services.NETWORK.sendToServer(new JetpackFlight.Input(next));
        }
        if (mode == JetpackMode.OFF) {
            FLYERS.remove(player.getId());
        } else {
            show(player.getId(), mode);
            move(player);
        }
        FLYERS.values().removeIf(flyer -> ++flyer.silence > JetpackFlight.REPEAT * 3);
        for (AbstractClientPlayer other : minecraft.level.players()) {
            JetpackMode state = modeOf(other);
            if (state != JetpackMode.OFF) {
                exhaust(minecraft, other, state);
            }
        }
    }

    private static JetpackMode choose(LocalPlayer player) {
        if (player.onGround() || !JetpackFlight.canFly(player)) {
            airborne = false;
            return JetpackMode.OFF;
        }
        if (airborne && player.input.shiftKeyDown) {
            return JetpackMode.HOVER;
        }
        if (player.input.jumping && (airborne || player.getDeltaMovement().y < START_BELOW)) {
            airborne = true;
            return JetpackMode.LIFT;
        }
        return JetpackMode.OFF;
    }

    private static void move(LocalPlayer player) {
        boolean lift = mode == JetpackMode.LIFT;
        player.moveRelative(lift ? LIFT_STEERING : HOVER_STEERING, new Vec3(player.xxa, 0, player.zza));
        Vec3 speed = player.getDeltaMovement();
        double y;
        if (lift) {
            y = Math.min(speed.y + LIFT_FORCE, LIFT_SPEED);
        } else {
            double wanted = player.input.jumping ? HOVER_CLIMB : 0;
            y = speed.y + Mth.clamp(wanted - speed.y, -LIFT_FORCE, LIFT_FORCE);
        }
        player.setDeltaMovement(speed.x, y, speed.z);
        player.resetFallDistance();
    }

    /** Flames and vapour below both nozzles, they are placed on the turned body of the player. */
    private static void exhaust(Minecraft minecraft, Player player, JetpackMode state) {
        if (player == minecraft.player && minecraft.options.getCameraType().isFirstPerson() && player.tickCount % 2 == 0) {
            return;
        }
        RandomSource random = player.getRandom();
        float yaw = player.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 back = new Vec3(Mth.sin(yaw), 0, -Mth.cos(yaw));
        Vec3 right = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw));
        Vec3 base = player.position().add(back.scale(0.32)).add(0, player.isCrouching() ? 0.55 : 0.68, 0);
        Vec3 drift = player.getDeltaMovement();
        for (int side = -1; side <= 1; side += 2) {
            Vec3 pos = base.add(right.scale(0.19 * side));
            double down = state == JetpackMode.LIFT ? -0.32 : -0.16;
            if (random.nextInt(3) != 0) {
                minecraft.level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y - 0.15, pos.z, drift.x * 0.4 + random.triangle(0, 0.02), down * 0.6 + drift.y * 0.4, drift.z * 0.4 + random.triangle(0, 0.02));
            }
            if (state == JetpackMode.LIFT || random.nextInt(3) == 0) {
                minecraft.level.addParticle(VAPOUR, pos.x, pos.y - 0.55, pos.z, drift.x * 0.3 + random.triangle(0, 0.05), down + drift.y * 0.3, drift.z * 0.3 + random.triangle(0, 0.05));
            }
        }
    }

    /** Flame below the worn model, it flickers with the time and gets shorter while hovering. */
    static void renderParts(ItemParts.Context context) {
        JetpackMode state = context.holder() == null ? JetpackMode.OFF : modeOf(context.holder());
        if (state == JetpackMode.OFF) {
            return;
        }
        float time = context.holder().tickCount + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        float length = (state == JetpackMode.LIFT ? 1.15F : 0.6F) + 0.18F * Mth.sin(time * 2.9F) + 0.1F * Mth.sin(time * 5.3F);
        PoseStack pose = context.pose();
        float top = 1 / 16F;
        pose.translate(0, top, 0);
        pose.scale(1, length, 1);
        pose.translate(0, -top, 0);
        context.draw(FLAME, true);
    }

    static void renderHud(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || player.isSpectator()) {
            return;
        }
        ItemStack stack = HydrogenJetpackItem.worn(player);
        if (stack.isEmpty()) {
            return;
        }
        int x = graphics.guiWidth() - 24;
        int y = graphics.guiHeight() - 72;
        int amount = FluidContainerItem.amount(stack);
        int height = Math.round(36 * FluidContainerItem.fill(stack));
        boolean low = amount < HydrogenJetpackItem.CAPACITY / 8;
        RenderSystem.enableBlend();
        graphics.blit(HUD, x, y, 0, 0, 18, 54, 64, 64);
        for (int i = 0; i < height; i++) {
            int wave = i == height - 1 ? 0xFFF4FBFF : 0xFF9CCDF0;
            graphics.fill(x + 6, y + 47 - i, x + 12, y + 48 - i, low && player.tickCount % 10 < 5 ? 0xFFFF6A5A : wave);
        }
        graphics.blit(HUD, x, y, 18, 0, 18, 54, 64, 64);
        if (mode != JetpackMode.OFF) {
            graphics.blit(HUD, x + 5, y + 54, 36, player.tickCount % 4 < 2 ? 0 : 9, 8, 9, 64, 64);
        }
        String time = amount <= 0 ? "0s" : amount / JetpackMode.LIFT.use / 20 + "s";
        graphics.drawString(minecraft.font, time, x - 3 - minecraft.font.width(time), y + 44, low ? 0xFFFF6A5A : 0xFFE4F0F8);
        RenderSystem.disableBlend();
    }

    /** Loops while the player flies and fades out afterwards. */
    private static final class Roar extends AbstractTickableSoundInstance {
        private static final float VOLUME = 0.45F;

        private final Player player;

        private Roar(Player player) {
            super(ModSounds.TURBINE_LOOP.get(), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
            this.player = player;
            looping = true;
            delay = 0;
            volume = 0.05F;
            pitch = 1.4F;
            x = player.getX();
            y = player.getY();
            z = player.getZ();
        }

        @Override
        public void tick() {
            JetpackMode state = player.isRemoved() ? JetpackMode.OFF : modeOf(player);
            float wanted = state == JetpackMode.LIFT ? VOLUME : state == JetpackMode.HOVER ? VOLUME * 0.6F : 0;
            volume = Mth.lerp(0.25F, volume, wanted);
            pitch = Mth.lerp(0.2F, pitch, state == JetpackMode.LIFT ? 1.6F : 1.25F);
            x = player.getX();
            y = player.getY();
            z = player.getZ();
            if (wanted == 0 && volume < 0.02F) {
                stop();
            }
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }
}
