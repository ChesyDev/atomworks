package com.chesy.atomworks.content.reaction;

import net.createmod.catnip.outliner.Outliner;
import net.minecraft.world.phys.AABB;

/** Client side of /atomworks gas show. */
final class GasOutlines {
    private static final int EXPLOSIVE = 0xFF5040;
    private static final int WEAK = 0xFFC040;
    private static final int TICKS = GasCommand.INTERVAL + 5;

    private record Slot(int index) {
    }

    private GasOutlines() {
    }

    static void show(GasOutlinePayload payload) {
        for (int i = 0; i < payload.clouds().size(); i++) {
            GasOutlinePayload.Outline cloud = payload.clouds().get(i);
            AABB area = new AABB(cloud.pos(), cloud.pos()).inflate(cloud.size());
            Outliner.getInstance().showAABB(new Slot(i), area, TICKS).colored(cloud.explosive() ? EXPLOSIVE : WEAK).lineWidth(1 / 16f);
        }
    }
}
