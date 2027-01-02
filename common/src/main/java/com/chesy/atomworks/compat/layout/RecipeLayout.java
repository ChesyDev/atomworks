package com.chesy.atomworks.compat.layout;

import com.chesy.atomworks.compat.layout.LayoutSlot.Role;
import com.chesy.atomworks.content.chemistry.ElectrolyzerBlockEntity;
import com.chesy.atomworks.content.chemistry.ElectrolyzerBlockEntity.Port;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.fluid.FluidRequirement;
import com.chesy.atomworks.recipe.CountedIngredient;
import com.chesy.atomworks.recipe.HeatRequirement;
import com.chesy.atomworks.recipe.ItemResult;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Where everything of a recipe view goes, in pixels from the upper left corner. All recipe viewers use it, so they look the same.
 * It has no client or viewer classes, {@link RecipePainter} draws it.
 */
public final class RecipeLayout {
    public static final int WIDTH = 160;
    /** Height of the status line at the bottom. */
    static final int STATUS = 14;
    static final int SLOT = 18;
    static final int ARROW_WIDTH = 24;
    static final int ARROW_HEIGHT = 13;
    /** The camera looks at the front and a bit of the side. */
    static final float YAW = 22.5F;
    private static final float FLAT = 15.5F;
    private static final float STEEP = 30;
    private static final int PADDING = 5;
    private static final int CENTER = WIDTH / 2;
    /** Half of the room for a machine between two blocks of slots. */
    private static final int MACHINE = 21;
    private static final int WIDE_MACHINE = 88;
    private static final int OUTER_SLOT = 15;
    private static final int COLUMNS = 3;
    private static final int COLUMN_X = 70;
    private static final int MAX_TRAY = 20;
    private static final int CATHODE = 0x7DB0FF;
    private static final int ANODE = 0xFF8374;
    /** The fusion controller never starts with less, recipes can ask for more. */
    private static final int IGNITION_SPEED = 128;

    /** Entry of the status line. */
    public record Stat(Icon icon, Component text, List<Component> tooltip) {
        public enum Icon { TIME, SPEED, HEAT, ENERGY, BEAM, FLUX }
    }

    /** Word next to a group of slots. The position is the middle of the text. */
    public record Label(Component text, int x, int y) {
    }

    /** The part of the progress that fills the arrow, from 0 to 1. Mirrored arrows point to the left. */
    public record Arrow(int x, int y, boolean small, boolean mirrored, float from, float to) {
    }

    /** Thin line from a tray to its slot. */
    public record Link(int fromX, int toX, int y, int number) {
    }

    /** Where the middle of the floor below the machine is, pixels per block and how far the camera looks down in degrees. */
    public record Machine(int x, float floor, float scale, float pitch) {
    }

    /** Room for a machine: its middle, the lower edge, the size in pixels and the largest scale. */
    private record Room(int x, int bottom, int width, int height, int most) {
    }

    private final MachineRecipe recipe;
    private final int height;
    private final List<LayoutSlot> slots = new ArrayList<>();
    private final List<Stat> stats = new ArrayList<>();
    private final List<Label> labels = new ArrayList<>();
    private final List<Arrow> arrows = new ArrayList<>();
    private final List<Link> links = new ArrayList<>();
    private Machine machine;

    private RecipeLayout(MachineRecipe recipe) {
        this.recipe = recipe;
        height = height(recipe.kind());
        switch (recipe.kind()) {
            case DISTILLATION -> column();
            case ELECTROLYSIS -> cell();
            case COLLISION -> ring();
            case FUSION -> reactor();
            case LIQUEFACTION, LASER_ETCHING, TURBINE_FUEL, DECAY, FISSION, IRRADIATION, FUEL_COOLING, BREEDING, CONDENSING -> line();
            default -> blocks();
        }
        addStats();
    }

    public static RecipeLayout of(MachineRecipe recipe) {
        return new RecipeLayout(recipe);
    }

