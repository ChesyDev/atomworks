package com.chesy.atomworks.content.heat;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.client.MachineTooltips;
import com.chesy.atomworks.client.render.MachineShafts;
import com.chesy.atomworks.event.ClientEvents;
import com.chesy.atomworks.platform.ClientServices;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.OrientedRotatingVisual;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

public final class HeatClient {
    static final PartialModel SHAFT_STUB = part("arc_furnace/shaft");
    static final PartialModel ARC_YOKE = part("arc_furnace/yoke");
    static final PartialModel ARC_ELECTRODE = part("arc_furnace/electrode");
    static final PartialModel ARC_TIP = part("arc_furnace/tip");
    static final PartialModel ARC_MELT = part("arc_furnace/melt");
    static final PartialModel ARC_WINDOW = part("arc_furnace/window");
    static final PartialModel PULLER_GEAR = part("crystal_puller/gear");
    static final PartialModel PULLER_CHUCK = part("crystal_puller/chuck");
    static final PartialModel PULLER_ROD = part("crystal_puller/rod");
    static final PartialModel PULLER_BOULE = part("crystal_puller/boule");
    static final PartialModel PULLER_COILS = part("crystal_puller/coils");
    static final PartialModel PULLER_MELT = part("crystal_puller/melt");
    static final PartialModel PULLER_WINDOW = part("crystal_puller/window");
    static final PartialModel ETCHER_BRIDGE = part("laser_etcher/bridge");
    static final PartialModel ETCHER_HEAD = part("laser_etcher/head");
    static final PartialModel ETCHER_RING = part("laser_etcher/ring");
    static final PartialModel ETCHER_PLASMA = part("laser_etcher/plasma");
    static final PartialModel ETCHER_BEAM = part("laser_etcher/beam");
    static final PartialModel ETCHER_WINDOW = part("laser_etcher/window");
    private static final PartialModel RUBY = part("laser_etcher/lens_ruby");
    private static final PartialModel GARNET = part("laser_etcher/lens_garnet");
    private static final PartialModel EXCIMER = part("laser_etcher/lens_excimer");

    private HeatClient() {
    }

    private static PartialModel part(String path) {
        return PartialModel.of(Constants.id("block/" + path));
    }

    @Nullable
    static PartialModel lens(LaserLens lens) {
        return switch (lens) {
            case RUBY -> RUBY;
            case GARNET -> GARNET;
            case EXCIMER -> EXCIMER;
            case OTHER -> null;
        };
    }

    public static void init() {
        ClientServices.CLIENT.registerRenderer(HeatContent.ARC_FURNACE_ENTITY, ArcFurnaceRenderer::new);
        ClientServices.CLIENT.registerRenderer(HeatContent.CRYSTAL_PULLER_ENTITY, CrystalPullerRenderer::new);
        ClientServices.CLIENT.registerRenderer(HeatContent.LASER_ETCHER_ENTITY, LaserEtcherRenderer::new);
        ClientServices.CLIENT.setRenderLayer(HeatContent.ARC_FURNACE, RenderType::cutoutMipped);
        ClientServices.CLIENT.setRenderLayer(HeatContent.CRYSTAL_PULLER, RenderType::cutoutMipped);
        ClientServices.CLIENT.setRenderLayer(HeatContent.LASER_ETCHER, RenderType::cutoutMipped);
        ClientEvents.SETUP.add(() -> {
            CrystalPullerRenderer.initTints();
            shaftStub(HeatContent.ARC_FURNACE_ENTITY);
            shaftStub(HeatContent.CRYSTAL_PULLER_ENTITY);
            MachineShafts.full(HeatContent.LASER_ETCHER_ENTITY);
            MachineTooltips.register(HeatContent.ARC_FURNACE.get(), HeatContent.CRYSTAL_PULLER.get(), HeatContent.LASER_ETCHER.get());
        });
    }

    private static <T extends KineticBlockEntity> void shaftStub(Supplier<BlockEntityType<T>> type) {
        SimpleBlockEntityVisualizer.builder(type.get())
            .factory((context, entity, partialTick) -> OrientedRotatingVisual.<T>backHorizontal(SHAFT_STUB).create(context, entity, partialTick))
            .skipVanillaRender(entity -> false)
            .apply();
    }
}
