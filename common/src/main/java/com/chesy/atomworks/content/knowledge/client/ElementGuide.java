package com.chesy.atomworks.content.knowledge.client;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.compat.CreateFluids;
import com.chesy.atomworks.compat.RecipeViewer;
import com.chesy.atomworks.content.knowledge.Samples;
import com.chesy.atomworks.element.DataFiles;
import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.recipe.CountedIngredient;
import com.chesy.atomworks.recipe.ItemResult;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.registry.ModComponents;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.registry.ModItems;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Tells where an element comes from and what it is good for. It reads the recipes that the client knows, once per set of recipes. */
public final class ElementGuide {
    /** One way to get an element. A mineral has no result. */
    public record Source(Exhibit machine, String title, String note, List<Exhibit> inputs, @Nullable Exhibit result, @Nullable RecipeHolder<?> recipe) {
        void open(int button) {
            if (recipe == null || !RecipeViewer.showRecipe(recipe)) {
                (result == null ? machine : result).open(button == 1);
            }
        }
    }

    public record Use(Exhibit result, String title, @Nullable RecipeHolder<?> recipe) {
        void open(int button) {
            if (recipe == null || !RecipeViewer.showRecipe(recipe)) {
                result.open(button == 1);
            }
        }
    }

    private record Entry(ItemStack machine, int order, List<Exhibit> inputs, List<Exhibit> outputs, RecipeHolder<?> holder) {
    }

    /** Ingredients that fit this many elements are too general to be a use. */
    private static final int MAX_ELEMENTS = 3;
    private static final Map<String, String> CREATE_MACHINES = Map.ofEntries(
        Map.entry("crushing", "crushing_wheel"), Map.entry("milling", "millstone"), Map.entry("mixing", "mechanical_mixer"), Map.entry("compacting", "mechanical_press"),
        Map.entry("pressing", "mechanical_press"), Map.entry("splashing", "encased_fan"), Map.entry("haunting", "encased_fan"), Map.entry("filling", "spout"),
        Map.entry("emptying", "item_drain"), Map.entry("cutting", "mechanical_saw"), Map.entry("deploying", "deployer"), Map.entry("item_application", "brass_hand"),
        Map.entry("sandpaper_polishing", "sand_paper"), Map.entry("mechanical_crafting", "mechanical_crafter"), Map.entry("sequenced_assembly", "mechanical_press"));

    private static final Map<Element, List<Source>> SOURCES = new HashMap<>();
    private static final Map<Element, List<Use>> USES = new HashMap<>();
    private static final Map<Item, Optional<Element>> ELEMENTS = new IdentityHashMap<>();
    @Nullable
    private static Collection<RecipeHolder<?>> known;

    private ElementGuide() {
    }

    public static List<Source> sources(Element element) {
        return SOURCES.getOrDefault(element, List.of());
    }

    public static List<Use> uses(Element element) {
        return USES.getOrDefault(element, List.of());
    }

    /** All items that count as a sample, our own ones first. */
    public static List<Exhibit> forms(Element element) {
        List<ItemStack> own = new ArrayList<>();
        List<ItemStack> other = new ArrayList<>();
        BuiltInRegistries.ITEM.getTagOrEmpty(element.tag()).forEach(item -> {
            boolean ours = BuiltInRegistries.ITEM.getKey(item.value()).getNamespace().equals(Constants.MOD_ID);
            (ours ? own : other).add(new ItemStack(item.value()));
        });
        List<Exhibit> forms = new ArrayList<>();
        for (String id : new String[]{element.id, "liquid_" + element.id}) {
            if (BuiltInRegistries.FLUID.containsKey(Constants.id(id))) {
                Fluid fluid = ModFluids.get(id);
                forms.add(Exhibit.fluids(List.of(new FluidAmount(fluid, 0))));
                ItemStack canister = ModItems.stack("canister");
                if (!canister.isEmpty()) {
                    ModComponents.setFluid(canister, new FluidAmount(fluid, 2000));
                    forms.add(Exhibit.of(canister));
                }
            }
        }
        own.forEach(stack -> forms.add(Exhibit.of(stack)));
        other.forEach(stack -> forms.add(Exhibit.of(stack)));
        return forms;
    }

