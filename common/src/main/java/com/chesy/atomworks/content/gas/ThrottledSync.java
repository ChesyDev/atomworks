package com.chesy.atomworks.content.gas;

/** Collects changes of a block entity, so it sends its data only once per interval. */
final class ThrottledSync {
    private static final int INTERVAL = 8;

    private boolean queued;
    private int cooldown;

    void queue() {
        queued = true;
    }

    /** Call it every server tick, it returns true when it is time to send. */
    boolean tick() {
        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        if (!queued) {
            return false;
        }
        queued = false;
        cooldown = INTERVAL;
        return true;
    }
}
