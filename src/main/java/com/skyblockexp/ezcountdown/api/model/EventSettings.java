package com.skyblockexp.ezcountdown.api.model;

import java.util.List;

/**
 * The optional {@code event} section of a countdown: how it appears in the event hub.
 *
 * @param description       lines shown on the detail screen
 * @param location          name of a saved location players can join at, or null
 * @param joinWindowSeconds how long after the end players can join; null uses {@code hub.join.window}
 * @param rewards           console commands run once per player who shows up
 * @param hidden            leave the countdown out of the hub
 * @param reminderSound     sound played with reminders; null uses {@code reminders.sound}
 */
public record EventSettings(List<String> description,
                            String location,
                            Long joinWindowSeconds,
                            List<String> rewards,
                            boolean hidden,
                            String reminderSound) {

    public static final EventSettings NONE = new EventSettings(List.of(), null, null, List.of(), false, null);

    public EventSettings {
        description = description == null ? List.of() : List.copyOf(description);
        rewards = rewards == null ? List.of() : List.copyOf(rewards);
        location = location == null || location.isBlank() ? null : location;
        reminderSound = reminderSound == null || reminderSound.isBlank() ? null : reminderSound;
    }

    public EventSettings withLocation(String name) {
        return new EventSettings(description, name, joinWindowSeconds, rewards, hidden, reminderSound);
    }
}
