package com.chesy.atomworks.compat.jei;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.compat.RecipeViewer;
import com.chesy.atomworks.compat.layout.InfoPages;
import com.chesy.atomworks.compat.layout.MachineCategories;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.registry.ModItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IPlatformFluidHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.material.Fluid;

import java.util.EnumMap;
import java.util.Map;

/** NeoForge finds this class by its annotation, Fabric through the jei_mod_plugin entrypoint. */
@JeiPlugin
public class AtomworksJei implements IModPlugin {
    private static final Map<MachineRecipeType, RecipeType<RecipeHolder<MachineRecipe>>> TYPES = new EnumMap<>(MachineRecipeType.class);

    static {
        for (MachineRecipeType kind : MachineRecipeType.values()) {
            TYPES.put(kind, RecipeType.createRecipeHolderType(MachineCategories.id(kind)));
        }
    }

    static RecipeType<RecipeHolder<MachineRecipe>> type(MachineRecipeType kind) {
        return TYPES.get(kind);
    }

    @Override
    public ResourceLocation getPluginUid() {
        return Constants.id("jei");
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(ModItems.get("canister"), new ContainerSubtypes());
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        for (MachineRecipeType kind : MachineRecipeType.values()) {
            registration.addRecipeCategories(new MachineCategory(registration.getJeiHelpers(), kind));
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            for (MachineRecipeType kind : MachineRecipeType.values()) {
                registration.addRecipes(type(kind), kind.all(level));
            }
        }
        IPlatformFluidHelper<?> fluids = registration.getJeiHelpers().getPlatformFluidHelper();
        for (InfoPages.Page page : InfoPages.all()) {
            if (!page.items().isEmpty()) {
                registration.addItemStackInfo(page.items(), page.text());
            }
            page.fluids().forEach(fluid -> addFluidInfo(registration, fluids, fluid, page));
        }
    }

    private static <T> void addFluidInfo(IRecipeRegistration registration, IPlatformFluidHelper<T> helper, Fluid fluid, InfoPages.Page page) {
        registration.addIngredientInfo(fluidStack(helper, fluid), helper.getFluidIngredientType(), page.text());
    }

    @SuppressWarnings("deprecation")
    static <T> T fluidStack(IPlatformFluidHelper<T> helper, Fluid fluid) {
        return helper.create(fluid.builtInRegistryHolder(), helper.bucketVolume());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (MachineRecipeType kind : MachineRecipeType.values()) {
            for (ItemStack station : MachineCategories.workstations(kind)) {
                registration.addRecipeCatalyst(station, type(kind));
            }
        }
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        RecipeViewer.register(new JeiLookup(runtime));
    }

    @Override
    public void onRuntimeUnavailable() {
        RecipeViewer.register(null);
    }
}
