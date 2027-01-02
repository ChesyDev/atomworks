package com.chesy.atomworks.content.bomb;

import com.chesy.atomworks.config.ModConfig;
import com.chesy.atomworks.content.nuclear.Radiation;
import com.chesy.atomworks.gametest.ModGameTests;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

final class BombTests {
    private static final BlockPos BOMB = new BlockPos(4, 2, 4);
    private static final int SMALL = 3;

    private BombTests() {
    }

    static void init() {
        ModGameTests.add("bomb_countdown", 100, BombTests::countdown);
        ModGameTests.add("bomb_blast", 200, BombTests::blast);
    }

    private static NuclearBombBlockEntity bomb(GameTestHelper helper) {
        helper.setBlock(BOMB, BombContent.BOMB.get());
        return helper.getBlockEntity(BOMB);
    }

    private static void countdown(GameTestHelper helper) {
        NuclearBombBlockEntity bomb = bomb(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        bomb.use(player);
        helper.assertTrue(!bomb.isArmed(), "A normal click must not arm it");
        player.setShiftKeyDown(true);
        bomb.use(player);
        helper.assertTrue(bomb.isArmed() && bomb.clock().equals("1:00"), "Not armed");
        helper.startSequence()
            .thenExecuteAfter(25, () -> {
                helper.assertTrue(bomb.seconds() == 59, "Clock shows " + bomb.clock());
                bomb.use(player);
                helper.assertTrue(!bomb.isArmed(), "Not disarmed");
                helper.setBlock(BOMB.above(), Blocks.REDSTONE_BLOCK);
                helper.assertTrue(bomb.isArmed(), "Redstone does not arm it");
                ModConfig.nuclearBomb = false;
            })
            .thenExecuteAfter(2, () -> {
                boolean armed = bomb.isArmed();
                ModConfig.nuclearBomb = true;
                helper.assertTrue(!armed, "The config does not stop it");
            })
            .thenSucceed();
    }

    private static void blast(GameTestHelper helper) {
        helper.setBlock(BOMB.east(2), Blocks.STONE);
        helper.setBlock(BOMB.west(2), Blocks.OBSIDIAN);
        helper.setBlock(BOMB.north(2), Blocks.CHEST);
        helper.<ChestBlockEntity>getBlockEntity(BOMB.north(2)).setItem(0, new ItemStack(Items.DIAMOND, 64));
        Pig pig = helper.spawn(EntityType.PIG, BOMB.south(2));
        bomb(helper);
        Detonation.start(helper.getLevel(), helper.absolutePos(BOMB), SMALL);
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(!Detonation.isRunning(), "Still working"))
            .thenExecute(() -> {
                helper.assertBlockPresent(Blocks.AIR, BOMB);
                helper.assertBlockPresent(Blocks.AIR, BOMB.east(2));
                helper.assertBlockPresent(Blocks.OBSIDIAN, BOMB.west(2));
                helper.assertTrue(!pig.isAlive(), "The pig is still alive");
                helper.assertItemEntityNotPresent(Items.DIAMOND, BOMB, 6);
                helper.assertTrue(Radiation.contamination(helper.getLevel(), helper.absoluteVec(BOMB.getCenter())) > 2, "No fallout");
            })
            .thenSucceed();
    }
}
