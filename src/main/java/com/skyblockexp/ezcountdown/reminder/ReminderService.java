package com.skyblockexp.ezcountdown.reminder;

import com.skyblockexp.ezcountdown.api.event.CountdownEndEvent;
import com.skyblockexp.ezcountdown.api.event.CountdownTickEvent;
import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.manager.MessageManager;
import com.skyblockexp.ezcountdown.util.DurationParser;
import com.skyblockexp.ezcountdown.util.TimeFormat;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * "Remind me" opt-ins for shared countdowns. Opted-in players are told when the countdown passes
 * each configured time and when it ends; the opt-in then expires with that run.
 */
public final class ReminderService implements Listener {

    private final File file;
    private final MessageManager messages;
    private final Supplier<TimeFormat.FormatConfig> timeFormat;
    private final Logger logger;

    private final Map<String, Set<UUID>> optedIn = new HashMap<>();
    /** Opt-ins that cover every run of a countdown. */
    private final Map<String, Set<UUID>> always = new HashMap<>();
    private final Map<String, Long> lastRemaining = new HashMap<>();
    private final TreeSet<Long> thresholds = new TreeSet<>();
    private boolean enabled = true;
    private boolean alwaysAllowed = true;
    private String sound = "";
    private boolean title;

    public ReminderService(File file, MessageManager messages, Supplier<TimeFormat.FormatConfig> timeFormat,
                           Logger logger) {
        this.file = file;
        this.messages = messages;
        this.timeFormat = timeFormat;
        this.logger = logger;
        load();
    }

    /** Apply the {@code reminders} section of config.yml. */
    public synchronized void configure(ConfigurationSection config) {
        enabled = config == null || config.getBoolean("enabled", true);
        alwaysAllowed = config == null || config.getBoolean("allow-always", true);
        sound = config == null ? "" : config.getString("sound", "");
        title = config != null && config.getBoolean("title", false);
        List<String> entries = config != null && config.isList("at") ? config.getStringList("at") : List.of("10m", "1m");
        thresholds.clear();
        for (String entry : entries) {
            try {
                long seconds = DurationParser.parseToSeconds(entry);
                if (seconds > 0) thresholds.add(seconds);
            } catch (IllegalArgumentException ex) {
                logger.warning("Ignoring invalid reminder time '" + entry + "' in reminders.at");
            }
        }
    }

    public synchronized boolean isEnabled() {
        return enabled;
    }

    public synchronized boolean isOptedIn(String countdown, UUID player) {
        return optedIn.getOrDefault(key(countdown), Set.of()).contains(player);
    }

    public synchronized boolean isAlwaysAllowed() {
        return alwaysAllowed;
    }

    public synchronized boolean isAlways(String countdown, UUID player) {
        return alwaysAllowed && always.getOrDefault(key(countdown), Set.of()).contains(player);
    }

    public synchronized int waiting(String countdown) {
        return recipients(countdown).size();
    }

    /** @return whether the player is opted in after the call */
    public synchronized boolean toggle(String countdown, UUID player) {
        return flip(optedIn, countdown, player);
    }

    /** @return whether the player is opted in for every run after the call */
    public synchronized boolean toggleAlways(String countdown, UUID player) {
        return flip(always, countdown, player);
    }

    private boolean flip(Map<String, Set<UUID>> map, String countdown, UUID player) {
        Set<UUID> players = map.computeIfAbsent(key(countdown), k -> new HashSet<>());
        boolean added = players.add(player);
        if (!added) players.remove(player);
        if (players.isEmpty()) map.remove(key(countdown));
        save();
        return added;
    }

    private Set<UUID> recipients(String countdown) {
        Set<UUID> players = new HashSet<>(optedIn.getOrDefault(key(countdown), Set.of()));
        if (alwaysAllowed) players.addAll(always.getOrDefault(key(countdown), Set.of()));
        return players;
    }

    /** The countdown was deleted: drop every opt-in. */
    public synchronized void forget(String countdown) {
        lastRemaining.remove(key(countdown));
        boolean changed = optedIn.remove(key(countdown)) != null;
        changed |= always.remove(key(countdown)) != null;
        if (changed) save();
    }

    @EventHandler
    public synchronized void onTick(CountdownTickEvent event) {
        Countdown countdown = event.getCountdown();
        if (countdown.getSessionPlayer() != null) return;
        long remaining = event.getRemainingSeconds();
        Long previous = lastRemaining.put(key(countdown.getName()), remaining);
        if (!enabled || previous == null || remaining <= 0) return;
        // The smallest threshold crossed since the previous tick, so a lag spike sends one message.
        Long crossed = thresholds.ceiling(remaining);
        if (crossed != null && previous > crossed) {
            notifyPlayers(countdown, "reminders.soon", remaining);
        }
    }

    @EventHandler
    public synchronized void onEnd(CountdownEndEvent event) {
        Countdown countdown = event.getCountdown();
        if (countdown.getSessionPlayer() != null) return;
        if (enabled) notifyPlayers(countdown, "reminders.now", 0L);
        // The one-run opt-in ends with the run; "always" stays.
        lastRemaining.remove(key(countdown.getName()));
        if (optedIn.remove(key(countdown.getName())) != null) save();
    }

    private void notifyPlayers(Countdown countdown, String messageKey, long remaining) {
        Set<UUID> players = recipients(countdown.getName());
        if (players.isEmpty()) return;
        String time = TimeFormat.format(TimeFormat.toParts(remaining), timeFormat.get());
        String message = messages.message(messageKey, Map.of("name", countdown.getDisplayName(), "time", time));
        for (UUID uid : players) {
            Player player = Bukkit.getPlayer(uid);
            if (player == null || !countdown.isVisibleTo(player)) continue;
            player.sendMessage(message);
            alert(player, countdown, messageKey, time);
        }
    }

    private void alert(Player player, Countdown countdown, String messageKey, String time) {
        String played = countdown.getEventSettings().reminderSound() != null
                ? countdown.getEventSettings().reminderSound() : sound;
        if (played != null && !played.isBlank()) player.playSound(player.getLocation(), played, 1f, 1f);
        if (!title) return;
        Map<String, String> ph = Map.of("name", countdown.getDisplayName(), "time", time);
        player.sendTitle(messages.message(messageKey + "-title", ph), messages.message(messageKey + "-subtitle", ph),
                10, 60, 10);
    }

    private static String key(String countdown) {
        return countdown.toLowerCase(Locale.ROOT);
    }

    private void load() {
        if (!file.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        read(yaml.getConfigurationSection("reminders"), optedIn);
        read(yaml.getConfigurationSection("always"), always);
    }

    private void read(ConfigurationSection root, Map<String, Set<UUID>> into) {
        if (root == null) return;
        for (String name : root.getKeys(false)) {
            Set<UUID> players = new HashSet<>();
            for (String id : root.getStringList(name)) {
                try {
                    players.add(UUID.fromString(id));
                } catch (IllegalArgumentException ignored) {
                    // hand-edited file; skip the bad entry
                }
            }
            if (!players.isEmpty()) into.put(key(name), players);
        }
    }

    private static void write(ConfigurationSection root, Map<String, Set<UUID>> from) {
        from.forEach((name, players) ->
                root.set(name, new ArrayList<>(players.stream().map(UUID::toString).sorted().toList())));
    }

    private void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        write(yaml.createSection("reminders"), optedIn);
        write(yaml.createSection("always"), always);
        try {
            yaml.save(file);
        } catch (IOException ex) {
            logger.log(Level.WARNING, "Could not save " + file.getName(), ex);
        }
    }
}
