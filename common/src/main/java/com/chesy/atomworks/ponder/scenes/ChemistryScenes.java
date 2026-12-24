package com.chesy.atomworks.ponder.scenes;

import com.chesy.atomworks.ponder.MachineSceneBuilder;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public final class ChemistryScenes {
    private ChemistryScenes() {
    }

    public static void centrifuge(SceneBuilder builder, SceneBuildingUtil util) {
        MachineSceneBuilder scene = new MachineSceneBuilder(builder, util);
        scene.title("centrifuge", "Splitting Materials in the Centrifuge");
        scene.plate(5);
        BlockPos centrifuge = util.grid().at(2, 2, 2);
        scene.world().showSection(util.select().layersFrom(1), Direction.DOWN);
        scene.idle(20);
        scene.step(60, util.vector().topOf(centrifuge))
            .text("Centrifuges split items and slurries by weight");
        scene.idle(70);
    }
}