    /** Reads the recipes again if they changed since the last time. */
    static void update() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        Collection<RecipeHolder<?>> recipes = minecraft.level.getRecipeManager().getRecipes();
        if (recipes == known) {
            return;
        }
        known = recipes;
        SOURCES.clear();
        USES.clear();
        ELEMENTS.clear();
        List<Entry> entries = new ArrayList<>();
        for (RecipeHolder<?> holder : recipes) {
            Entry entry = read(holder, minecraft.level.registryAccess());
            if (entry != null && !entry.outputs.isEmpty()) {
                entries.add(entry);
            }
        }
        entries.sort(Comparator.comparingInt(Entry::order).thenComparing(entry -> entry.holder.id()));
        entries.forEach(ElementGuide::index);
        USES.replaceAll((element, uses) -> distinct(uses));
        SOURCES.values().forEach(list -> list.sort(Comparator.comparingInt(ElementGuide::rank)));
        addMinerals();
    }

    private static int rank(Source source) {
        return source.result == null ? 0 : Math.round(100 - source.result.chance() * 100);
    }

    @Nullable
    private static Entry read(RecipeHolder<?> holder, HolderLookup.Provider registries) {
        Recipe<?> recipe = holder.value();
        List<Exhibit> inputs = new ArrayList<>();
        List<Exhibit> outputs = new ArrayList<>();
        if (recipe instanceof MachineRecipe machine) {
            machine.items().forEach(item -> inputs.add(Exhibit.items(item.displayStacks(), 1)));
            machine.fluids().forEach(fluid -> inputs.add(Exhibit.fluids(fluid.options().stream().map(option -> new FluidAmount(option, fluid.amount())).toList())));
            machine.catalyst().map(CountedIngredient::displayStacks).ifPresent(stacks -> inputs.add(Exhibit.items(stacks, 1)));
            machine.container().map(CountedIngredient::displayStacks).ifPresent(stacks -> inputs.add(Exhibit.items(stacks, 1)));
            for (ItemResult result : machine.results()) {
                outputs.add(Exhibit.items(List.of(result.stack()), result.chance()));
            }
            machine.fluidResults().forEach(fluid -> outputs.add(Exhibit.fluids(List.of(fluid))));
            return new Entry(machineOf(machine.kind()), machine.kind().ordinal(), inputs, outputs, holder);
        }
        if (recipe instanceof ProcessingRecipe<?, ?> processing) {
            addIngredients(processing.getIngredients(), inputs);
            CreateFluids.INSTANCE.inputs(processing).forEach(options -> inputs.add(Exhibit.fluids(options)));
            for (ProcessingOutput output : processing.getRollableResults()) {
                outputs.add(Exhibit.items(List.of(output.getStack()), output.getChance()));
            }
            CreateFluids.INSTANCE.results(processing).forEach(fluid -> outputs.add(Exhibit.fluids(List.of(fluid))));
            return new Entry(createMachine(recipe.getType()), 100, inputs, outputs, holder);
        }
        if (recipe instanceof CustomRecipe || recipe.getType() == RecipeType.BLASTING || recipe.getType() == RecipeType.CAMPFIRE_COOKING) {
            return null;
        }
        if (recipe instanceof SequencedAssemblyRecipe assembly) {
            List<Ingredient> ingredients = new ArrayList<>(List.of(assembly.getIngredient()));
            assembly.getSequence().forEach(step -> step.getRecipe().getIngredients().stream()
                .filter(ingredient -> !ingredient.test(assembly.getTransitionalItem())).forEach(ingredients::add));
            addIngredients(ingredients, inputs);
        } else {
            addIngredients(recipe.getIngredients(), inputs);
        }
        ItemStack result = recipe.getResultItem(registries);
        if (!result.isEmpty()) {
            outputs.add(Exhibit.of(result));
        }
        ItemStack machine = createMachine(recipe.getType());
        return new Entry(machine.isEmpty() ? recipe.getToastSymbol() : machine, 200, inputs, outputs, holder);
    }

    /** The same ingredient in several slots is shown once. */
    private static void addIngredients(List<Ingredient> ingredients, List<Exhibit> inputs) {
        List<Ingredient> seen = new ArrayList<>();
        for (Ingredient ingredient : ingredients) {
            if (!ingredient.isEmpty() && !seen.contains(ingredient)) {
                seen.add(ingredient);
                inputs.add(Exhibit.items(List.of(ingredient.getItems()), 1));
            }
        }
    }

    static ItemStack machineOf(MachineRecipeType type) {
        return ModItems.stack(switch (type) {
            case LIQUEFACTION -> "cryocooler";
            case DISTILLATION -> "distillation_base";
            case ELECTROLYSIS -> "electrolyzer";
            case CENTRIFUGING -> "centrifuge";
            case REACTING -> "chemical_reactor";
            case ARC_SMELTING -> "arc_furnace";
            case CRYSTAL_GROWING -> "crystal_puller";
            case LASER_ETCHING -> "laser_etcher";
            case TURBINE_FUEL -> "gas_turbine";
            case DECAY -> "radioisotope_generator";
            case FISSION, IRRADIATION -> "fission_core";
            case COLLISION -> "collision_chamber";
            case FUSION -> "fusion_controller";
        });
    }

    private static ItemStack createMachine(RecipeType<?> type) {
        ResourceLocation id = BuiltInRegistries.RECIPE_TYPE.getKey(type);
        String machine = id == null || !id.getNamespace().equals("create") ? null : CREATE_MACHINES.get(id.getPath());
        return machine == null ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("create", machine)));
    }

    private static Set<Element> elements(Exhibit exhibit) {
        Set<Element> found = new HashSet<>();
        for (ItemStack stack : exhibit.stacks()) {
            // Only the fluid inside of an item can differ between stacks of the same item.
            Optional<Element> element = ELEMENTS.computeIfAbsent(stack.getItem(), item -> Optional.ofNullable(Element.of(new ItemStack(item))));
            element.or(() -> Optional.ofNullable(Samples.elementOf(ModComponents.fluid(stack).fluid()))).ifPresent(found::add);
        }
        for (FluidAmount fluid : exhibit.fluids()) {
            Element element = Samples.elementOf(fluid.fluid());
            if (element != null) {
                found.add(element);
            }
        }
        return found;
    }

    private static void index(Entry entry) {
        Set<Element> used = new HashSet<>();
        for (Exhibit input : entry.inputs) {
            Set<Element> options = elements(input);
            if (options.size() <= MAX_ELEMENTS) {
                used.addAll(options);
            }
        }
        String title = entry.machine.getHoverName().getString();
        Set<Element> made = new HashSet<>();
        for (Exhibit output : entry.outputs) {
            for (Element element : elements(output)) {
                if (!used.contains(element) && made.add(element)) {
                    SOURCES.computeIfAbsent(element, key -> new ArrayList<>()).add(new Source(Exhibit.of(entry.machine), title, "", entry.inputs, output, entry.holder));
                }
            }
        }
        for (Element element : used) {
            entry.outputs.stream().filter(output -> !elements(output).contains(element)).findFirst()
                .ifPresent(output -> USES.computeIfAbsent(element, key -> new ArrayList<>()).add(new Use(output, title, entry.holder)));
        }
    }

    /** One entry per result, our own items first. */
    private static List<Use> distinct(List<Use> uses) {
        Map<Object, Use> result = new LinkedHashMap<>();
        for (boolean ours : new boolean[]{true, false}) {
            for (Use use : uses) {
                Object key = use.result.stacks().isEmpty() ? use.result.fluids().get(0).fluid() : use.result.stacks().get(0).getItem();
                ResourceLocation id = key instanceof Item item ? BuiltInRegistries.ITEM.getKey(item) : BuiltInRegistries.FLUID.getKey((Fluid) key);
                if (id.getNamespace().equals(Constants.MOD_ID) == ours) {
                    result.putIfAbsent(key, use);
                }
            }
        }
        return List.copyOf(result.values());
    }

    private static void addMinerals() {
        for (JsonElement entry : DataFiles.array("minerals")) {
            JsonObject mineral = entry.getAsJsonObject();
            String id = mineral.get("id").getAsString();
            ItemStack stack = ModItems.stack(id.equals("native_sulfur") ? "sulfur" : id);
            Source source = new Source(Exhibit.of(stack.isEmpty() ? new ItemStack(Items.STONE) : stack), stack.getHoverName().getString(),
                I18n.get("handbook.atomworks.host." + mineral.get("host").getAsString()), List.of(), null, null);
            for (JsonElement contained : mineral.getAsJsonArray("contains")) {
                SOURCES.computeIfAbsent(Element.of(contained.getAsString()), key -> new ArrayList<>()).add(0, source);
            }
        }
    }
}
