package com.chesy.atomworks.content.gas;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.client.MachineTooltips;
import com.chesy.atomworks.client.render.MachineShafts;
import com.chesy.atomworks.event.ClientEvents;
import com.chesy.atomworks.platform.ClientServices;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;

public final class GasClient {
    static final float PIXEL = 1 / 16f;

    static final PartialModel INTAKE_FAN = partial("atmospheric_intake/fan");
    static final PartialModel INTAKE_NEEDLE = partial("atmospheric_intake/needle");
    static final PartialModel CRYO_PISTON = partial("cryocooler/piston");
    static final PartialModel CRYO_FROST = partial("cryocooler/frost");
    static final PartialModel CRYO_GLASS = partial("cryocooler/glass");
    static final PartialModel COLUMN_PUMP = partial("distillation_base/pump");
    static final PartialModel COLUMN_FIRE = partial("distillation_base/fire");
    static final PartialModel COLUMN_SOUL_FIRE = partial("distillation_base/soul_fire");
    static final PartialModel COLUMN_GLASS = partial("distillation_base/glass");
    static final PartialModel TRAY_GLASS = partial("distillation_tray/glass");
    static final PartialModel CRYO_TANK_GLASS = partial("cryogenic_tank/glass");
    static final PartialModel[] TRAY_LIT = new PartialModel[DistillationTrayBlock.MAX_TRAYS];

    static {
        for (int i = 0; i < TRAY_LIT.length; i++) {
            TRAY_LIT[i] = partial("distillation_tray/lit_" + (i + 1));
        }
    }

    private GasClient() {
    }

    private static PartialModel partial(String path) {
        return PartialModel.of(Constants.id("block/" + path));
    }

    public static void init() {
        ClientServices.CLIENT.registerRenderer(GasContent.ATMOSPHERIC_INTAKE_ENTITY, AtmosphericIntakeRenderer::new);
        ClientServices.CLIENT.registerRenderer(GasContent.CRYOCOOLER_ENTITY, CryocoolerRenderer::new);
        ClientServices.CLIENT.registerRenderer(GasContent.DISTILLATION_BASE_ENTITY, DistillationBaseRenderer::new);
        ClientServices.CLIENT.registerRenderer(GasContent.DISTILLATION_TRAY_ENTITY, DistillationTrayRenderer::new);
        ClientServices.CLIENT.registerRenderer(GasContent.CRYOGENIC_TANK_ENTITY, CryogenicTankRenderer::new);
        ClientServices.CLIENT.setRenderLayer(GasContent.CRYOGENIC_TANK, RenderType::cutoutMipped);
        ClientServices.CLIENT.setRenderLayer(GasContent.ATMOSPHERIC_INTAKE, RenderType::cutoutMipped);
        ClientServices.CLIENT.setRenderLayer(GasContent.CRYOCOOLER, RenderType::cutoutMipped);
        ClientServices.CLIENT.setRenderLayer(GasContent.DISTILLATION_BASE, RenderType::cutoutMipped);
        ClientServices.CLIENT.setRenderLayer(GasContent.DISTILLATION_TRAY, RenderType::cutoutMipped);
        ClientServices.CLIENT.setRenderLayer(GasContent.NATURAL_GAS_VENT, RenderType::cutoutMipped);
        ClientServices.CLIENT.setRenderLayer(GasContent.BRIMSTONE_VENT, RenderType::cutoutMipped);
        ClientEvents.SETUP.add(() -> {
            MachineShafts.half(GasContent.ATMOSPHERIC_INTAKE_ENTITY);
            MachineShafts.half(GasContent.CRYOCOOLER_ENTITY);
            MachineShafts.half(GasContent.DISTILLATION_BASE_ENTITY);
            MachineTooltips.register(GasContent.ATMOSPHERIC_INTAKE.get(), GasContent.CRYOCOOLER.get(), GasContent.DISTILLATION_BASE.get(), GasContent.DISTILLATION_TRAY.get(), GasContent.CRYOGENIC_TANK.get(),
                GasContent.NATURAL_GAS_VENT.get(), GasContent.BRIMSTONE_VENT.get());
        });
    }

    /** A part turned by the facing sees the shaft from the other side when the machine looks south or east. */
    static float spinSign(Direction facing) {
        return facing.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? 1 : -1;
    }

    /** Turns the pose like the block model, so fluids can use the coordinates of a machine that looks north. */
    static void turn(PoseStack pose, Direction facing) {
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
        pose.translate(-0.5, 0, -0.5);
    }
}
