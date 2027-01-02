package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.config.ModConfig;
import com.chesy.atomworks.content.equipment.CanisterItem;
import com.chesy.atomworks.fluid.FluidAmount;
import com.chesy.atomworks.registry.ModComponents;
import com.chesy.atomworks.registry.ModFluids;
import com.chesy.atomworks.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** What the unstable elements turn into and how fast. The times are much shorter than the real ones but keep their order. */
public final class Decay {
    private static final int TICKS_PER_MINUTE = 1200;
    private static final int MB_PER_NUGGET = 250;
    private static final String[] FORMS = {"_ingot", "_nugget", "_dust"};

    private record Rule(String product, int halfLife) {
    }

    /** Slots of a chest, a vault or a player. */
    interface Slots {
        int size();

        ItemStack get(int slot);

        void set(int slot, ItemStack stack);

        default boolean accepts(int slot, ItemStack stack) {
            return true;
        }
    }

    private static final Map<String, Rule> RULES = rules();
    private static final Map<Item, Rule> ITEMS = new HashMap<>();
    /** The server tells its players if decay is on, the tooltips need to know. */
    static boolean shown = true;

    private Decay() {
    }

    private static Map<String, Rule> rules() {
        Map<String, Rule> rules = new HashMap<>();
        metal(rules, "francium", "radium", 20);
        metal(rules, "einsteinium", "berkelium", 120);
        metal(rules, "polonium", "lead", 180);
        metal(rules, "berkelium", "californium", 240);
        metal(rules, "californium", "curium", 360);
        add(rules, "astatine", "bismuth_ingot", 30);
        add(rules, "astatine_dust", "bismuth_dust", 30);
        trap(rules, "oganesson", "livermorium", 20);
        trap(rules, "tennessine", "moscovium", 20);
        trap(rules, "livermorium", "flerovium", 20);
        trap(rules, "moscovium", "nihonium", 20);
        trap(rules, "flerovium", "copernicium", 20);
        trap(rules, "nihonium", "roentgenium", 20);
        trap(rules, "copernicium", "darmstadtium", 20);
        trap(rules, "roentgenium", "meitnerium", 20);
        trap(rules, "darmstadtium", "hassium", 20);
        trap(rules, "meitnerium", "bohrium", 20);
        trap(rules, "hassium", "seaborgium", 20);
        trap(rules, "bohrium", "dubnium", 20);
        trap(rules, "seaborgium", "rutherfordium", 20);
        trap(rules, "nobelium", "fermium", 25);
        trap(rules, "rutherfordium", "nobelium", 25);
        trap(rules, "lawrencium", "mendelevium", 30);
        trap(rules, "dubnium", "lawrencium", 40);
        trap(rules, "mendelevium", "empty", 150);
        trap(rules, "fermium", "empty", 180);
        return rules;
    }

    private static void metal(Map<String, Rule> rules, String element, String daughter, int minutes) {
        for (String form : FORMS) {
            add(rules, element + form, daughter + form, minutes);
        }
    }

    private static void trap(Map<String, Rule> rules, String element, String daughter, int minutes) {
        add(rules, element + "_ion_trap", daughter + "_ion_trap", minutes);
    }

    private static void add(Map<String, Rule> rules, String item, String product, int minutes) {
        rules.put(item, new Rule(product, minutes * TICKS_PER_MINUTE));
    }

    /** One of each item that decays, for the recipe viewers. */
    public static List<String> items() {
        return RULES.keySet().stream().sorted().toList();
    }

    /** Ticks until half of the gas is gone, 0 when it is stable. */
    static int halfLife(Fluid fluid) {
        return fluid == ModFluids.get("radon") ? 60 * TICKS_PER_MINUTE : fluid == ModFluids.get("tritium") ? 480 * TICKS_PER_MINUTE : 0;
    }

    /** Gas that a decaying gas leaves behind, null for radon, which becomes solid lead. */
    @Nullable
    static Fluid gasProduct(Fluid fluid) {
        return fluid == ModFluids.get("tritium") ? ModFluids.get("helium_3") : null;
    }

    /** Lead from decayed radon. Small amounts only give a nugget from time to time. */
    static ItemStack lead(int radon, RandomSource random) {
        return ModItems.stack("lead_nugget").copyWithCount(radon / MB_PER_NUGGET + (random.nextInt(MB_PER_NUGGET) < radon % MB_PER_NUGGET ? 1 : 0));
    }

    static int halfLife(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        if (stack.getItem() instanceof CanisterItem) {
            return halfLife(ModComponents.fluid(stack).fluid());
        }
        Rule rule = rule(stack.getItem());
        return rule == null ? 0 : rule.halfLife;
    }

    @Nullable
    private static Rule rule(Item item) {
        if (ITEMS.isEmpty()) {
            Map<Item, Rule> items = new HashMap<>();
            RULES.forEach((id, rule) -> items.put(ModItems.get(id), rule));
            ITEMS.putAll(items);
        }
        return ITEMS.get(item);
    }

