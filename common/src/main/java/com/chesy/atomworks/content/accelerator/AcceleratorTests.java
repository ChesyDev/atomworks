package com.chesy.atomworks.content.accelerator;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.gametest.MachineTests;
import com.chesy.atomworks.gametest.ModGameTests;
import com.chesy.atomworks.recipe.CountedIngredient;
import com.chesy.atomworks.recipe.HeatRequirement;
import com.chesy.atomworks.recipe.ItemResult;
import com.chesy.atomworks.recipe.MachineRecipe;
import com.chesy.atomworks.recipe.MachineRecipeType;
import com.chesy.atomworks.registry.ModFluids;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Rings of 16 blocks on the floor of the test room, five blocks long on every side. */
final class AcceleratorTests {
    private static final int LOW = 2;
    private static final int HIGH = 6;
    private static final BlockPos INJECTOR = new BlockPos(4, 2, LOW);
    private static final BlockPos CHAMBER = new BlockPos(4, 2, HIGH);
    private static final BlockPos GAP = new BlockPos(HIGH, 2, 4);
    private static final List<BlockPos> MAGNETS = List.of(new BlockPos(LOW, 2, 3), new BlockPos(LOW, 2, 4));
    private static final ResourceLocation RECIPE = Constants.id("gametest/collision");

    private AcceleratorTests() {
    }

    static void add() {
        ModGameTests.add("accelerator_pipes_connect", 100, AcceleratorTests::pipesConnect);
        ModGameTests.add("accelerator_ring_closed", 100, AcceleratorTests::ringIsClosed);
        ModGameTests.add("accelerator_ring_open", 200, AcceleratorTests::ringIsOpen);
        ModGameTests.add("accelerator_ring_parts", 200, AcceleratorTests::ringNeedsParts);
        ModGameTests.add("accelerator_helium", 200, AcceleratorTests::magnetsShareHelium);
        ModGameTests.add("accelerator_collision", 900, AcceleratorTests::collision);
        ModGameTests.add("accelerator_too_weak", 900, AcceleratorTests::weakRing);
    }

    private static List<BlockPos> path() {
        List<BlockPos> path = new ArrayList<>();
        for (int x = LOW; x < HIGH; x++) {
            path.add(new BlockPos(x, 2, LOW));
        }
        for (int z = LOW; z < HIGH; z++) {
            path.add(new BlockPos(HIGH, 2, z));
        }
        for (int x = HIGH; x > LOW; x--) {
            path.add(new BlockPos(x, 2, HIGH));
        }
        for (int z = HIGH; z > LOW; z--) {
            path.add(new BlockPos(LOW, 2, z));
        }
        return path;
    }

    private static void place(GameTestHelper helper, Player player, ItemLike block, BlockPos pos) {
        ItemStack stack = new ItemStack(block);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.placeAt(player, stack, pos.below(), Direction.UP);
    }

