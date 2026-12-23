package com.skyblockexp.ezcountdown.hub;

import org.bukkit.entity.Player;

import java.util.UUID;

/** Draws {@link HubScreen}s. */
interface HubView {

    void show(Player player, HubScreen screen);

    default void close(Player player) {}

    /** Something else took over the player's screen. */
    default void release(UUID player) {}
}
