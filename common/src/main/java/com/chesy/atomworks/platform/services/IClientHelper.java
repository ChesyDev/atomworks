package com.chesy.atomworks.platform.services;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluid;

import java.util.function.Supplier;

/** Only call this from client code. Registration belongs into the early client init. */
public interface IClientHelper {
    <T extends BlockEntity> void registerRenderer(Supplier<BlockEntityType<T>> type, BlockEntityRendererProvider<T> renderer);

    void setRenderLayer(Supplier<? extends Block> block, Supplier<RenderType> layer);

    TextureAtlasSprite fluidSprite(Fluid fluid, boolean flowing);

    /** Tint as ARGB. */
    int fluidColor(Fluid fluid);
}