    /** The size only depends on the type, because most viewers want one size per category. */
    public static int height(MachineRecipeType type) {
        return switch (type) {
            case DISTILLATION -> 114;
            case REACTING -> 100;
            case ARC_SMELTING, CRYSTAL_GROWING, LASER_ETCHING -> 88;
            case ELECTROLYSIS, COLLISION -> 84;
            case CENTRIFUGING -> 80;
            case FUSION -> 86;
            default -> 64;
        };
    }

    public MachineRecipe recipe() {
        return recipe;
    }

    public int width() {
        return WIDTH;
    }

    public int height() {
        return height;
    }

    public List<LayoutSlot> slots() {
        return Collections.unmodifiableList(slots);
    }

    public List<Stat> stats() {
        return Collections.unmodifiableList(stats);
    }

    public List<Label> labels() {
        return Collections.unmodifiableList(labels);
    }

    public List<Arrow> arrows() {
        return Collections.unmodifiableList(arrows);
    }

    public List<Link> links() {
        return Collections.unmodifiableList(links);
    }

    public Machine machine() {
        return machine;
    }

    private int area() {
        return height - STATUS;
    }

    /** Makes the machine as large as the room allows. The size of the machine is in blocks. */
    private void placeMachine(Room room, float wide, float high, float deep, float pitch) {
        float side = Mth.sin(YAW * Mth.DEG_TO_RAD);
        float front = Mth.cos(YAW * Mth.DEG_TO_RAD);
        float down = Mth.sin(pitch * Mth.DEG_TO_RAD);
        float floor = (wide * side + deep * front) * down;
        float scale = Math.min(room.most, Math.min(room.width / (wide * front + deep * side), room.height / (floor + high * Mth.cos(pitch * Mth.DEG_TO_RAD))));
        machine = new Machine(room.x, room.bottom - floor * scale / 2, scale, pitch);
    }

    /** One slot on each side with the machine between two arrows. */
    private void line() {
        List<LayoutSlot> left = inputs();
        left.addAll(extras());
        int middle = area() / 2;
        stack(left, OUTER_SLOT, middle);
        stack(outputs(), WIDTH - OUTER_SLOT - SLOT + 2, middle);
        arrows.add(new Arrow(35, middle - ARROW_HEIGHT / 2, false, false, 0, 0.5F));
        arrows.add(new Arrow(WIDTH - 35 - ARROW_WIDTH, middle - ARROW_HEIGHT / 2, false, false, 0.5F, 1));
        int blocks = recipe.kind() == MachineRecipeType.LASER_ETCHING ? 3 : 1;
        placeMachine(new Room(CENTER, area() - 3, MACHINE * 2, area() - 6, 30), 1, blocks, 1, FLAT);
    }

    private void stack(List<LayoutSlot> entries, int x, int middle) {
        int y = middle - entries.size() * SLOT / 2 + 1;
        for (LayoutSlot entry : entries) {
            put(entry, x, y);
            y += SLOT;
        }
    }

    /** Rows of slots on both sides, the arrow runs below the machine. */
    private void blocks() {
        List<List<LayoutSlot>> left = rows(items(recipe.items()));
        left.addAll(rows(fluids(recipe.fluids())));
        left.addAll(rows(extras()));
        List<List<LayoutSlot>> right = rows(itemResults());
        right.addAll(rows(fluidResults()));
        int middle = area() / 2;
        int y = middle - left.size() * SLOT / 2 + 1;
        for (List<LayoutSlot> row : left) {
            int x = CENTER - MACHINE - row.size() * SLOT + 1;
            for (LayoutSlot entry : row) {
                put(entry, x, y);
                x += SLOT;
            }
            y += SLOT;
        }
        y = middle - right.size() * SLOT / 2 + 1;
        for (List<LayoutSlot> row : right) {
            int x = CENTER + MACHINE + 1;
            for (LayoutSlot entry : row) {
                put(entry, x, y);
                x += SLOT;
            }
            y += SLOT;
        }
        int arrowY = area() - ARROW_HEIGHT - 2;
        arrows.add(new Arrow(CENTER - ARROW_WIDTH / 2, arrowY, false, false, 0, 1));
        int blocks = recipe.kind() == MachineRecipeType.CENTRIFUGING ? 1 : recipe.heat() == HeatRequirement.NONE ? 2 : 3;
        placeMachine(new Room(CENTER, arrowY - 1, MACHINE * 2, arrowY - 5, 28), 1, blocks, 1, FLAT);
    }

