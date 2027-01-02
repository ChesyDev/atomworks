package com.chesy.atomworks.content.control;

import com.chesy.atomworks.content.electric.BatteryBlockEntity;
import com.chesy.atomworks.content.electric.ElectricContent;
import com.chesy.atomworks.content.nuclear.FissionCoreBlockEntity;
import com.chesy.atomworks.content.nuclear.NuclearContent;
import com.chesy.atomworks.gametest.ModGameTests;
import com.chesy.atomworks.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;

final class ControlTests {
    private static final BlockPos MACHINE = new BlockPos(2, 2, 2);
    private static final BlockPos CONTROL = new BlockPos(6, 2, 6);

    private ControlTests() {
    }

    static void init() {
        ModGameTests.add("control_link_by_hand", 60, ControlTests::linkByHand);
        ModGameTests.add("control_gauge_reads", 100, ControlTests::gauge);
        ModGameTests.add("control_alarm", 100, ControlTests::alarm);
        ModGameTests.add("control_emergency_stop", 400, ControlTests::emergency);
    }

    private static InteractionResult click(GameTestHelper helper, Player player, ItemStack stack, BlockPos pos) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos absolute = helper.absolutePos(pos);
        return stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(absolute.getCenter().add(0, 0.5, 0), Direction.UP, absolute, false)));
    }

    private static void linkByHand(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.setBlock(MACHINE, NuclearContent.FISSION_CORE.get());
        helper.setBlock(CONTROL.below(), Blocks.STONE);
        ItemStack gauge = new ItemStack(ControlContent.GAUGE.get(), 2);
        click(helper, player, gauge, MACHINE);
        GlobalPos target = ControlItem.target(gauge);
        helper.assertTrue(target != null && target.pos().equals(helper.absolutePos(MACHINE)), "The item did not remember the machine");
        helper.assertTrue(click(helper, player, gauge, CONTROL.below()).consumesAction(), "Not placed");
        GaugeBlockEntity placed = helper.getBlockEntity(CONTROL);
        helper.assertTrue(placed.link() == ControlBlockEntity.Link.CONNECTED && gauge.getCount() == 1, "Not connected, " + placed.link());
        gauge.set(ControlContent.TARGET.get(), GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(CONTROL).east(90)));
        helper.assertTrue(click(helper, player, gauge, CONTROL.below().below()) == InteractionResult.FAIL, "Placed too far away");
        ItemStack button = new ItemStack(ControlContent.BUTTON.get());
        helper.setBlock(MACHINE, ElectricContent.BATTERY.get());
        helper.assertTrue(click(helper, player, button, MACHINE) == InteractionResult.FAIL, "A battery can not be stopped");
        helper.succeed();
    }

    private static void gauge(GameTestHelper helper) {
        helper.setBlock(MACHINE, ElectricContent.BATTERY.get());
        BatteryBlockEntity battery = helper.getBlockEntity(MACHINE);
        battery.buffer().add(BatteryBlockEntity.CAPACITY / 2, false);
        helper.setBlock(CONTROL, ControlContent.GAUGE.get());
        GaugeBlockEntity gauge = helper.getBlockEntity(CONTROL);
        gauge.connect(helper.absolutePos(MACHINE));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.startSequence()
            .thenExecuteAfter(10, () -> {
                helper.assertTrue(gauge.reading() != null && gauge.reading().value().equals("50%") && gauge.comparator() == 8, "Wrong value " + gauge.reading());
                String key = gauge.reading().key();
                gauge.next(player);
                helper.assertTrue(!gauge.reading().key().equals(key), "The value did not change");
                helper.setBlock(MACHINE, Blocks.AIR);
            })
            .thenExecuteAfter(10, () -> helper.assertTrue(gauge.reading() == null && gauge.link() == ControlBlockEntity.Link.LOST, "Still shows a value"))
            .thenSucceed();
    }

    private static void alarm(GameTestHelper helper) {
        helper.setBlock(MACHINE, ElectricContent.BATTERY.get());
        BatteryBlockEntity battery = helper.getBlockEntity(MACHINE);
        for (BlockPos pos : new BlockPos[]{CONTROL, CONTROL.north(3)}) {
            helper.setBlock(pos, pos == CONTROL ? ControlContent.LIGHT.get() : ControlContent.SIREN.get());
            helper.<AlarmBlockEntity>getBlockEntity(pos).connect(helper.absolutePos(MACHINE));
        }
        AlarmBlockEntity light = helper.getBlockEntity(CONTROL);
        AlarmBlockEntity siren = helper.getBlockEntity(CONTROL.north(3));
        helper.startSequence()
            .thenExecuteAfter(10, () -> {
                helper.assertTrue(light.isActive() && siren.isActive(), "No alarm for an empty battery");
                battery.buffer().add(BatteryBlockEntity.CAPACITY, false);
            })
            .thenExecuteAfter(10, () -> {
                helper.assertTrue(!light.isActive() && !siren.isActive(), "The alarm does not stop");
                helper.setBlock(CONTROL.above(), Blocks.REDSTONE_BLOCK);
            })
            .thenExecuteAfter(10, () -> helper.assertTrue(light.isActive() && !siren.isActive(), "Redstone does not work"))
            .thenSucceed();
    }

    private static void emergency(GameTestHelper helper) {
        for (BlockPos pos : new BlockPos[]{MACHINE, MACHINE.north()}) {
            helper.setBlock(pos, NuclearContent.FISSION_CORE.get());
            helper.<FissionCoreBlockEntity>getBlockEntity(pos).inventory().setItem(0, ModItems.stack("mox_fuel_rod"));
        }
        FissionCoreBlockEntity core = helper.getBlockEntity(MACHINE);
        FissionCoreBlockEntity other = helper.getBlockEntity(MACHINE.north());
        helper.setBlock(CONTROL, ControlContent.BUTTON.get());
        helper.setBlock(CONTROL.east(), Blocks.REDSTONE_LAMP);
        EmergencyButtonBlockEntity button = helper.getBlockEntity(CONTROL);
        button.connect(helper.absolutePos(MACHINE));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        float[] before = {0};
        helper.startSequence()
            .thenExecuteAfter(150, () -> {
                before[0] = core.flux();
                helper.assertTrue(before[0] > 0.2f, "The core did not start, " + before[0]);
                button.press(player);
                helper.assertTrue(helper.getLevel().hasNeighborSignal(helper.absolutePos(CONTROL.east())), "No redstone signal");
            })
            .thenExecuteAfter(160, () -> {
                helper.assertTrue(core.flux() < 0.01f && other.flux() < 0.01f, "Still running, " + core.flux() + " and " + other.flux());
                button.press(player);
            })
            .thenExecuteAfter(75, () -> helper.assertTrue(core.flux() > 0.05f, "Does not start again, " + core.flux()))
            .thenSucceed();
    }
}
