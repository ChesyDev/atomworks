package com.chesy.atomworks.content.knowledge;

import com.chesy.atomworks.Constants;
import com.chesy.atomworks.element.Element;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.CriterionProgress;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Found elements are the criteria of one advancement without a display. A second advancement below it is done from the start,
 * that makes the server send the progress of the first one to the client.
 */
public final class Discoveries {
    public static final ResourceLocation TABLE = Constants.id("elements");
    public static final ResourceLocation MENDELEEV = Constants.id("mendeleev");
    private static final int INTERVAL = 40;

    private Discoveries() {
    }

    public static boolean has(AdvancementProgress progress, Element element) {
        CriterionProgress criterion = progress.getCriterion(element.id);
        return criterion != null && criterion.isDone();
    }

    /** Checks the milestones now and then, there is no event for a single criterion. */
    static void tick(ServerPlayer player) {
        if (player.tickCount % INTERVAL != 0) {
            return;
        }
        int count = count(player);
        if (count > 0) {
            KnowledgeContent.ELEMENTS_FOUND.get().trigger(player, count);
        }
    }

    public static int count(ServerPlayer player) {
        AdvancementHolder table = player.server.getAdvancements().get(TABLE);
        if (table == null) {
            return 0;
        }
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(table);
        int count = 0;
        for (Element element : Element.ALL) {
            if (has(progress, element)) {
                count++;
            }
        }
        return count;
    }

    /** Finishes an advancement that is only given by code. */
    static void award(ServerPlayer player, ResourceLocation id) {
        AdvancementHolder advancement = player.server.getAdvancements().get(id);
        if (advancement != null) {
            for (String criterion : advancement.value().criteria().keySet()) {
                player.getAdvancements().award(advancement, criterion);
            }
        }
    }
}
