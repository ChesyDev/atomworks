package com.chesy.atomworks.platform;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.fluid.ChemicalFluid;
import com.chesy.atomworks.fluid.FluidDefinition;
import com.chesy.atomworks.platform.services.IFluidHelper;
import com.chesy.atomworks.registry.RegistryHandler;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.function.Consumer;
import java.util.function.Supplier;

public class ForgeFluidHelper implements IFluidHelper {
    private static class TypedFluid extends ChemicalFluid {
        private final Supplier<FluidType> type;

        TypedFluid(FluidDefinition definition, Supplier<FluidType> type) {
            super(definition);
            this.type = type;
        }

        @Override
        public FluidType getFluidType() {
            return type.get();
        }
    }

    private static IClientFluidTypeExtensions looks(FluidDefinition definition) {
        ResourceLocation still = Constants.id(definition.kind().texture(false));
        ResourceLocation flowing = Constants.id(definition.kind().texture(true));
        return new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return still;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return flowing;
            }

            @Override
            public int getTintColor() {
                return 0xFF000000 | definition.color();
            }
        };
    }

    @Override
    public RegistryHandler<ChemicalFluid> register(FluidDefinition definition) {
        RegistryHandler<FluidType> type = Services.REGISTRY.register(ForgeRegistries.Keys.FLUID_TYPES, definition.id(), () -> new FluidType(FluidType.Properties.create()
            .descriptionId(definition.translationKey())
            .temperature(definition.temperature())
            .density(definition.isGas() ? -100 : 1000)
            .viscosity(definition.isGas() ? 200 : 1000)) {
            @Override
            public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                consumer.accept(looks(definition));
            }
        });
        return Services.REGISTRY.register(Registries.FLUID, definition.id(), () -> new TypedFluid(definition, type));
    }

    @Override
    public Component name(Fluid fluid) {
        return new FluidStack(fluid, 1).getDisplayName();
    }
}
