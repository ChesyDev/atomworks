package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.content.nuclear.Radiation;
import com.chesy.atomworks.event.ClientEvents;
import com.chesy.atomworks.registry.ModSounds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/** Clicks at random like a real counter tube, the mean rate follows the dose. */
public final class GeigerClient {
    private static final PartialModel NEEDLE = PartialModel.of(Constants.id("item/geiger_counter/needle"));
    private static final PartialModel LAMP = PartialModel.of(Constants.id("item/geiger_counter/lamp"));
    private static final float BACKGROUND = 0.012F;
    private static final float CLICKS_PER_DOSE = 0.22F;
    private static final float FULL_SCALE = 10;
    private static final float SWING = 50;
    private static final float PIVOT_X = 8 / 16F;
    private static final float PIVOT_Z = 8.6F / 16F;

    private static float needle;
    private static float lastNeedle;
    private static float kick;
    private static int glow;

    private GeigerClient() {
    }

    static void init() {
        ClientEvents.TICK.add(GeigerClient::tick);
        ClientEvents.SETUP.add(() -> {
            GeigerCounterItem.localDose = GeigerClient::localDose;
            ItemParts.register(EquipmentContent.GEIGER_COUNTER.get(), GeigerClient::renderParts);
        });
    }

    private static float localDose() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null ? -1 : Radiation.exposure(player);
    }

    private static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.isPaused()) {
            return;
        }
        float dose = Radiation.exposure(player);
        lastNeedle = needle;
        kick *= 0.7F;
        glow = Math.max(0, glow - 1);
        needle = Mth.lerp(0.18F, needle, Mth.clamp((float) (Math.log1p(dose * 3) / Math.log1p(FULL_SCALE * 3)), 0, 1)) + kick * 0.04F;
        boolean held = player.getMainHandItem().getItem() instanceof GeigerCounterItem || player.getOffhandItem().getItem() instanceof GeigerCounterItem;
        if (!held && !inHotbar(player)) {
            return;
        }
        float chance = 1 - (float) Math.exp(-BACKGROUND - dose * CLICKS_PER_DOSE);
        if (player.getRandom().nextFloat() < chance) {
            kick = 1;
            glow = 2;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.GEIGER_CLICK.get(), 0.94F + player.getRandom().nextFloat() * 0.12F, held ? 0.6F : 0.3F));
        }
    }

    private static boolean inHotbar(LocalPlayer player) {
        for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
            if (player.getInventory().getItem(slot).getItem() instanceof GeigerCounterItem) {
                return true;
            }
        }
        return false;
    }

    /** The needle turns around a point below the middle of the dial. */
    private static void renderParts(ItemParts.Context context) {
        PoseStack pose = context.pose();
        float value = Mth.lerp(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false), lastNeedle, needle);
        if (glow > 0) {
            context.draw(LAMP, true);
        }
        pose.translate(PIVOT_X, 0, PIVOT_Z);
        pose.mulPose(Axis.YP.rotationDegrees(SWING - value * SWING * 2));
        pose.translate(-PIVOT_X, 0, -PIVOT_Z);
        context.draw(NEEDLE, false);
    }
}
