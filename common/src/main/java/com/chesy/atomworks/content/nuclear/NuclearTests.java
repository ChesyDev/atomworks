package com.chesy.atomworks.content.nuclear;

import com.chesy.atomworks.config.ModConfig;
import com.chesy.atomworks.gametest.MachineTests;
import com.chesy.atomworks.gametest.ModGameTests;
import com.chesy.atomworks.registry.ModBlocks;
import com.chesy.atomworks.registry.ModItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.steamEngine.SteamEngineBlock;
import com.simibubi.create.content.logistics.vault.ItemVaultBlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;


/** Game tests of the reactor and of radiation. */
final class NuclearTests {
    private static final BlockPos CORE = new BlockPos(4, 2, 4);

    private NuclearTests() {
    }

    static void init() {
        ModGameTests.add("fission_core_heats", 400, NuclearTests::coreHeats);
        ModGameTests.add("fission_neighbours", 500, NuclearTests::neighboursRaiseFlux);
        ModGameTests.add("fission_control_rod", 600, NuclearTests::controlRodStopsCore);
        ModGameTests.add("fission_conversion", 200, NuclearTests::fuelAndSampleConvert);
        ModGameTests.add("fission_boiler", 500, NuclearTests::boilerTakesHeat);
        ModGameTests.add("fission_water", 300, NuclearTests::waterCools);
        ModGameTests.add("fission_meltdown", 400, NuclearTests::meltdownWithoutGriefing);
        ModGameTests.add("radiation_items", 20, NuclearTests::itemsRadiate);
        ModGameTests.add("radiation_containers", 20, NuclearTests::containersRadiate);
        ModGameTests.add("radiation_spots", 60, NuclearTests::spotsAndLead);
        ModGameTests.add("radiation_sickness", 60, NuclearTests::playerGetsSick);
    }

    private static FissionCoreBlockEntity core(GameTestHelper helper, BlockPos pos, String fuel) {
        helper.setBlock(pos, NuclearContent.FISSION_CORE.get());
        FissionCoreBlockEntity core = helper.getBlockEntity(pos);
        if (fuel != null) {
            core.inventory().setItem(FissionCoreBlockEntity.FUEL, ModItems.stack(fuel).copyWithCount(2));
        }
        return core;
    }

    private static float heat(GameTestHelper helper, BlockPos pos) {
        return BoilerHeater.findHeat(helper.getLevel(), helper.absolutePos(pos), helper.getBlockState(pos));
    }

    private static void coreHeats(GameTestHelper helper) {
        FissionCoreBlockEntity core = core(helper, CORE, "uranium_fuel_rod");
        helper.assertTrue(heat(helper, CORE) < 0, "A cold core must not give heat");
        helper.succeedWhen(() -> {
            helper.assertTrue(core.temperature() > 100, "Core stays cold, " + core.temperature());
            helper.assertTrue(heat(helper, CORE) == 1, "Expected one heat level, got " + heat(helper, CORE));
            helper.assertTrue(core.comparatorSignal() > 0, "No comparator signal");
        });
    }

    private static void neighboursRaiseFlux(GameTestHelper helper) {
        FissionCoreBlockEntity core = core(helper, CORE, "uranium_fuel_rod");
        core(helper, CORE.north(), "uranium_fuel_rod");
        FissionCoreBlockEntity empty = core(helper, CORE.south(), null);
        helper.setBlock(CORE.east(), NuclearContent.GRAPHITE_MODERATOR.get());
        helper.setBlock(CORE.west(), NuclearContent.GRAPHITE_MODERATOR.get());
        helper.succeedWhen(() -> {
            helper.assertTrue(core.flux() > 0.48f, "Flux is only " + core.flux());
            helper.assertTrue(empty.flux() > 0.08f && empty.boilerHeat() < 0, "The empty core should only collect flux");
        });
    }