    /** A closed canister keeps all of its contents, so it changes as a whole. */
    static List<ItemStack> products(ItemStack stack, int count, RandomSource random) {
        List<ItemStack> products = new ArrayList<>();
        if (!(stack.getItem() instanceof CanisterItem)) {
            products.add(ModItems.stack(rule(stack.getItem()).product).copyWithCount(count));
            return products;
        }
        FluidAmount contents = ModComponents.fluid(stack);
        Fluid gas = gasProduct(contents.fluid());
        ItemStack canister = stack.copyWithCount(count);
        ModComponents.setFluid(canister, gas == null ? FluidAmount.EMPTY : new FluidAmount(gas, contents.amount()));
        products.add(canister);
        ItemStack lead = gas == null ? lead(contents.amount() * count, random) : ItemStack.EMPTY;
        if (!lead.isEmpty()) {
            products.add(lead);
        }
        return products;
    }

    private static double chance(int halfLife, double ticks) {
        return 1 - Math.pow(2, -ticks / halfLife);
    }

    /** How many of a number of atoms, items or mB decay in this time. */
    static int sample(int count, int halfLife, double ticks, RandomSource random) {
        double chance = chance(halfLife, ticks);
        if (count > 100) {
            double expected = count * chance;
            return Math.min(count, Mth.floor(expected) + (random.nextDouble() < Mth.frac(expected) ? 1 : 0));
        }
        int decayed = 0;
        for (int i = 0; i < count; i++) {
            if (random.nextDouble() < chance) {
                decayed++;
            }
        }
        return decayed;
    }

    /** Returns true if something changed. */
    static boolean decay(Slots slots, double ticks, RandomSource random) {
        boolean changed = false;
        for (int slot = 0; slot < slots.size(); slot++) {
            ItemStack stack = slots.get(slot);
            int halfLife = halfLife(stack);
            int count = halfLife == 0 ? 0 : sample(stack.getCount(), halfLife, ticks, random);
            if (count > 0) {
                changed |= replace(slots, slot, count, random);
            }
        }
        return changed;
    }

    /** Without room for the products nothing happens, so nobody loses an item to a full chest. */
    private static boolean replace(Slots slots, int slot, int count, RandomSource random) {
        ItemStack[] after = new ItemStack[slots.size()];
        for (int i = 0; i < after.length; i++) {
            after[i] = slots.get(i);
        }
        ItemStack stack = after[slot];
        after[slot] = stack.getCount() == count ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - count);
        Set<Integer> touched = new LinkedHashSet<>();
        touched.add(slot);
        for (ItemStack product : products(stack, count, random)) {
            if (!place(slots, after, touched, slot, product)) {
                return false;
            }
        }
        touched.forEach(index -> slots.set(index, after[index]));
        return true;
    }

    /** Adds to stacks of the same item first, then to the slot of the old item, then to any free one. */
    private static boolean place(Slots slots, ItemStack[] after, Set<Integer> touched, int home, ItemStack product) {
        ItemStack rest = product.copy();
        for (int i = 0; i < after.length && !rest.isEmpty(); i++) {
            int moved = Math.min(rest.getCount(), after[i].getMaxStackSize() - after[i].getCount());
            if (moved > 0 && ItemStack.isSameItemSameComponents(after[i], rest)) {
                after[i] = after[i].copyWithCount(after[i].getCount() + moved);
                touched.add(i);
                rest.shrink(moved);
            }
        }
        for (int i = -1; i < after.length && !rest.isEmpty(); i++) {
            int slot = i < 0 ? home : i;
            if (after[slot].isEmpty() && slots.accepts(slot, rest)) {
                after[slot] = rest.split(rest.getMaxStackSize());
                touched.add(slot);
            }
        }
        return rest.isEmpty();
    }

    /** Puts a new item into the slots. Returns false if there is no room. */
    static boolean insert(Slots slots, ItemStack stack) {
        ItemStack[] after = new ItemStack[slots.size()];
        for (int i = 0; i < after.length; i++) {
            after[i] = slots.get(i);
        }
        Set<Integer> touched = new LinkedHashSet<>();
        if (after.length == 0 || !place(slots, after, touched, 0, stack)) {
            return false;
        }
        touched.forEach(index -> slots.set(index, after[index]));
        return true;
    }

    /** Adds the half-life to a tooltip. */
    public static void describe(ItemStack stack, List<Component> tooltip) {
        int minutes = halfLife(stack) / TICKS_PER_MINUTE;
        if (minutes == 0 || !shown) {
            return;
        }
        Component time = minutes < 60 ? Component.translatable("tooltip.atomworks.minutes", minutes)
            : Component.translatable("tooltip.atomworks.hours", minutes % 60 == 0 ? String.valueOf(minutes / 60) : String.valueOf(minutes / 60f));
        ItemStack product = stack.getItem() instanceof CanisterItem && gasProduct(ModComponents.fluid(stack).fluid()) == null
            ? ModItems.stack("lead_nugget") : products(stack, 1, RandomSource.create(0)).get(0);
        tooltip.add(Component.translatable("tooltip.atomworks.decay", product.getHoverName(), time).withStyle(ChatFormatting.DARK_GREEN));
    }

    static boolean enabled() {
        return ModConfig.radioactiveDecay;
    }
}
