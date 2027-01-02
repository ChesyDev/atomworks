package com.chesy.atomworks.compat.sable;

import com.chesy.atomworks.Constants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import com.simibubi.create.foundation.render.RenderTypes;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;

/** Flame behind the nozzle, it gets longer with more power. */
public class EngineRenderer extends SafeBlockEntityRenderer<EngineBlockEntity> {
    static final PartialModel FIRE = PartialModel.of(Constants.id("block/rocket_engine/flame"));
    static final PartialModel PLASMA = PartialModel.of(Constants.id("block/nuclear_thermal_engine/flame"));

    private final PartialModel model;

    public EngineRenderer(PartialModel model) {
        this.model = model;
    }

    /** Models have to be known before the game loads its resources. */
    static void init() {
    }

    @Override
    protected void renderSafe(EngineBlockEntity engine, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float flame = engine.flame(partialTicks);
        if (flame < 0.03f) {
            return;
        }
        float time = engine.getLevel().getGameTime() % 1000 + partialTicks;
        float flicker = 1 + 0.06f * (float) Math.sin(time * 2.3f) + 0.04f * (float) Math.sin(time * 3.7f);
        CachedBuffers.partial(model, engine.getBlockState()).center().rotate(engine.nozzle().getRotation()).uncenter()
            .translate(0.5f, 1, 0.5f).scale(0.6f + 0.4f * flame, (0.5f + 1.7f * flame) * flicker, 0.6f + 0.4f * flame).translateBack(0.5f, 1, 0.5f)
            .light(LightTexture.FULL_BRIGHT).disableDiffuse().renderInto(pose, buffers.getBuffer(RenderTypes.additive()));
    }

    @Override
    public boolean shouldRenderOffScreen(EngineBlockEntity engine) {
        return true;
    }
}
