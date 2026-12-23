package com.skyblockexp.ezcountdown.hub;

import java.time.Instant;

/** One row of the event hub, as seen by one player at one moment. */
public record HubEntry(String name,
                       String displayName,
                       Kind kind,
                       long remainingSeconds,
                       Instant startsAt,
                       boolean canStart,
                       boolean canStop,
                       boolean canRemind,
                       boolean reminded,
                       boolean always,
                       int waiting) {

    public enum Kind {
        /** An event that has started and can still be joined; {@code remainingSeconds} is the time left to do so. */
        LIVE,
        /** A shared countdown that is running. */
        RUNNING,
        /** A dated countdown that is not running, listed when {@code hub.show-scheduled} is on. */
        SCHEDULED,
        /** A per-player timer this player has running. */
        PERSONAL_RUNNING,
        /** A per-player timer this player may start; {@code remainingSeconds} is its full length. */
        PERSONAL_IDLE
    }
}
