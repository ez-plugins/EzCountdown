package com.skyblockexp.ezcountdown.hub;

import com.skyblockexp.ezcountdown.util.DurationParser;
import org.bukkit.configuration.ConfigurationSection;

import java.util.List;
import java.util.Locale;

/** The {@code hub} section of config.yml. Read on every use, so a reload applies at once. */
public record HubSettings(String style,
                          boolean live,
                          boolean groupByDay,
                          int soonDays,
                          boolean showScheduled,
                          boolean showStartTime,
                          String dateFormat,
                          boolean refreshButton,
                          boolean remindButton,
                          boolean alwaysButton,
                          boolean joinButton,
                          boolean setLocationButton,
                          boolean joinEnabled,
                          long joinWindowSeconds,
                          boolean rewardsEnabled,
                          boolean rewardOnJoin,
                          boolean rewardOnArrive,
                          double rewardRadius) {

    public static HubSettings from(ConfigurationSection c) {
        if (c == null) c = new org.bukkit.configuration.MemoryConfiguration();
        List<String> on = c.isList("rewards.on") ? c.getStringList("rewards.on") : List.of("JOIN", "ARRIVE");
        List<String> triggers = on.stream().map(s -> s.toUpperCase(Locale.ROOT)).toList();
        return new HubSettings(
                c.getString("style", "auto").toLowerCase(Locale.ROOT),
                c.getBoolean("live", false),
                c.getBoolean("group-by-day", true),
                c.getInt("soon-days", 7),
                c.getBoolean("show-scheduled", false),
                c.getBoolean("show-start-time", true),
                c.getString("date-format", "EEE d MMM HH:mm z"),
                c.getBoolean("buttons.refresh", true),
                c.getBoolean("buttons.remind", true),
                c.getBoolean("buttons.always-remind", true),
                c.getBoolean("buttons.join", true),
                c.getBoolean("buttons.set-location", true),
                c.getBoolean("join.enabled", true),
                seconds(c.getString("join.window", "5m")),
                c.getBoolean("rewards.enabled", true),
                triggers.contains("JOIN"),
                triggers.contains("ARRIVE"),
                c.getDouble("rewards.radius", 10));
    }

    private static long seconds(String value) {
        try {
            return Math.max(0L, DurationParser.parseToSeconds(value));
        } catch (IllegalArgumentException ex) {
            return 300L;
        }
    }
}