    private static List<List<LayoutSlot>> rows(List<LayoutSlot> entries) {
        int columns = entries.size() == 4 ? 2 : COLUMNS;
        List<List<LayoutSlot>> rows = new ArrayList<>();
        for (int i = 0; i < entries.size(); i += columns) {
            rows.add(entries.subList(i, Math.min(entries.size(), i + columns)));
        }
        return rows;
    }

    /** Inputs on top, the cathode product goes to the left and the anode product to the right. */
    private void cell() {
        List<LayoutSlot> top = inputs();
        int x = CENTER - top.size() * SLOT / 2 + 1;
        for (LayoutSlot entry : top) {
            put(entry, x, PADDING + 1);
            x += SLOT;
        }
        int machineTop = PADDING + SLOT + 1;
        int middle = (machineTop + area()) / 2;
        List<LayoutSlot> cathode = new ArrayList<>();
        List<LayoutSlot> anode = new ArrayList<>();
        List<LayoutSlot> solids = itemResults();
        for (int i = 0; i < solids.size(); i++) {
            (i == 0 ? cathode : anode).add(solids.get(i));
        }
        List<LayoutSlot> gases = fluidResults();
        for (int i = 0; i < gases.size(); i++) {
            (ElectrolyzerBlockEntity.portOf(recipe, i) == Port.CATHODE ? cathode : anode).add(gases.get(i));
        }
        port(cathode, true, middle);
        port(anode, false, middle);
        placeMachine(new Room(CENTER, area() - 2, MACHINE * 2, area() - machineTop - 3, 30), 1, 1, 1, FLAT);
    }

    private void port(List<LayoutSlot> entries, boolean left, int middle) {
        if (entries.isEmpty()) {
            return;
        }
        int width = entries.size() * SLOT;
        int x = left ? 44 - width : WIDTH - 44;
        String key = left ? "cathode" : "anode";
        labels.add(new Label(ViewerText.of(key).withColor(left ? CATHODE : ANODE), x + width / 2, middle - SLOT / 2 - 10));
        arrows.add(new Arrow(left ? 47 : WIDTH - 47 - 12, middle - 4, true, left, 0, 1));
        for (LayoutSlot entry : entries) {
            put(note(entry, ViewerText.of(key + "_port").withStyle(ChatFormatting.GRAY)), x + 1, middle - SLOT / 2 + 1);
            x += SLOT;
        }
    }

    /** The column stands in the middle and every product has its slot at the height of its tray. */
    private void column() {
        int count = Math.max(1, recipe.fluidResults().size());
        placeMachine(new Room(COLUMN_X, area() - 3, MACHINE * 2, area() - 10, MAX_TRAY), 1, count + 1, 1, FLAT);
        float scale = machine.scale();
        float step = scale * Mth.cos(FLAT * Mth.DEG_TO_RAD);
        int baseY = Math.round(machine.floor() - step / 2);
        int feedY = Math.min(baseY, area() - PADDING - SLOT / 2);
        List<LayoutSlot> feed = inputs();
        for (LayoutSlot entry : feed) {
            put(entry, 11, feedY - SLOT / 2 + 1);
        }
        arrows.add(new Arrow(31, feedY - ARROW_HEIGHT / 2, false, false, 0, 1));
        int edge = Math.round(COLUMN_X + scale * 0.62F);
        boolean zigzag = step < SLOT + 1;
        for (LayoutSlot entry : itemResults()) {
            links.add(new Link(edge, 95, feedY, 0));
            put(note(entry, ViewerText.of("leftover").withStyle(ChatFormatting.GRAY)), 97, feedY - SLOT / 2 + 1);
        }
        List<LayoutSlot> products = fluidResults();
        int shift = recipe.results().isEmpty() ? 0 : 1;
        for (int i = 0; i < products.size(); i++) {
            int y = Math.round(baseY - step * (i + 1));
            int x = zigzag && (i + shift) % 2 == 1 ? 121 : 97;
            links.add(new Link(edge, x - 2, y, i + 1));
            put(note(products.get(i), ViewerText.of("tray", i + 1).withStyle(ChatFormatting.GRAY)), x, y - SLOT / 2 + 1);
        }
    }