    /** Builds the ring block by block like a player would, so the pipes have to find their shape. */
    private static void buildRing(GameTestHelper helper, Set<BlockPos> leaveOut) {
        Player player = MachineTests.mockPlayer(helper, GameType.CREATIVE);
        for (BlockPos pos : path()) {
            if (leaveOut.contains(pos)) {
                continue;
            }
            Block block = pos.equals(INJECTOR) ? AcceleratorContent.ION_INJECTOR.get() : pos.equals(CHAMBER) ? AcceleratorContent.COLLISION_CHAMBER.get()
                : MAGNETS.contains(pos) ? AcceleratorContent.SUPERCONDUCTING_MAGNET.get() : AcceleratorContent.BEAM_PIPE.get();
            place(helper, player, block, pos);
        }
        helper.setBlock(INJECTOR, helper.getBlockState(INJECTOR).setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.SOUTH));
    }

    private static IonInjectorBlockEntity injector(GameTestHelper helper) {
        return MachineTests.entity(helper, INJECTOR);
    }

    private static CollisionChamberBlockEntity chamber(GameTestHelper helper) {
        return MachineTests.entity(helper, CHAMBER);
    }

    private static void pipesConnect(GameTestHelper helper) {
        Player player = MachineTests.mockPlayer(helper, GameType.CREATIVE);
        for (BlockPos pos : path()) {
            place(helper, player, AcceleratorContent.BEAM_PIPE.get(), pos);
        }
        BeamRing ring = BeamRing.scan(helper.getLevel(), helper.absolutePos(new BlockPos(LOW, 2, LOW)));
        helper.assertTrue(ring.status() == BeamRing.Status.NO_CHAMBER, "Pipes do not form a ring: " + ring.status() + " at " + ring.problem());
        helper.assertTrue(ring.length() == 16, "Ring has " + ring.length() + " blocks");
        helper.assertTrue(helper.getBlockState(new BlockPos(HIGH, 2, HIGH)).getValue(BeamPipeBlock.SHAPE) == BeamShape.NORTH_WEST, "Wrong corner");
        helper.assertTrue(helper.getBlockState(new BlockPos(LOW, 2, 4)).getValue(BeamPipeBlock.LEGS), "No legs on solid ground");
        helper.succeed();
    }

    private static void ringIsClosed(GameTestHelper helper) {
        buildRing(helper, Set.of());
        helper.succeedWhen(() -> {
            BeamRing ring = injector(helper).ring();
            helper.assertTrue(ring.isClosed(), "Ring is " + ring.status() + " at " + ring.problem());
            helper.assertTrue(ring.length() == 16, "Ring has " + ring.length() + " blocks");
            helper.assertTrue(ring.magnets().size() == 2 && ring.coldMagnets() == 0, "Magnets are not counted");
            helper.assertTrue(helper.absolutePos(CHAMBER).equals(ring.chamber()), "Chamber not found");
            helper.assertTrue(chamber(helper).injector() == injector(helper), "Chamber does not know its injector");
        });
    }

    private static void ringIsOpen(GameTestHelper helper) {
        buildRing(helper, Set.of(GAP));
        helper.runAfterDelay(5, () -> {
            BeamRing ring = injector(helper).ring();
            helper.assertTrue(ring.status() == BeamRing.Status.OPEN, "Open ring is " + ring.status());
            helper.assertTrue(helper.absolutePos(GAP).equals(ring.problem()), "Gap reported at " + ring.problem());
            helper.assertTrue(ring.length() == 15, "Counted " + ring.length() + " blocks");
            place(helper, MachineTests.mockPlayer(helper, GameType.CREATIVE), AcceleratorContent.BEAM_PIPE.get(), GAP);
        });
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(injector(helper).ring().isClosed(), "Ring did not close");
            helper.setBlock(GAP, Blocks.AIR);
        });
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(injector(helper).ring().status() == BeamRing.Status.OPEN, "Broken pipe was not noticed");
            helper.succeed();
        });
    }

    private static void ringNeedsParts(GameTestHelper helper) {
        buildRing(helper, Set.of());
        helper.runAfterDelay(5, () -> {
            helper.destroyBlock(CHAMBER);
            place(helper, MachineTests.mockPlayer(helper, GameType.CREATIVE), AcceleratorContent.BEAM_PIPE.get(), CHAMBER);
        });
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(injector(helper).ring().status() == BeamRing.Status.NO_CHAMBER, "Ring without chamber is " + injector(helper).ring().status());
            for (BlockPos pos : new BlockPos[]{CHAMBER, GAP}) {
                helper.destroyBlock(pos);
                place(helper, MachineTests.mockPlayer(helper, GameType.CREATIVE), AcceleratorContent.COLLISION_CHAMBER.get(), pos);
            }
        });
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(injector(helper).ring().status() == BeamRing.Status.TWO_CHAMBERS, "Ring with two chambers is " + injector(helper).ring().status());
            helper.succeed();
        });
    }

    private static void magnetsShareHelium(GameTestHelper helper) {
        buildRing(helper, Set.of());
        SuperconductingMagnetBlockEntity first = MachineTests.entity(helper, MAGNETS.get(0));
        SuperconductingMagnetBlockEntity second = MachineTests.entity(helper, MAGNETS.get(1));
        helper.assertTrue(first.helium().insert(ModFluids.get("liquid_nitrogen"), 100, false) == 0, "Magnet takes nitrogen");
        first.helium().insert(ModFluids.get("liquid_helium"), 400, false);
        helper.succeedWhen(() -> {
            helper.assertTrue(second.helium().amount() >= 199, "Helium was not shared, second magnet has " + second.helium().amount());
            helper.assertTrue(first.isCold() && second.isCold(), "Magnets are not cold");
            helper.assertTrue(injector(helper).ring().coldMagnets() == 2, "Injector does not count cold magnets");
        });
    }

    private static CountedIngredient item(Item item) {
        return new CountedIngredient(Ingredient.of(item), 1, Optional.empty());
    }

    /** Diamond and emerald give an amethyst shard at 30 MeV. */
    private static void addRecipe(GameTestHelper helper) {
        RecipeManager manager = helper.getLevel().getRecipeManager();
        if (manager.byKey(RECIPE).isPresent()) {
            return;
        }
        List<Recipe<?>> recipes = new ArrayList<>(manager.getRecipes());
        recipes.add(new MachineRecipe(RECIPE, MachineRecipeType.COLLISION, List.of(item(Items.DIAMOND), item(Items.EMERALD)), Optional.empty(),
            Optional.of(item(Items.GLASS_BOTTLE)), List.of(), List.of(new ItemResult(new ItemStack(Items.AMETHYST_SHARD), 1)), List.of(), 80, HeatRequirement.NONE, 0, 30, 0));
        manager.replaceRecipes(recipes);
    }

    private static void load(GameTestHelper helper) {
        addRecipe(helper);
        buildRing(helper, Set.of());
        MachineTests.motor(helper, INJECTOR.north(), Direction.SOUTH, 256);
        chamber(helper).inventory().setItem(CollisionChamberBlockEntity.TARGET, new ItemStack(Items.DIAMOND, 2));
        chamber(helper).inventory().setItem(CollisionChamberBlockEntity.TRAP, new ItemStack(Items.GLASS_BOTTLE, 2));
        injector(helper).inventory().setItem(0, new ItemStack(Items.EMERALD, 1));
    }

    private static void collision(GameTestHelper helper) {
        load(helper);
        SuperconductingMagnetBlockEntity magnet = MachineTests.entity(helper, MAGNETS.get(0));
        magnet.helium().insert(ModFluids.get("liquid_helium"), 1000, false);
        helper.succeedWhen(() -> {
            ItemStack result = chamber(helper).inventory().getItem(CollisionChamberBlockEntity.RESULT);
            helper.assertTrue(result.is(Items.AMETHYST_SHARD), "No product, beam has " + injector(helper).energy() + " MeV, problem " + injector(helper).problem());
            helper.assertTrue(chamber(helper).inventory().getItem(CollisionChamberBlockEntity.TARGET).getCount() == 1, "Target was not used once");
            helper.assertTrue(chamber(helper).inventory().getItem(CollisionChamberBlockEntity.TRAP).getCount() == 1, "Trap was not used once");
            helper.assertTrue(injector(helper).inventory().getItem(0).isEmpty(), "Projectile was not used");
            helper.assertTrue(magnet.helium().amount() < 500, "No helium was used");
        });
    }

    /** Without helium the ring only reaches 24 MeV. */
    private static void weakRing(GameTestHelper helper) {
        load(helper);
        helper.runAfterDelay(500, () -> {
            helper.assertTrue(injector(helper).problem() == IonInjectorBlockEntity.Problem.TOO_WEAK, "Problem is " + injector(helper).problem());
            helper.assertTrue(Math.abs(injector(helper).energy() - 24) < 0.1f, "Beam has " + injector(helper).energy() + " MeV");
            helper.assertTrue(chamber(helper).inventory().getItem(CollisionChamberBlockEntity.RESULT).isEmpty(), "Collision without energy");
            helper.succeed();
        });
    }
}
