package com.chesy.atomworks.ponder;

import com.chesy.atomworks.Constants;
import net.createmod.ponder.api.registration.StoryBoardEntry;
import net.createmod.ponder.foundation.PonderIndex;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.ui.PonderUI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;

import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * Development helper that runs once after joining a world.
 * -Datomworks.ponder=check plays every scene without drawing it and writes all problems to the log.
 * -Datomworks.ponder=shots also opens the scenes and saves pictures of every key frame in screenshots/ponder.
 * Scene names after a colon limit both, for example shots:centrifuge,electrolyzer
 */
class PonderCheck implements Consumer<Minecraft> {
    private static final String[] MODE = System.getProperty("atomworks.ponder", "").split(":");
    private static final int LONGEST_SCENE = 20 * 60 * 4;
    private static final int START_DELAY = 60;
    private static final int SETTLE = 6;

    private record Shot(StoryBoardEntry board, String name, int time) {
    }

    private final Deque<Shot> shots = new ArrayDeque<>();
    private int age;
    private int settle;
    private StoryBoardEntry openBoard;
    private Player player;

    static boolean isWanted() {
        return !MODE[0].isEmpty();
    }

    @Override
    public void accept(Minecraft minecraft) {
        if (minecraft.level == null || minecraft.player == null || ++age < START_DELAY) {
            return;
        }
        if (age == START_DELAY) {
            check();
        } else if (!shots.isEmpty()) {
            photograph(minecraft);
        }
    }

    private void check() {
        int problems = 0;
        int scenes = 0;
        Set<ResourceLocation> seen = new HashSet<>();
        List<StoryBoardEntry> boards = new ArrayList<>();
        PonderIndex.getSceneAccess().getRegisteredEntries().forEach(entry -> boards.add(entry.getValue()));
        for (StoryBoardEntry board : boards) {
            if (!board.getNamespace().equals(Constants.MOD_ID)) {
                continue;
            }
            String place = board.getComponent().getPath() + " with " + board.getSchematicLocation().getPath();
            try {
                PonderScene scene = PonderIndex.getSceneAccess().compile(List.of(board)).get(0);
                if (MODE.length > 1 && Arrays.stream(MODE[1].split(",")).noneMatch(scene.getId().getPath()::startsWith) || !seen.add(scene.getId())) {
                    continue;
                }
                scenes++;
                if (scene.getBounds().getXSpan() < 3) {
                    throw new IllegalStateException("structure is missing");
                }
                int total = scene.getTotalTime();
                while (!scene.isFinished() && scene.getCurrentTime() < LONGEST_SCENE) {
                    place = scene.getId().getPath() + " at tick " + scene.getCurrentTime();
                    int before = scene.getCurrentTime();
                    scene.tick();
                    if (scene.getCurrentTime() == before && before >= total) {
                        break;
                    }
                }
                Constants.LOG.info("Ponder scene {} is fine, {} ticks, {} key frames", scene.getId().getPath(), total, scene.getKeyframeCount());
                plan(board, scene, total);
            } catch (RuntimeException e) {
                problems++;
                Constants.LOG.error("Ponder scene {} failed", place, e);
            }
        }
        problems += checkTexts();
        Constants.LOG.info("Ponder check finished, {} scenes, {} problems, {} pictures planned", scenes, problems, shots.size());
    }

    private static int checkTexts() {
        Map<String, String> texts = new TreeMap<>();
        PonderIndex.getLangAccess().provideLang(Constants.MOD_ID, texts::put);
        PonderIndex.reload();
        int problems = 0;
        for (Map.Entry<String, String> text : texts.entrySet()) {
            if (!I18n.exists(text.getKey()) || !I18n.get(text.getKey()).equals(text.getValue())) {
                Constants.LOG.error("Ponder text {} is not up to date, run tools/build_assets.py ponder_structures", text.getKey());
                problems++;
            }
        }
        return problems;
    }

    private void plan(StoryBoardEntry board, PonderScene scene, int total) {
        if (!MODE[0].equals("shots")) {
            return;
        }
        List<Integer> times = new ArrayList<>();
        for (int i = 0; i < scene.getKeyframeCount(); i++) {
            int start = scene.getKeyframeTime(i);
            int end = i + 1 < scene.getKeyframeCount() ? scene.getKeyframeTime(i + 1) : total;
            for (int time = Math.min(start + 25, end); time < end; time += 60) {
                times.add(time);
            }
        }
        times.add(Math.max(0, total - 2));
        for (int time : times) {
            shots.add(new Shot(board, "%s_%04d.png".formatted(scene.getId().getPath(), time), time));
        }
    }

    private void photograph(Minecraft minecraft) {
        Shot shot = shots.peek();
        if (shot.board != openBoard) {
            openBoard = shot.board;
            player = new Player(PonderIndex.getSceneAccess().compile(List.of(shot.board)));
            minecraft.setScreen(player);
            settle = -2 * SETTLE;
        }
        if (settle == 0) {
            player.seekToTime(shot.time);
        }
        if (++settle <= SETTLE) {
            return;
        }
        settle = 0;
        shots.poll();
        File folder = new File(minecraft.gameDirectory, Screenshot.SCREENSHOT_DIR + "/ponder");
        folder.mkdirs();
        Screenshot.grab(minecraft.gameDirectory, "ponder/" + shot.name, minecraft.getMainRenderTarget(), message -> {
        });
        if (shots.isEmpty()) {
            minecraft.setScreen(null);
            Constants.LOG.info("Ponder pictures are in {}", folder);
        }
    }

    /** The constructor for a list of scenes is not public. */
    private static class Player extends PonderUI {
        Player(List<PonderScene> scenes) {
            super(scenes);
        }
    }
}