    /** The projectile goes to the injector on the left, target and trap to the chamber on the right side of the ring. */
    private void ring() {
        List<LayoutSlot> given = items(recipe.items());
        List<LayoutSlot> top = new ArrayList<>();
        if (!given.isEmpty()) {
            top.add(note(given.remove(0), ViewerText.of("target").withStyle(ChatFormatting.GRAY)));
        }
        top.addAll(extras());
        given.addAll(fluids(recipe.fluids()));
        given.replaceAll(entry -> note(entry, ViewerText.of("projectile").withStyle(ChatFormatting.GRAY)));
        int x = CENTER - top.size() * SLOT / 2 + 1;
        for (LayoutSlot entry : top) {
            put(entry, x, PADDING + 1);
            x += SLOT;
        }
        int machineTop = PADDING + SLOT + 1;
        wide(given, (machineTop + area()) / 2, 0.8F);
        placeMachine(new Room(CENTER, area() - 2, WIDE_MACHINE, area() - machineTop - 2, 16), 5, 1, 4, STEEP);
    }

    private void reactor() {
        wide(inputs(), area() / 2, 0.5F);
        placeMachine(new Room(CENTER, area() - 3, WIDE_MACHINE, area() - 6, 16), 9, 3, 9, STEEP);
    }

    /** Slots at the edges, so that a machine of many blocks has room between them. */
    private void wide(List<LayoutSlot> left, int middle, float turn) {
        stack(left, PADDING + 1, middle);
        stack(outputs(), WIDTH - PADDING - SLOT + 1, middle);
        arrows.add(new Arrow(26, middle - 4, true, false, 0, turn));
        arrows.add(new Arrow(WIDTH - 26 - 12, middle - 4, true, false, turn, 1));
    }

    private void put(LayoutSlot slot, int x, int y) {
        slots.add(new LayoutSlot(slot.role(), x, y, slot.items(), slot.fluids(), slot.chance(), slot.notes()));
    }

    private static LayoutSlot note(LayoutSlot slot, Component note) {
        List<Component> notes = new ArrayList<>(slot.notes());
        notes.add(note);
        return new LayoutSlot(slot.role(), slot.x(), slot.y(), slot.items(), slot.fluids(), slot.chance(), List.copyOf(notes));
    }

    private List<LayoutSlot> inputs() {
        List<LayoutSlot> result = items(recipe.items());
        result.addAll(fluids(recipe.fluids()));
        return result;
    }

    private List<LayoutSlot> outputs() {
        List<LayoutSlot> result = itemResults();
        result.addAll(fluidResults());
        return result;
    }

    private static LayoutSlot item(Role role, List<ItemStack> stacks, float chance, List<Component> notes) {
        return new LayoutSlot(role, 0, 0, stacks, List.of(), chance, notes);
    }

    private static List<LayoutSlot> items(List<CountedIngredient> ingredients) {
        List<LayoutSlot> result = new ArrayList<>();
        ingredients.forEach(ingredient -> result.add(item(Role.INPUT, ingredient.displayStacks(), 1, List.of())));
        return result;
    }

    private static List<LayoutSlot> fluids(List<FluidRequirement> requirements) {
        List<LayoutSlot> result = new ArrayList<>();
        for (FluidRequirement requirement : requirements) {
            List<FluidAmount> options = requirement.options().stream().map(fluid -> new FluidAmount(fluid, requirement.amount())).toList();
            result.add(new LayoutSlot(Role.INPUT, 0, 0, List.of(), options, 1, List.of()));
        }
        return result;
    }

