package com.chesy.atomworks.platform;

import com.chesy.atomworks.platform.services.IClientHelper;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluid;

import java.util.function.Supplier;

public class FabricClientHelper implements IClientHelper {
    @Override
    public <T extends BlockEntity> void registerRenderer(Supplier<BlockEntityType<T>> type, BlockEntityRendererProvider<T> renderer) {
        BlockEntityRenderers.register(type.get(), renderer);
    }

    @Override
    public void setRenderLayer(Supplier<? extends Block> block, Supplier<RenderType> layer) {
        BlockRenderLayerMap.INSTANCE.putBlock(block.get(), layer.get());
    }

    @Override
    public TextureAtlasSprite fluidSprite(Fluid fluid, boolean flowing) {
        TextureAtlasSprite[] sprites = FluidVariantRendering.getSprites(FluidVariant.of(fluid));
        return sprites[flowing && sprites.length > 1 ? 1 : 0];
    }

    @Override
    public int fluidColor(Fluid fluid) {
        return 0xFF000000 | FluidVariantRendering.getColor(FluidVariant.of(fluid));
    }
}
