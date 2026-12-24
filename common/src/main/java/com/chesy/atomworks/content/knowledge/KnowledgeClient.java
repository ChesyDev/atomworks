package com.chesy.atomworks.content.knowledge;

import com.chesy.atomworks.element.Element;
import org.jetbrains.annotations.Nullable;

public final class KnowledgeClient {
    private KnowledgeClient() {
    }

    public static void init() {
    }

    /** Opens the periodic table. */
    public static void openHandbook() {
        openHandbook(null);
    }

    /** Opens the page of one element, or the table without one. */
    public static void openHandbook(@Nullable Element element) {
    }
}
