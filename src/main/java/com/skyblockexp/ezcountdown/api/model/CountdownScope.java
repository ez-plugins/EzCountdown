package com.skyblockexp.ezcountdown.api.model;

/**
 * Describes whether a countdown is shared by everyone or tracked per player.
 */
public enum CountdownScope {
    /** One shared countdown for the whole server (the default). */
    GLOBAL,
    /**
     * A countdown template. Every player starts and finishes their own copy
     * independently. Only valid for {@link CountdownType#DURATION} and
     * {@link CountdownType#MANUAL}.
     */
    PLAYER;

    /** @return true when a countdown of {@code type} may use {@link #PLAYER} scope */
    public static boolean supportsPlayerScope(CountdownType type) {
        return type == CountdownType.DURATION || type == CountdownType.MANUAL;
    }
}
