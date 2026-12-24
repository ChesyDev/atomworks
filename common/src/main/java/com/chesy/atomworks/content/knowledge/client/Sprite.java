package com.chesy.atomworks.content.knowledge.client;

/** Part of the handbook sheet. The borders keep their size when a plate is stretched. */
public record Sprite(int u, int v, int width, int height, int left, int top, int right, int bottom) {
    Sprite(int u, int v, int width, int height) {
        this(u, v, width, height, 0, 0, 0, 0);
    }

    Sprite(int u, int v, int width, int height, int border) {
        this(u, v, width, height, border, border, border, border);
    }
}