    private List<LayoutSlot> extras() {
        List<LayoutSlot> result = new ArrayList<>();
        recipe.catalyst().ifPresent(catalyst -> result.add(item(Role.CATALYST, catalyst.displayStacks(), 1, List.of(ViewerText.of("catalyst").withStyle(ChatFormatting.GOLD)))));
        recipe.container().ifPresent(container -> result.add(item(Role.CONTAINER, container.displayStacks(), 1, List.of(ViewerText.of("container").withStyle(ChatFormatting.GRAY)))));
        return result;
    }

    private List<LayoutSlot> itemResults() {
        List<LayoutSlot> result = new ArrayList<>();
        for (ItemResult entry : recipe.results()) {
            result.add(item(Role.OUTPUT, List.of(entry.stack()), entry.chance(), List.of()));
        }
        return result;
    }

    private List<LayoutSlot> fluidResults() {
        List<LayoutSlot> result = new ArrayList<>();
        recipe.fluidResults().forEach(fluid -> result.add(new LayoutSlot(Role.OUTPUT, 0, 0, List.of(), List.of(fluid), 1, List.of())));
        return result;
    }

    private void addStats() {
        switch (recipe.kind()) {
            case TURBINE_FUEL, DECAY -> {
                stats.add(new Stat(Stat.Icon.ENERGY, ViewerText.of("su", ViewerText.compact(recipe.energy())), lines("generates", ViewerText.number(recipe.energy()))));
                stats.add(new Stat(Stat.Icon.SPEED, ViewerText.of("rpm", recipe.speed()), lines("generated_speed", recipe.speed())));
                stats.add(new Stat(Stat.Icon.TIME, ViewerText.time(recipe.duration()), lines(recipe.kind() == MachineRecipeType.DECAY ? "decay_time" : "burn_time")));
            }
            case FISSION -> {
                stats.add(new Stat(Stat.Icon.HEAT, ViewerText.of("heat_levels", recipe.energy()), lines("reactor_heat", recipe.energy())));
                stats.add(new Stat(Stat.Icon.FLUX, ViewerText.time(recipe.duration()), lines("flux_time")));
            }
            case FUEL_COOLING -> stats.add(new Stat(Stat.Icon.TIME, ViewerText.time(recipe.duration()), lines("cooling_time")));
            case BREEDING -> stats.add(new Stat(Stat.Icon.FLUX, ViewerText.time(recipe.duration()), lines("flux_time")));
            case IRRADIATION -> stats.add(new Stat(Stat.Icon.FLUX, ViewerText.time(recipe.duration()), lines("flux_time")));
            case COLLISION -> {
                stats.add(new Stat(Stat.Icon.BEAM, ViewerText.of("mev", recipe.energy()), lines("beam_energy", recipe.energy())));
                stats.add(new Stat(Stat.Icon.TIME, ViewerText.time(recipe.duration()), lines("beam_time")));
            }
            case FUSION -> {
                int ignition = Math.max(IGNITION_SPEED, recipe.minSpeed());
                stats.add(new Stat(Stat.Icon.ENERGY, ViewerText.of("su", ViewerText.compact(recipe.energy())), lines("generates", ViewerText.number(recipe.energy()))));
                stats.add(new Stat(Stat.Icon.SPEED, ViewerText.of("rpm", ignition), lines("ignition", ignition)));
                stats.add(new Stat(Stat.Icon.TIME, ViewerText.time(recipe.duration()), lines("burn_time")));
            }
            default -> {
                if (recipe.heat() != HeatRequirement.NONE) {
                    stats.add(new Stat(Stat.Icon.HEAT, recipe.heat().displayName(), lines(recipe.heat().getSerializedName())));
                }
                addMachineSpeed();
            }
        }
    }

    private void addMachineSpeed() {
        if (recipe.minSpeed() > 0) {
            stats.add(new Stat(Stat.Icon.SPEED, ViewerText.of("rpm", recipe.minSpeed()), lines("min_speed", recipe.minSpeed())));
        }
        int speed = Math.max(64, recipe.minSpeed());
        stats.add(new Stat(Stat.Icon.TIME, ViewerText.time(recipe.duration() * 64 / speed), lines("machine_time", speed)));
    }

    private static List<Component> lines(String key, Object... args) {
        return List.of(ViewerText.of(key, args));
    }
}
