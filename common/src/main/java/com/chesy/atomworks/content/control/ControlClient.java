package com.chesy.atomworks.content.control;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.client.MachineSounds;
import com.chesy.atomworks.client.MachineTooltips;
import com.chesy.atomworks.event.ClientEvents;
import com.chesy.atomworks.platform.ClientServices;
import com.chesy.atomworks.registry.ModSounds;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.phys.AABB;

public final class ControlClient {
    static final PartialModel NEEDLE = PartialModel.of(Constants.id("block/control_gauge/needle"));
    static final PartialModel BULB = PartialModel.of(Constants.id("block/warning_light/bulb"));
    static final PartialModel MIRROR = PartialModel.of(Constants.id("block/warning_light/mirror"));
    private static final int OUTLINE = 0x58E2F0;
    private static final double SIREN_RANGE = 64;

    private ControlClient() {
    }

    public static void init() {
        ClientServices.CLIENT.registerRenderer(ControlContent.GAUGE_ENTITY, GaugeRenderer::new);
        ClientServices.CLIENT.registerRenderer(ControlContent.ALARM_ENTITY, WarningLightRenderer::new);
        ClientServices.CLIENT.setRenderLayer(ControlContent.LIGHT, RenderType::translucent);
        ClientEvents.TICK.add(ControlClient::outline);
        ClientEvents.SETUP.add(() -> MachineTooltips.register(ControlContent.GAUGE.get(), ControlContent.LIGHT.get(), ControlContent.SIREN.get(), ControlContent.BUTTON.get()));
    }

    static void siren(AlarmBlockEntity siren) {
        MachineSounds.loop(siren, ModSounds.ALARM_SIREN, 1, 1, SIREN_RANGE);
    }

    /** Shows which machine the held block will be connected to. */
    private static void outline(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null || !(minecraft.player.getMainHandItem().getItem() instanceof ControlItem)) {
            return;
        }
        GlobalPos target = ControlItem.target(minecraft.player.getMainHandItem());
        if (target != null && target.dimension().equals(minecraft.level.dimension())) {
            BlockPos pos = target.pos();
            Outliner.getInstance().showAABB("atomworks_control", new AABB(pos).inflate(1 / 64.0)).colored(OUTLINE).lineWidth(1 / 16f);
        }
    }
}
