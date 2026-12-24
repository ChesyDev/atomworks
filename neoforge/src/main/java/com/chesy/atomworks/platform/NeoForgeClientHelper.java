package com.chesy.atomworks.platform;

import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.platform.services.IClientHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class NeoForgeClientHelper implements IClientHelper {
    private static final List<Consumer<EntityRenderersEvent.RegisterRenderers>> RENDERERS = new ArrayList<>();
    private static final List<Runnable> LAYERS = new ArrayList<>();

    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        RENDERERS.forEach(renderer -> renderer.accept(event));
    }

    public static void onSetup() {
        LAYERS.forEach(Runnable::run);
    }

    @Override
    public <T extends BlockEntity> void registerRenderer(Supplier<BlockEntityType<T>> type, BlockEntityRendererProvider<T> renderer) {
        RENDERERS.add(event -> event.registerBlockEntityRenderer(type.get(), renderer));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void setRenderLayer(Supplier<? extends Block> block, Supplier<RenderType> layer) {
        LAYERS.add(() -> ItemBlockRenderTypes.setRenderLayer(block.get(), layer.get()));
    }

    @Override
    public TextureAtlasSprite fluidSprite(Fluid fluid, boolean flowing) {
        IClientFluidTypeExtensions extensions = IClientFluidTypeExtensions.of(fluid);
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(flowing ? extensions.getFlowingTexture() : extensions.getStillTexture());
    }

    @Override
    public int fluidColor(Fluid fluid) {
        if (fluid instanceof ChemicalFluid chemical) {
            return 0xFF000000 | chemical.definition().color();
        }
        return IClientFluidTypeExtensions.of(fluid).getTintColor();
    }
}
