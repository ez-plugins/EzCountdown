package com.skyblockexp.ezcountdown.hub;

import com.skyblockexp.ezcountdown.api.event.CountdownEndEvent;
import com.skyblockexp.ezcountdown.api.event.CountdownStartEvent;
import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.api.model.EventSettings;
import com.skyblockexp.ezcountdown.bootstrap.Registry;
import com.skyblockexp.ezcountdown.compat.platform.PlatformDetector;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Events that have just started: the join window after a countdown ends, and who has already been
 * rewarded for showing up in it. Saved to {@code events.yml} so a restart does not reward twice.
 */
public final class LiveEvents implements Listener {

    private final Registry registry;
    private final File file;
    private final Map<String, Instant> until = new HashMap<>();
    private final Map<String, Set<UUID>> rewarded = new HashMap<>();

    public LiveEvents(Registry registry, File file) {
        this.registry = registry;
        this.file = file;
        load();
    }

    private HubSettings settings() {
        return HubSettings.from(registry.plugin().getConfig().getConfigurationSection("hub"));
    }

    @EventHandler
    public void onEnd(CountdownEndEvent event) {
        Countdown countdown = event.getCountdown();
        if (countdown.getSessionPlayer() != null || countdown.isEphemeral()) return;
        EventSettings info = countdown.getEventSettings();
        // Without a location there is nothing to join or arrive at.
        if (info.location() == null) return;
        long window = info.joinWindowSeconds() != null ? info.joinWindowSeconds() : settings().joinWindowSeconds();
        if (window <= 0) return;
        until.put(countdown.getName(), Instant.now().plusSeconds(window));
        rewarded.remove(countdown.getName());
        save();
    }

    /** A new run replaces the previous one's join window. */
    @EventHandler
    public void onStart(CountdownStartEvent event) {
        if (event.getCountdown().getSessionPlayer() == null) forget(event.getCountdown().getName());
    }

    /** Seconds left to join, or 0 when the event is not live. */
    public long secondsLeft(String countdown, Instant now) {
        Instant end = until.get(countdown);
        if (end == null) return 0L;
        return Math.max(0L, end.getEpochSecond() - now.getEpochSecond());
    }

    public void forget(String countdown) {
        boolean changed = until.remove(countdown) != null;
        changed |= rewarded.remove(countdown) != null;
        if (changed) save();
    }

    /** Teleports the player to a live event. Returns false when there is nowhere to go. */
    public boolean join(Player player, Countdown countdown) {
        HubSettings settings = settings();
        if (!settings.joinEnabled() || secondsLeft(countdown.getName(), Instant.now()) <= 0) return false;
        Location location = location(countdown);
        if (location == null) return false;
        if (PlatformDetector.isFolia()) player.teleportAsync(location); // the only teleport Folia allows
        else player.teleport(location);
        if (settings.rewardOnJoin()) reward(player, countdown);
        return true;
    }

    /** Rewards players standing at a live event. Called once a second. */
    public void checkArrivals() {
        if (until.isEmpty()) return;
        Instant now = Instant.now();
        if (until.entrySet().removeIf(e -> !e.getValue().isAfter(now))) {
            rewarded.keySet().retainAll(until.keySet());
            save();
        }
        HubSettings settings = settings();
        if (!settings.rewardsEnabled() || !settings.rewardOnArrive()) return;
        double range = settings.rewardRadius() * settings.rewardRadius();
        for (String name : until.keySet()) {
            Countdown countdown = registry.countdowns().getCountdown(name).orElse(null);
            if (countdown == null || countdown.getEventSettings().rewards().isEmpty()) continue;
            Location location = location(countdown);
            if (location == null) continue;
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (countdown.isVisibleTo(player) && player.getWorld().equals(location.getWorld())
                        && player.getLocation().distanceSquared(location) <= range) {
                    reward(player, countdown);
                }
            }
        }
    }

    public Location location(Countdown countdown) {
        String name = countdown.getEventSettings().location();
        return name == null ? null : registry.locations().getLocation(name);
    }

    private void reward(Player player, Countdown countdown) {
        if (!settings().rewardsEnabled() || countdown.getEventSettings().rewards().isEmpty()) return;
        if (!rewarded.computeIfAbsent(countdown.getName(), k -> new HashSet<>()).add(player.getUniqueId())) return;
        save();
        for (String command : countdown.getEventSettings().rewards()) {
            String resolved = command.replace("{player}", player.getName()).replace("{name}", countdown.getName());
            registry.scheduler().runTask(() -> {
                try {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), resolved);
                } catch (Exception ex) {
                    registry.plugin().getLogger().log(Level.WARNING, "Error running event reward: " + resolved, ex);
                }
            });
        }
    }

    private void load() {
        if (!file.exists()) return;
        ConfigurationSection root = YamlConfiguration.loadConfiguration(file).getConfigurationSection("live");
        if (root == null) return;
        for (String name : root.getKeys(false)) {
            until.put(name, Instant.ofEpochSecond(root.getLong(name + ".until")));
            Set<UUID> players = new HashSet<>();
            for (String id : root.getStringList(name + ".rewarded")) {
                try {
                    players.add(UUID.fromString(id));
                } catch (IllegalArgumentException ignored) {
                    // hand-edited file; skip the bad entry
                }
            }
            if (!players.isEmpty()) rewarded.put(name, players);
        }
    }

    private void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        until.forEach((name, end) -> {
            yaml.set("live." + name + ".until", end.getEpochSecond());
            yaml.set("live." + name + ".rewarded",
                    rewarded.getOrDefault(name, Set.of()).stream().map(UUID::toString).sorted().toList());
        });
        try {
            yaml.save(file);
        } catch (IOException ex) {
            registry.plugin().getLogger().log(Level.WARNING, "Could not save " + file.getName(), ex);
        }
    }
}
