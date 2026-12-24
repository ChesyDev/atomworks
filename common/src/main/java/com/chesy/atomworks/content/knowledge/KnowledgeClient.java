package com.chesy.atomworks.content.knowledge;

import com.chesy.atomworks.client.MachineTooltips;
import com.chesy.atomworks.content.knowledge.client.Discovery;
import com.chesy.atomworks.content.knowledge.client.ElementDisplayRenderer;
import com.chesy.atomworks.content.knowledge.client.HandbookScreen;
import com.chesy.atomworks.element.Element;
import com.chesy.atomworks.event.ClientEvents;
import com.chesy.atomworks.platform.ClientServices;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import org.jetbrains.annotations.Nullable;

public final class KnowledgeClient {
    private KnowledgeClient() {
    }

    public static void init() {
        ClientEvents.TICK.add(Discovery::tick);
        ClientServices.CLIENT.registerRenderer(KnowledgeContent.ELEMENT_DISPLAY_ENTITY, ElementDisplayRenderer::new);
        ClientServices.CLIENT.setRenderLayer(KnowledgeContent.ELEMENT_DISPLAY, RenderType::translucent);
        ClientEvents.SETUP.add(() -> MachineTooltips.register(KnowledgeContent.ELEMENT_DISPLAY.get()));
    }

    /** Opens the periodic table. */
    public static void openHandbook() {
        openHandbook(null);
    }

    /** Opens the page of one element, or the table without one. */
    public static void openHandbook(@Nullable Element element) {
        Minecraft.getInstance().setScreen(new HandbookScreen(element));
    }
}
