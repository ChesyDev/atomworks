package com.chesy.atomworks.content.control;

import java.util.List;

/** Machine that the blocks of a control room can watch. Everything here is only asked on the server. */
public interface Monitored {
    /** How long a stop lasts when nobody repeats it. */
    int STOP_TICKS = 45;

    /**
     * One value for a gauge.
     *
     * @param key   lang key under control.atomworks.reading
     * @param fill  place of the needle from 0 to 1
     * @param value text with its unit
     * @param bad   shown in red
     */
    record Reading(String key, float fill, String value, boolean bad) {
        public Reading(String key, float fill, String value) {
            this(key, fill, value, false);
        }
    }

    List<Reading> readings();

    /** Switches on the lights and sirens. */
    default boolean isAlarm() {
        return false;
    }

    default boolean canStop() {
        return false;
    }

    /** Keeps the machine off for {@link #STOP_TICKS}, an emergency button repeats it. */
    default void holdStop() {
    }

    /** The part that knows the values when a machine has several blocks. */
    default Monitored source() {
        return this;
    }
}
