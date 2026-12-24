package com.chesy.atomworks.content.knowledge.client;

import com.chesy.atomworks.element.Element;

/** Positions on textures/gui/handbook.png, the same numbers as in tools/content/handbook.py. */
public final class HandbookSprites {
    public static final int SHEET = 512;

    public static final Sprite FRAME = new Sprite(0, 80, 64, 80, 12, 29, 11, 23);
    public static final Sprite CORNER = new Sprite(64, 80, 15, 15);
    public static final Sprite NAMEPLATE = new Sprite(80, 80, 32, 15, 4);
    public static final Sprite FIELD = new Sprite(112, 80, 32, 15, 4);
    public static final Sprite FIELD_FOCUS = new Sprite(144, 80, 32, 15, 4);
    public static final Sprite BUTTON = new Sprite(176, 80, 15, 15, 4);
    public static final Sprite BUTTON_HOVER = new Sprite(191, 80, 15, 15, 4);
    public static final Sprite BUTTON_OFF = new Sprite(206, 80, 15, 15, 4);
    public static final Sprite SLOT = new Sprite(221, 80, 18, 18, 2);
    public static final Sprite SLOT_BRASS = new Sprite(239, 80, 18, 18, 2);
    public static final Sprite SLOT_CHANCE = new Sprite(257, 80, 18, 18, 2);
    public static final Sprite INSET = new Sprite(64, 98, 24, 24, 3);
    public static final Sprite ROW = new Sprite(88, 98, 24, 20, 3);
    public static final Sprite ROW_HOVER = new Sprite(112, 98, 24, 20, 3);
    public static final Sprite RING_HOVER = new Sprite(136, 98, 28, 28, 6);
    public static final Sprite RING_SELECT = new Sprite(164, 98, 28, 28, 6);
    public static final Sprite TUBE_LEFT = new Sprite(192, 98, 7, 15);
    public static final Sprite TUBE_RIGHT = new Sprite(199, 98, 7, 15);
    public static final Sprite TUBE_GLASS = new Sprite(206, 98, 8, 15);
    public static final Sprite TUBE_FLUID = new Sprite(214, 98, 8, 9);
    public static final Sprite TUBE_SHINE = new Sprite(222, 98, 8, 9);
    public static final Sprite THUMB = new Sprite(230, 98, 5, 12, 2);
    public static final Sprite TRACK = new Sprite(235, 98, 5, 12, 2);
    public static final Sprite NUCLEUS = new Sprite(240, 98, 10, 10);
    public static final Sprite ELECTRON = new Sprite(250, 98, 7, 7);
    public static final Sprite VALENCE = new Sprite(257, 98, 7, 7);
    public static final Sprite WHITE = new Sprite(265, 99, 2, 2);
    public static final Sprite SHINE = new Sprite(64, 128, 64, 64);
    public static final Sprite DISC_GLOW = new Sprite(128, 128, 48, 48);
    public static final Sprite MACHINE_SHADOW = new Sprite(176, 128, 56, 14);
    public static final Sprite PROGRESS = new Sprite(176, 144, 24, 13);
    public static final Sprite PROGRESS_FULL = new Sprite(200, 144, 24, 13);
    public static final Sprite TOAST = new Sprite(0, 192, 160, 32);

    public static final Sprite ICON_PREV = new Sprite(0, 226, 6, 8);
    public static final Sprite ICON_NEXT = new Sprite(6, 226, 6, 8);
    public static final Sprite ICON_CLOSE = new Sprite(12, 226, 8, 8);
    public static final Sprite ICON_TABLE = new Sprite(20, 226, 10, 8);
    public static final Sprite ICON_SEARCH = new Sprite(30, 226, 10, 10);
    public static final Sprite ICON_MASS = new Sprite(40, 226, 10, 10);
    public static final Sprite ICON_SOLID = new Sprite(50, 226, 10, 10);
    public static final Sprite ICON_LIQUID = new Sprite(60, 226, 10, 10);
    public static final Sprite ICON_GAS = new Sprite(70, 226, 10, 10);
    public static final Sprite ICON_UNKNOWN = new Sprite(80, 226, 10, 10);
    public static final Sprite ICON_MELTING = new Sprite(90, 226, 10, 10);
    public static final Sprite ICON_BOILING = new Sprite(100, 226, 10, 10);
    public static final Sprite ICON_HALF_LIFE = new Sprite(110, 226, 10, 10);
    public static final Sprite ICON_RADIATION = new Sprite(120, 226, 10, 10);
    public static final Sprite ICON_FOUND = new Sprite(130, 226, 9, 8);
    public static final Sprite ICON_MISSING = new Sprite(139, 226, 8, 8);
    public static final Sprite ICON_ARROW = new Sprite(147, 226, 12, 9);
    public static final Sprite ICON_ENERGY = new Sprite(159, 226, 8, 9);
    public static final Sprite ICON_SPEED = new Sprite(167, 226, 10, 11);
    public static final Sprite ICON_TIME = new Sprite(177, 226, 8, 8);
    public static final Sprite ICON_FLAME = new Sprite(185, 226, 8, 9);
    public static final Sprite ICON_BEAM = new Sprite(193, 226, 10, 10);
    public static final Sprite ICON_FLUX = new Sprite(203, 226, 10, 8);
    public static final Sprite ICON_RADIATION_OFF = new Sprite(213, 226, 9, 9);

    private static final int TILE = 24;
    private static final int GEM = 13;

    private HandbookSprites() {
    }

    public static Sprite tile(Element.Category category, boolean lit) {
        return new Sprite(category.ordinal() * TILE, lit ? 0 : TILE, TILE, TILE, 6);
    }

    public static Sprite gem(Element.Category category, boolean active) {
        return new Sprite(category.ordinal() * GEM, active ? 61 : 48, GEM, GEM);
    }
}