    private static void controlRodStopsCore(GameTestHelper helper) {
        FissionCoreBlockEntity core = core(helper, CORE, "mox_fuel_rod");
        helper.setBlock(CORE.east(), NuclearContent.CONTROL_ROD_DRIVE.get());
        ControlRodDriveBlockEntity drive = helper.getBlockEntity(CORE.east());
        float[] hottest = {0};
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(core.flux() > 0.3f && heat(helper, CORE) >= 2, "The core did not start, flux " + core.flux());
            hottest[0] = core.temperature();
            helper.setBlock(CORE.east(2), Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(210, () -> helper.succeedWhen(() -> {
            helper.assertTrue(drive.depth() == 1, "The rod is only " + drive.depth() + " in");
            helper.assertTrue(core.flux() < 0.01f && heat(helper, CORE) < 0, "The core still runs, flux " + core.flux());
            helper.assertTrue(core.temperature() < hottest[0], "The core does not cool down");
        }));
    }

    private static void fuelAndSampleConvert(GameTestHelper helper) {
        FissionCoreBlockEntity core = core(helper, CORE, "uranium_fuel_rod");
        core.inventory().setItem(FissionCoreBlockEntity.SAMPLE, ModItems.stack("thorium_ingot"));
        core.setProgress(0.9999f, 0.9999f);
        helper.succeedWhen(() -> {
            helper.assertTrue(core.inventory().getItem(FissionCoreBlockEntity.SPENT).is(ModItems.get("hot_spent_fuel_rod")), "No spent fuel");
            helper.assertTrue(core.inventory().getItem(FissionCoreBlockEntity.PRODUCT).is(ModItems.get("protactinium_ingot")), "No irradiated item");
            helper.assertTrue(core.inventory().getItem(FissionCoreBlockEntity.FUEL).getCount() == 1, "The next rod is missing");
        });
    }

    /** A real boiler of four tanks with one engine on top of a core. */
    private static void boilerTakesHeat(GameTestHelper helper) {
        BlockPos base = CORE.below();
        FissionCoreBlockEntity core = core(helper, base, "uranium_fuel_rod");
        for (int i = 1; i <= 4; i++) {
            helper.setBlock(base.above(i), AllBlocks.FLUID_TANK.get());
        }
        BlockState engine = AllBlocks.STEAM_ENGINE.get().defaultBlockState().setValue(SteamEngineBlock.FACE, AttachFace.WALL).setValue(SteamEngineBlock.FACING, Direction.EAST);
        helper.setBlock(base.above(2).east(), engine);
        helper.succeedWhen(() -> {
            FluidTankBlockEntity tank = helper.getBlockEntity(base.above());
            helper.assertTrue(tank.getControllerBE().boiler.isActive(), "The boiler has no engine");
            helper.assertTrue(tank.getControllerBE().boiler.activeHeat == Math.round(core.boilerHeat()) && core.boilerHeat() > 0,
                "Boiler heat " + tank.getControllerBE().boiler.activeHeat + ", core heat " + core.boilerHeat());
        });
    }

    private static void waterCools(GameTestHelper helper) {
        FissionCoreBlockEntity core = core(helper, CORE, "uranium_fuel_rod");
        core.setTemperature(1100);
        core.coolant().set(Fluids.WATER, 4000);
        helper.succeedWhen(() -> {
            helper.assertTrue(core.temperature() < 800, "Water does not cool, " + core.temperature());
            helper.assertTrue(core.coolant().amount() < 4000 && core.coolant().amount() > 0, "Wrong water use " + core.coolant().amount());
        });
    }

    private static void meltdownWithoutGriefing(GameTestHelper helper) {
        ModConfig.meltdownDestroysBlocks = false;
        FissionCoreBlockEntity core = core(helper, CORE, "mox_fuel_rod");
        core.setTemperature(2500);
        helper.succeedWhen(() -> {
            helper.assertTrue(core.inventory().isEmpty(), "The fuel is still there, countdown " + core.countdown());
            helper.assertBlockPresent(NuclearContent.FISSION_CORE.get(), CORE);
            helper.assertBlockPresent(Blocks.SMOOTH_STONE, CORE.below());
            float dose = RadiationData.of(helper.getLevel()).strengthAt(helper.getLevel(), helper.absoluteVec(Vec3.atCenterOf(CORE.above(2))));
            helper.assertTrue(dose > 2, "The area is not contaminated, " + dose);
            ModConfig.meltdownDestroysBlocks = true;
        });
    }

    private static void itemsRadiate(GameTestHelper helper) {
        float uranium = Radiation.ofStack(ModItems.stack("uranium_ingot"));
        float plutonium = Radiation.ofStack(ModItems.stack("plutonium_ingot"));
        helper.assertTrue(uranium > 0 && plutonium > uranium * 5, "Uranium " + uranium + ", plutonium " + plutonium);
        helper.assertTrue(Radiation.ofStack(ModItems.stack("plutonium_ingot").copyWithCount(16)) > plutonium * 4, "A stack must be stronger than one ingot");
        helper.assertTrue(Radiation.ofStack(ModItems.stack("uranium_nugget")) < uranium / 8, "A nugget is too strong");
        helper.assertTrue(Radiation.ofStack(ModItems.stack("uranium_block")) > uranium * 8, "A block is too weak");
        helper.assertTrue(Radiation.ofStack(ModItems.stack("spent_fuel_rod")) >= 1, "Spent fuel is too weak");
        helper.assertTrue(Radiation.ofStack(ModItems.stack("oganesson_ion_trap")) == 0, "Ion traps are shielded");
        helper.assertTrue(Radiation.ofStack(new ItemStack(Items.IRON_INGOT)) == 0 && Radiation.ofStack(ModItems.stack("titanium_ingot")) == 0, "Stable items must be clean");
        helper.succeed();
    }

    private static void containersRadiate(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 1, 4);
        ServerPlayer player = MachineTests.player(helper);
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 1, 4))));
        helper.setBlock(pos, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(pos);
        helper.assertTrue(RadiationSources.contents(chest) == 0, "An empty chest radiates");
        chest.setItem(5, ModItems.stack("spent_fuel_rod"));
        float dose = Radiation.ofStack(ModItems.stack("spent_fuel_rod"));
        helper.assertTrue(RadiationSources.contents(chest) == dose, "The chest stops the radiation");
        float open = RadiationSources.measure(player);
        helper.assertTrue(open > dose / 4, "Only " + open + " reaches the player");
        helper.setBlock(new BlockPos(3, 1, 4), ModBlocks.get("lead_lined_casing"));
        helper.setBlock(new BlockPos(3, 2, 4), ModBlocks.get("lead_lined_casing"));
        float shielded = RadiationSources.measure(player);
        helper.assertTrue(shielded < open / 2, "Lead does not help, " + open + " and " + shielded);
        chest.clearContent();
        chest.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 1);
        helper.assertTrue(RadiationSources.contents(chest) == 0, "Treasure is not radioactive");
        CompoundTag saved = chest.saveWithoutMetadata(helper.getLevel().registryAccess());
        helper.assertTrue(saved.contains("LootTable"), "The treasure was rolled");
        helper.setBlock(new BlockPos(6, 1, 6), AllBlocks.ITEM_VAULT.get());
        ItemVaultBlockEntity vault = helper.getBlockEntity(new BlockPos(6, 1, 6));
        vault.getInventoryOfBlock().setStackInSlot(0, ModItems.stack("spent_fuel_rod"));
        helper.assertTrue(RadiationSources.contents(vault) == dose, "The vault stops the radiation");
        helper.succeed();
    }

    private static void spotsAndLead(GameTestHelper helper) {
        BlockPos spot = helper.absolutePos(new BlockPos(1, 2, 4));
        Vec3 target = Vec3.atCenterOf(helper.absolutePos(new BlockPos(5, 2, 4)));
        float open = RadiationSources.reaching(helper.getLevel(), spot, 10, target);
        helper.setBlock(new BlockPos(3, 2, 4), ModBlocks.get("lead_lined_casing"));
        float shielded = RadiationSources.reaching(helper.getLevel(), spot, 10, target);
        helper.assertTrue(open > 1.5f && shielded < open * 0.25f, "Open " + open + ", behind lead " + shielded);
        helper.succeed();
    }

    private static void playerGetsSick(GameTestHelper helper) {
        ServerPlayer player = MachineTests.player(helper);
        float before = RadiationSources.measure(player);
        player.getInventory().add(ModItems.stack("plutonium_ingot").copyWithCount(64));
        float exposure = RadiationSources.measure(player);
        helper.assertTrue(exposure - before > 2, "The inventory adds only " + (exposure - before));
        for (int second = 0; second < 15; second++) {
            Radiation.absorb(player, exposure);
        }
        helper.assertTrue(player.hasEffect(Radiation.sickness()) && player.getEffect(Radiation.sickness()).getAmplifier() > 0, "Not sick with a dose of " + Radiation.dose(player));
        Radiation.cure(player);
        helper.assertTrue(!player.hasEffect(Radiation.sickness()) && Radiation.dose(player) == 0, "The cure does nothing");
        player.setItemSlot(EquipmentSlot.HEAD, ModItems.stack("hazmat_helmet"));
        player.setItemSlot(EquipmentSlot.CHEST, ModItems.stack("hazmat_chestplate"));
        player.setItemSlot(EquipmentSlot.LEGS, ModItems.stack("hazmat_leggings"));
        player.setItemSlot(EquipmentSlot.FEET, ModItems.stack("hazmat_boots"));
        helper.assertTrue(Radiation.armorFactor(player) == 0, "The hazmat suit lets " + Radiation.armorFactor(player) + " through");
        helper.succeed();
    }
}
