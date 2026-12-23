package com.skyblockexp.ezcountdown.manager;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.api.model.CountdownScope;
import com.skyblockexp.ezcountdown.api.model.CountdownType;
import com.skyblockexp.ezcountdown.manager.DisplayManager;
import com.skyblockexp.ezcountdown.api.event.CountdownEndEvent;
import com.skyblockexp.ezcountdown.api.event.CountdownStartEvent;
import com.skyblockexp.ezcountdown.api.event.CountdownTickEvent;
import com.skyblockexp.ezcountdown.storage.CountdownStorage;
import com.skyblockexp.ezcountdown.util.TimeFormat;
import com.skyblockexp.ezcountdown.util.TimeFormat.TimeParts;
import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;
import java.util.logging.Level;
import com.skyblockexp.ezcountdown.config.DiscordWebhookConfig;
import com.skyblockexp.ezcountdown.integration.discord.DiscordWebhookSender;
import com.skyblockexp.ezcountdown.compat.scheduler.TaskHandle;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import com.skyblockexp.ezcountdown.bootstrap.Registry;
import com.skyblockexp.ezcountdown.manager.LocationManager;
import com.skyblockexp.ezcountdown.type.CountdownTypeHandler;
import org.bukkit.entity.Player;
import com.skyblockexp.ezcountdown.firework.FireworkShowManager;
import java.io.File;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public final class CountdownManager {

    private final Registry registry;
    private final DiscordWebhookConfig discordWebhookConfig;
    private final CountdownStorage storage;
    private final DisplayManager displayManager;
    private final MessageManager messageManager;
    private final Map<String, Countdown> countdowns = new ConcurrentHashMap<>();
    /**
     * Live per-player copies of PLAYER-scope templates, keyed by normalized session name.
     * Kept apart from {@link #countdowns} so they never show up in listings, are never saved
     * and are not touched by {@link #load()} bookkeeping of configured countdowns.
     */
    private final Map<String, Countdown> playerSessions = new ConcurrentHashMap<>();
    private final Map<String, Instant> lastUpdate = new HashMap<>();
    private final LongAdder executedCount = new LongAdder();
    private final LocationManager locationManager;
    private final FireworkShowManager fireworkShowManager = new FireworkShowManager();

    // Per-countdown guard to prevent duplicate end execution when ticks race
    private final java.util.concurrent.ConcurrentHashMap<String, java.util.concurrent.atomic.AtomicBoolean> endingFlags = new java.util.concurrent.ConcurrentHashMap<>();
    // Last time an end was executed for a countdown (debounce window)
    private final java.util.concurrent.ConcurrentHashMap<String, Instant> lastEndAt = new java.util.concurrent.ConcurrentHashMap<>();

    private TaskHandle task;
    private volatile TimeFormat.FormatConfig timeFormatConfig = TimeFormat.FormatConfig.DEFAULT;

    public CountdownManager(Registry registry,
                            DiscordWebhookConfig discordWebhookConfig,
                            CountdownStorage storage,
                            DisplayManager displayManager,
                            MessageManager messageManager,
                            LocationManager locationManager) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.discordWebhookConfig = discordWebhookConfig;
        this.storage = Objects.requireNonNull(storage, "storage");
        this.displayManager = Objects.requireNonNull(displayManager, "displayManager");
        this.messageManager = Objects.requireNonNull(messageManager, "messageManager");
        this.locationManager = Objects.requireNonNull(locationManager, "locationManager");
        // discordWebhookConfig provided by bootstrap
    }

    public void setTimeFormatConfig(TimeFormat.FormatConfig config) {
        this.timeFormatConfig = Objects.requireNonNull(config, "config");
    }

    public TimeFormat.FormatConfig getTimeFormatConfig() {
        return timeFormatConfig;
    }

    public void load() {
        countdowns.clear();
        playerSessions.clear();
        lastUpdate.clear();
        for (Countdown countdown : storage.loadCountdowns()) {
            countdowns.put(normalizeName(countdown.getName()), countdown);
        }
        // Handle missed-run policies for aligned recurring countdowns.
        Instant now = Instant.now();
        for (Countdown countdown : countdowns.values()) {
            if (countdown.getType() != CountdownType.RECURRING) continue;
            if (!countdown.isAlignToClock()) continue;
            if (countdown.getAlignInterval() == null) continue;
            com.skyblockexp.ezcountdown.api.model.MissedRunPolicy policy = countdown.getMissedRunPolicy();
            if (policy == com.skyblockexp.ezcountdown.api.model.MissedRunPolicy.SKIP) continue;
            long intervalSeconds;
            try {
                intervalSeconds = com.skyblockexp.ezcountdown.util.DurationParser.parseToSeconds(countdown.getAlignInterval());
                if (intervalSeconds <= 0) continue;
            } catch (IllegalArgumentException ex) {
                continue;
            }
            Instant next = countdown.resolveNextRecurringTarget(now);
            Instant previous = next.minusSeconds(intervalSeconds);
            // Only consider a missed run if it occurred within the past week to avoid firing very old occurrences.
            Instant weekAgo = now.minusSeconds(7 * 24 * 3600);
            if (previous.isBefore(now) && previous.isAfter(weekAgo)) {
                if (policy == com.skyblockexp.ezcountdown.api.model.MissedRunPolicy.RUN_SINGLE) {
                    // Execute a single missed occurrence immediately: run end actions and then schedule next occurrence.
                    try {
                        fireEnd(countdown);
                    } catch (Exception ex) {
                        registry.plugin().getLogger().log(java.util.logging.Level.WARNING, "Error while executing missed-run end action", ex);
                    }
                    // Recompute next target after firing
                    countdown.setTargetInstant(countdown.resolveNextRecurringTarget(Instant.now().plusSeconds(1)));
                    countdown.setRunning(true);
                } else if (policy == com.skyblockexp.ezcountdown.api.model.MissedRunPolicy.RUN_ALL) {
                    // Run all missed occurrences in the window (cautious approach): iterate and fire until catch up to now
                    Instant iter = previous;
                    while (iter.isBefore(now) && iter.isAfter(weekAgo)) {
                        try {
                            fireEnd(countdown);
                        } catch (Exception ex) {
                            registry.plugin().getLogger().log(java.util.logging.Level.WARNING, "Error while executing missed-run end action", ex);
                        }
                        iter = iter.plusSeconds(intervalSeconds);
                    }
                    countdown.setTargetInstant(countdown.resolveNextRecurringTarget(Instant.now().plusSeconds(1)));
                    countdown.setRunning(true);
                }
            }
        }
        startTask();
    }

    public void shutdown() {
        stopTask();
        displayManager.clearAll();
    }

    public Collection<Countdown> getCountdowns() {
        return Collections.unmodifiableCollection(countdowns.values());
    }

    public int getCountdownCount() {
        return countdowns.size();
    }

    public int getExecutedCount() {
        long value = executedCount.sum();
        return value > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) value;
    }

    /**
     * Returns the number of countdowns executed since the last call to this method, then resets
     * the counter to zero. Intended for bStats reporting so each polling period reports only new
     * executions rather than a cumulative total that grows until server restart.
     */
    public int drainExecutedCount() {
        long value = executedCount.sumThenReset();
        return value > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) value;
    }

    public Optional<Countdown> getCountdown(String name) {
        return Optional.ofNullable(countdowns.get(normalizeName(name)));
    }

    public CountdownTypeHandler getHandler(CountdownType type) {
        return registry.getHandler(type);
    }

    public boolean createCountdown(Countdown countdown) {
        String key = normalizeName(countdown.getName());
        if (countdowns.containsKey(key)) {
            if (registry.debug()) registry.plugin().getLogger().info("[debug] createCountdown: '" + countdown.getName() + "' already exists — skipped");
            return false;
        }
        if (countdown.getScope() == CountdownScope.PLAYER) {
            if (!CountdownScope.supportsPlayerScope(countdown.getType())) {
                throw new IllegalArgumentException("PLAYER scope is only supported for DURATION and MANUAL countdowns.");
            }
            // Templates only describe the timer; players start their own copies.
            countdown.setRunning(false);
            countdown.setTargetInstant(null);
        }
        countdowns.put(key, countdown);
        if (registry.debug()) registry.plugin().getLogger().info("[debug] createCountdown: '" + countdown.getName() + "' type=" + countdown.getType() + " running=" + countdown.isRunning() + " target=" + countdown.getTargetInstant());
        if (countdown.isRunning()) {
            CountdownTypeHandler handler = registry.getHandler(countdown.getType());
            if (handler != null) {
                handler.onStart(countdown, Instant.now());
            } else {
                if (countdown.getType() == CountdownType.DURATION || countdown.getType() == CountdownType.MANUAL) {
                    countdown.setTargetInstant(Instant.now().plusSeconds(countdown.getDurationSeconds()));
                }
            }
            fireStart(countdown);
        }
        return true;
    }

    public boolean deleteCountdown(String name) {
        Countdown removed = countdowns.remove(normalizeName(name));
        if (removed != null) {
            if (registry.debug()) registry.plugin().getLogger().info("[debug] deleteCountdown: '" + name + "'");
            displayManager.clearCountdown(removed);
            clearSessionsOf(removed.getName());
            if (registry.reminders() != null) registry.reminders().forget(removed.getName());
            if (registry.liveEvents() != null) registry.liveEvents().forget(removed.getName());
            return true;
        }
        if (registry.debug()) registry.plugin().getLogger().info("[debug] deleteCountdown: '" + name + "' not found");
        return false;
    }

    /**
     * Replace an existing countdown with an updated instance. Does not fire start/stop events.
     * Returns true if the countdown existed and was replaced.
     */
    public boolean updateCountdown(String name, Countdown updated) {
        String key = normalizeName(name);
        Countdown previous = countdowns.get(key);
        if (previous == null) return false;
        // GUI/editor flows rebuild the countdown from a subset of fields. Scope, audience and display
        // name are not part of those constructors, so carry them over instead of silently resetting them.
        if (previous != updated) {
            updated.setScope(previous.getScope());
            updated.setAudienceWorlds(previous.getAudienceWorlds());
            updated.setDisplayName(previous.getConfiguredDisplayName());
            updated.setEventSettings(previous.getEventSettings());
        }
        countdowns.put(key, updated);
        return true;
    }

    /**
     * Switch a countdown between GLOBAL and PLAYER scope. Moving to PLAYER stops any shared run
     * (only DURATION/MANUAL qualify); moving to GLOBAL ends all running per-player copies.
     *
     * @return {@code false} if the countdown does not exist or its type does not support PLAYER scope
     */
    public boolean changeScope(String name, CountdownScope scope) {
        Countdown countdown = countdowns.get(normalizeName(name));
        if (countdown == null || scope == null) return false;
        if (countdown.getScope() == scope) return true;
        if (scope == CountdownScope.PLAYER) {
            if (!CountdownScope.supportsPlayerScope(countdown.getType())) return false;
            if (countdown.isRunning()) stopCountdown(name); // still GLOBAL here, so this is allowed
            countdown.setRunning(false);
            countdown.setTargetInstant(null);
            countdown.setScope(CountdownScope.PLAYER);
        } else {
            clearSessionsOf(countdown.getName());
            countdown.setScope(CountdownScope.GLOBAL);
        }
        try { save(); } catch (Exception ignored) {}
        return true;
    }

    public boolean startCountdown(String name) {
        Countdown countdown = countdowns.get(normalizeName(name));
        if (countdown == null) {
            if (registry.debug()) registry.plugin().getLogger().info("[debug] startCountdown: '" + name + "' not found");
            return false;
        }
        if (countdown.getScope() == CountdownScope.PLAYER) {
            // Per-player countdowns are started with startForPlayer.
            if (registry.debug()) registry.plugin().getLogger().info("[debug] startCountdown: '" + name + "' is PLAYER scope — use startForPlayer");
            return false;
        }
        if (countdown.isRunning()) {
            if (registry.debug()) registry.plugin().getLogger().info("[debug] startCountdown: '" + name + "' already running");
            return true;
        }
        if (registry.debug()) registry.plugin().getLogger().info("[debug] startCountdown: '" + name + "'");
        // persist change only if state actually changes
        countdown.setRunning(true);
        CountdownTypeHandler handler = registry.getHandler(countdown.getType());
        if (handler != null) {
            handler.onStart(countdown, Instant.now());
        } else {
            if (countdown.getType() == CountdownType.DURATION || countdown.getType() == CountdownType.MANUAL) {
                countdown.setTargetInstant(Instant.now().plusSeconds(countdown.getDurationSeconds()));
            } else if (countdown.getType() == CountdownType.RECURRING) {
                countdown.setTargetInstant(countdown.resolveNextRecurringTarget(Instant.now()));
            }
        }
        fireStart(countdown);
        try { save(); } catch (Exception ignored) {}
        return true;
    }

    public boolean stopCountdown(String name) {
        Countdown countdown = countdowns.get(normalizeName(name));
        if (countdown == null) {
            if (registry.debug()) registry.plugin().getLogger().info("[debug] stopCountdown: '" + name + "' not found");
            return false;
        }
        if (countdown.getScope() == CountdownScope.PLAYER) {
            if (registry.debug()) registry.plugin().getLogger().info("[debug] stopCountdown: '" + name + "' is PLAYER scope — use stopForPlayer");
            return false;
        }
        if (!countdown.isRunning()) {
            if (registry.debug()) registry.plugin().getLogger().info("[debug] stopCountdown: '" + name + "' already stopped");
            return true;
        }
        if (registry.debug()) registry.plugin().getLogger().info("[debug] stopCountdown: '" + name + "'");
        countdown.setRunning(false);
        CountdownTypeHandler handler = registry.getHandler(countdown.getType());
        if (handler != null) {
            handler.onStop(countdown);
        } else {
            if (countdown.getType() == CountdownType.DURATION || countdown.getType() == CountdownType.MANUAL) {
                countdown.setTargetInstant(null);
            }
        }
        displayManager.clearCountdown(countdown);
        try { save(); } catch (Exception ignored) {}
        return true;
    }

    /** Result of {@link #startForPlayer(String, Player)}. */
    public enum PlayerStartResult { STARTED, MISSING, NOT_PLAYER_SCOPE, ALREADY_RUNNING }

    /** Result of {@link #stopForPlayer(String, Player)}. */
    public enum PlayerStopResult { STOPPED, MISSING, NOT_PLAYER_SCOPE, NOT_RUNNING }

    private static String sessionName(String templateName, java.util.UUID player) {
        return templateName + "@" + player;
    }

    /** @return the live per-player session of {@code templateName} for {@code player}, if running */
    public Optional<Countdown> getPlayerSession(String templateName, java.util.UUID player) {
        if (templateName == null || player == null) return Optional.empty();
        return Optional.ofNullable(playerSessions.get(normalizeName(sessionName(normalizeName(templateName), player))));
    }

    /** @return number of currently running per-player copies of one template */
    public int getPlayerSessionCount(String templateName) {
        int n = 0;
        for (Countdown session : playerSessions.values()) {
            if (session.getTemplateName().equalsIgnoreCase(templateName)) n++;
        }
        return n;
    }

    /** @return number of currently running per-player sessions (all templates) */
    public int getPlayerSessionCount() {
        return playerSessions.size();
    }

    /**
     * Start a personal copy of a PLAYER-scope countdown for {@code player}. Fires the usual
     * start actions (message, sound, teleport, firework, event), restricted to that player.
     */
    public PlayerStartResult startForPlayer(String templateName, Player player) {
        Countdown template = countdowns.get(normalizeName(templateName));
        if (template == null) return PlayerStartResult.MISSING;
        if (template.getScope() != CountdownScope.PLAYER) return PlayerStartResult.NOT_PLAYER_SCOPE;
        String key = normalizeName(sessionName(template.getName(), player.getUniqueId()));
        if (playerSessions.containsKey(key)) return PlayerStartResult.ALREADY_RUNNING;
        Countdown session = template.createPlayerSession(sessionName(template.getName(), player.getUniqueId()), player.getUniqueId());
        if (playerSessions.putIfAbsent(key, session) != null) return PlayerStartResult.ALREADY_RUNNING;
        session.setRunning(true);
        CountdownTypeHandler handler = registry.getHandler(session.getType());
        if (handler != null) {
            handler.onStart(session, Instant.now());
        } else {
            session.setTargetInstant(Instant.now().plusSeconds(session.getDurationSeconds()));
        }
        if (registry.debug()) registry.plugin().getLogger().info("[debug] startForPlayer: '" + template.getName() + "' for " + player.getName());
        fireStart(session);
        return PlayerStartResult.STARTED;
    }

    /** Stop (cancel) a player's personal copy without firing end actions. */
    public PlayerStopResult stopForPlayer(String templateName, Player player) {
        Countdown template = countdowns.get(normalizeName(templateName));
        if (template == null) return PlayerStopResult.MISSING;
        if (template.getScope() != CountdownScope.PLAYER) return PlayerStopResult.NOT_PLAYER_SCOPE;
        Countdown session = playerSessions.remove(normalizeName(sessionName(template.getName(), player.getUniqueId())));
        if (session == null) return PlayerStopResult.NOT_RUNNING;
        session.setRunning(false);
        displayManager.clearCountdown(session);
        lastUpdate.remove(session.getName());
        endingFlags.remove(normalizeName(session.getName()));
        lastEndAt.remove(normalizeName(session.getName()));
        return PlayerStopResult.STOPPED;
    }

    private void clearSessionsOf(String templateName) {
        for (Countdown session : new java.util.ArrayList<>(playerSessions.values())) {
            if (session.getTemplateName().equalsIgnoreCase(templateName)) {
                playerSessions.remove(normalizeName(session.getName()));
                session.setRunning(false);
                displayManager.clearCountdown(session);
                lastUpdate.remove(session.getName());
            }
        }
    }

    // Only call this after explicit config changes (create/delete/edit), not on runtime events
    public void save() {
        storage.saveCountdowns(countdowns.values());
    }

    /**
     * Initialize in-memory state for countdowns that are already marked as running
     * (used after loading from storage so handlers can restore their runtime state
     * without firing start events or broadcasting start messages).
     */
    public void resumeRunningCountdowns() {
        Instant now = Instant.now();
        for (Countdown countdown : countdowns.values()) {
            if (!countdown.isRunning()) continue;
            if (registry.debug()) registry.plugin().getLogger().info("[debug] resumeRunningCountdowns: '" + countdown.getName() + "' target=" + countdown.getTargetInstant());
            CountdownTypeHandler handler = registry.getHandler(countdown.getType());
            if (handler != null) {
                try {
                    // Use ensureTarget instead of onStart so that a target already restored
                    // from storage (target_epoch) is preserved rather than being reset to the
                    // full duration.  ensureTarget is a no-op when targetInstant is non-null.
                    handler.ensureTarget(countdown, now);
                } catch (Exception ex) {
                    registry.plugin().getLogger().log(java.util.logging.Level.WARNING, "Error while resuming countdown handler", ex);
                }
            } else {
                // Legacy fallback for types without a registered handler: only set the target
                // if it is absent so that persisted remaining time is not discarded.
                if (countdown.getTargetInstant() == null) {
                    if (countdown.getType() == CountdownType.DURATION || countdown.getType() == CountdownType.MANUAL) {
                        countdown.setTargetInstant(now.plusSeconds(countdown.getDurationSeconds()));
                    } else if (countdown.getType() == CountdownType.RECURRING) {
                        countdown.setTargetInstant(countdown.resolveNextRecurringTarget(now));
                    }
                }
            }
            // force an immediate update on next tick
            lastUpdate.put(countdown.getName(), Instant.EPOCH);
        }
    }

    private void startTask() {
        stopTask();
        // Schedule at every game tick (1 tick = 50 ms) so bossbar and scoreboard can refresh
        // smoothly. Text-based displays are still throttled per-countdown by updateIntervalSeconds.
        task = registry.scheduler().runTaskTimer(this::tick, 1L, 1L);
    }

    private void stopTask() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private void tick() {
        Instant now = Instant.now();
        java.util.List<Countdown> toUpdate = new java.util.ArrayList<>();
        java.util.List<Countdown> allRunning = new java.util.ArrayList<>();
        java.util.Map<Countdown, String> messages = new java.util.HashMap<>();
        java.util.Map<Countdown, Long> remainingMap = new java.util.HashMap<>();

        java.util.List<Countdown> tickable = new java.util.ArrayList<>(countdowns.size() + playerSessions.size());
        for (Countdown candidate : countdowns.values()) {
            // PLAYER-scope templates never tick; only their per-player sessions do.
            if (candidate.getScope() != CountdownScope.PLAYER) tickable.add(candidate);
        }
        tickable.addAll(playerSessions.values());
        for (Countdown countdown : tickable) {
            if (!countdown.isRunning()) {
                continue;
            }
            allRunning.add(countdown);
            Instant target = countdown.getTargetInstant();
            if (target == null) {
                CountdownTypeHandler handler = registry.getHandler(countdown.getType());
                if (handler != null) {
                    try {
                        handler.ensureTarget(countdown, now);
                    } catch (IllegalArgumentException ignore) {
                        // handler could not produce a target
                    }
                } else {
                    if (countdown.getType() == CountdownType.DURATION || countdown.getType() == CountdownType.MANUAL) {
                        countdown.setTargetInstant(now.plusSeconds(countdown.getDurationSeconds()));
                    } else if (countdown.getType() == CountdownType.RECURRING) {
                        countdown.setTargetInstant(countdown.resolveNextRecurringTarget(now));
                    } else {
                        continue;
                    }
                }
                target = countdown.getTargetInstant();
            }

            long remaining = Math.max(0L, target.getEpochSecond() - now.getEpochSecond());
            Instant last = lastUpdate.getOrDefault(countdown.getName(), Instant.EPOCH);
            // Use !isBefore (>=) rather than isAfter (>) so a tick that fires at exactly
            // last + interval is not skipped due to strict comparison.
            if (!now.isBefore(last.plusSeconds(countdown.getUpdateIntervalSeconds()))) {
                lastUpdate.put(countdown.getName(), now);
                String message = buildMessage(countdown, remaining);
                toUpdate.add(countdown);
                messages.put(countdown, message);
                remainingMap.put(countdown, remaining);
                fireTick(countdown, remaining);
            }

            if (remaining <= 0L) {
                String nameKey = normalizeName(countdown.getName());
                java.util.concurrent.atomic.AtomicBoolean flag = endingFlags.computeIfAbsent(nameKey, k -> new java.util.concurrent.atomic.AtomicBoolean(false));
                // Try to claim the end handling for this countdown
                if (!flag.compareAndSet(false, true)) {
                    // Another tick is already handling the end for this countdown.
                    continue;
                }
                try {
                    // Debounce: if we ran an end very recently, skip to avoid duplicate execution
                    Instant lastEnd = lastEndAt.getOrDefault(nameKey, Instant.EPOCH);
                    if (lastEnd.isAfter(now.minusSeconds(1))) {
                        // recent end already executed
                        if (registry.debug()) registry.plugin().getLogger().info("[debug] tick: debounce suppressed end for '" + countdown.getName() + "' (last end: " + lastEnd + ")");
                        continue;
                    }
                    if (registry.debug()) registry.plugin().getLogger().info("[debug] tick: expiry detected for '" + countdown.getName() + "', acquiring end lock");
                    // mark last end now to prevent very close duplicates
                    lastEndAt.put(nameKey, now);

                    fireEnd(countdown);
                    CountdownTypeHandler endHandler = registry.getHandler(countdown.getType());
                    if (endHandler != null) {
                        try {
                            endHandler.ensureTarget(countdown, now);
                        } catch (Exception ignore) {}
                    }
                    // If a handler scheduled a new *future* target, keep running. The target must
                    // actually have changed: expiry is detected on whole seconds, so the old target
                    // can still be up to 999 ms in the future when we get here, and treating that as
                    // "rescheduled" made the end fire a second time once the debounce window passed.
                    Instant newTarget = countdown.getTargetInstant();
                    if (newTarget != null && !newTarget.equals(target) && newTarget.isAfter(now) && countdown.isRunning()) {
                        continue;
                    }
                    // Otherwise stop the countdown and clear displays to avoid repeated end events.
                    countdown.setRunning(false);
                    displayManager.clearCountdown(countdown);
                    // Clean up per-countdown guard maps to prevent unbounded memory growth.
                    endingFlags.remove(nameKey);
                    lastEndAt.remove(nameKey);
                    // Guarantee the ended countdown is passed to displayAll with rem=0 so that
                    // batch display handlers (ScoreboardDisplay batch sidebar, BossBarDisplay) also
                    // clean up, even when the per-countdown update-interval was not due this tick.
                    if (!messages.containsKey(countdown)) {
                        toUpdate.add(countdown);
                        messages.put(countdown, buildMessage(countdown, 0L));
                    }
                    remainingMap.put(countdown, 0L);
                    // Ephemeral countdowns (created via sendNotification) are removed from memory
                    // on end and are never saved to storage.
                    if (countdown.isEphemeral()) {
                        countdowns.remove(nameKey);
                        playerSessions.remove(nameKey);
                        lastUpdate.remove(countdown.getName());
                        // No save() needed — ephemeral countdowns are never persisted.
                    } else {
                        // Persist the stopped state so a reload/restart does not re-fire the end event.
                        try { save(); } catch (Exception ignored) {}
                    }                } finally {
                    flag.set(false);
                }
            }
        }
        // Dispatch batch updates to display manager so stackable handlers (BossBar, Scoreboard)
        // can render and clean up together. Ended countdowns are included at remaining=0 so
        // StackableDisplay implementations receive the signal to remove their visuals (bossbar
        // removeAll, scoreboard batch objective removal). Non-stackable handlers (Chat, ActionBar,
        // Title) already guard against remainingSeconds<=0 and will not send extra messages.
        if (!toUpdate.isEmpty()) {
            try {
                displayManager.displayAll(toUpdate, messages, remainingMap);
            } catch (Exception ignored) {}
        }
        // Fast-refresh: update bossbar (smooth progress) and scoreboard every configured tick interval
        displayManager.onTick(allRunning);
    }

    private String buildMessage(Countdown countdown, long remaining) {
        TimeParts parts = TimeFormat.toParts(remaining);
        String formatted = TimeFormat.format(parts, timeFormatConfig);
        String message = countdown.getFormatMessage();
        message = message.replace("{name}", countdown.getDisplayName())
                .replace("{days}", String.valueOf(parts.days()))
                .replace("{hours}", String.valueOf(parts.hours()))
                .replace("{minutes}", String.valueOf(parts.minutes()))
                .replace("{seconds}", String.valueOf(parts.seconds()))
                .replace("{formatted}", formatted);
        return messageManager.formatWithPrefix(message, Map.of());
    }

    private void fireStart(Countdown countdown) {
        if (registry.debug()) registry.plugin().getLogger().info("[debug] fireStart: '" + countdown.getName() + "'");
        String message = countdown.getStartMessage();
        if (message != null && !message.isBlank()) {
            broadcastToAudience(countdown, messageManager.formatWithPrefix(message,
                    Map.of("name", countdown.getDisplayName())));
        }
        playConfiguredSound(countdown, countdown.getStartSound(), "start");
        // Teleport players if configured
        String teleportLocation = getTeleportLocation(countdown, "start");
        if (teleportLocation != null) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (countdown.isVisibleTo(player)) locationManager.teleportPlayer(player, teleportLocation);
            }
        }
        // Firework show if configured
        fireworkShowManager.launchConfiguredShow(registry.plugin(), registry.scheduler(), countdown, "start");
        // Discord webhook integration: send on countdown_start (not for personal per-player timers)
        if (countdown.getSessionPlayer() == null) sendDiscordWebhooks("countdown_start", countdown, null);
        try {
            Bukkit.getPluginManager().callEvent(new CountdownStartEvent(countdown));
        } catch (Exception ex) {
                registry.plugin().getLogger().log(Level.WARNING, "Error while firing CountdownStartEvent", ex);
        }
    }

    private void fireTick(Countdown countdown, long remaining) {
        try {
            Bukkit.getPluginManager().callEvent(new CountdownTickEvent(countdown, remaining));
        } catch (Exception ex) {
            registry.plugin().getLogger().log(Level.WARNING, "Error while firing CountdownTickEvent", ex);
        }
    }

    private void fireEnd(Countdown countdown) {
        if (registry.debug()) registry.plugin().getLogger().info("[debug] fireEnd: '" + countdown.getName() + "'");
        String message = countdown.getEndMessage();
        if (message != null && !message.isBlank()) {
            broadcastToAudience(countdown, messageManager.formatWithPrefix(message,
                    Map.of("name", countdown.getDisplayName())));
        }
        playConfiguredSound(countdown, countdown.getEndSound(), "end");
        // Teleport players if configured
        String teleportLocation = getTeleportLocation(countdown, "end");
        if (teleportLocation != null) {
            // Per-player timers have no opt-ins: their one player always gets teleported.
            boolean remindedOnly = countdown.getSessionPlayer() == null
                    && "true".equalsIgnoreCase(getTeleportLocation(countdown, "only_reminded"));
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (countdown.isVisibleTo(player) && (!remindedOnly || isReminded(countdown, player))) {
                    locationManager.teleportPlayer(player, teleportLocation);
                }
            }
        }
        // Firework show if configured
        fireworkShowManager.launchConfiguredShow(registry.plugin(), registry.scheduler(), countdown, "end");
        executeEndCommands(countdown);
        executedCount.increment();
        // Discord webhook integration: send on countdown_end (not for personal per-player timers)
        if (countdown.getSessionPlayer() == null) sendDiscordWebhooks("countdown_end", countdown, null);
        try {
            Bukkit.getPluginManager().callEvent(new CountdownEndEvent(countdown));
        } catch (Exception ex) {
            registry.plugin().getLogger().log(Level.WARNING, "Error while firing CountdownEndEvent", ex);
        }
        // Handle auto-restart or starting another countdown as configured.
        try {
            int delaySeconds = countdown.getRestartDelaySeconds();
            long delayTicks = Math.max(0, delaySeconds) * 20L;
            if (countdown.isAutoRestart()) {
                // Restart the same countdown after delay
                registry.scheduler().runTaskLater(() -> startCountdown(countdown.getName()), delayTicks);
            } else if (countdown.getStartCountdown() != null && !countdown.getStartCountdown().isBlank()) {
                String other = countdown.getStartCountdown();
                registry.scheduler().runTaskLater(() -> startCountdown(other), delayTicks);
            }
        } catch (Exception ex) {
            registry.plugin().getLogger().log(Level.WARNING, "Error while scheduling auto-restart/start_countdown", ex);
        }
    }

    

    private boolean isReminded(Countdown countdown, Player player) {
        return registry.reminders() != null
                && registry.reminders().isOptedIn(countdown.getName(), player.getUniqueId());
    }

    // Helper to get teleport location from countdown config (per countdown)
    private String getTeleportLocation(Countdown countdown, String phase) {
        // This assumes the Countdown class is extended to store teleport config, or you can fetch from config if needed
        // For now, try to fetch from config section if available
        // (You may want to refactor to store this in Countdown object for efficiency)
        // Example: countdown.getTeleportLocation("start") or similar
        // Here, fallback to config lookup if not present in object
        // TODO: Refactor as needed for your actual config storage
        try {
            org.bukkit.configuration.file.FileConfiguration config = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(
                new java.io.File(registry.plugin().getDataFolder(), "countdowns.yml"));
            String path = "countdowns." + countdown.getTemplateName() + ".teleport." + phase;
            if (config.contains(path)) {
                return config.getString(path);
            }
        } catch (Exception ignored) {}
        return null;
    }

    private void sendDiscordWebhooks(String trigger, Countdown countdown, Map<String, String> extraPlaceholders) {
        if (discordWebhookConfig == null) return;
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("{event}", countdown.getName());
        placeholders.put("{trigger}", trigger);
        if (extraPlaceholders != null) {
            placeholders.putAll(extraPlaceholders);
        }
        for (DiscordWebhookConfig.Webhook webhook : discordWebhookConfig.getWebhooks()) {
            if (!webhook.enabled || webhook.url == null || webhook.url.isBlank()) continue;
            if (webhook.triggers == null || webhook.triggers.isEmpty() || !webhook.triggers.contains(trigger)) continue;
            DiscordWebhookConfig.Embed embed = webhook.embed;
            if (embed == null) continue;
            // Build embed JSON with placeholder replacement
            java.util.Map<String, Object> embedJson = new java.util.HashMap<>();
            embedJson.put("title", replacePlaceholders(embed.title, countdown, placeholders));
            embedJson.put("description", replacePlaceholders(embed.description, countdown, placeholders));
            if (embed.color != null && !embed.color.isBlank()) {
                try {
                    embedJson.put("color", Integer.decode(embed.color));
                } catch (Exception ignore) {}
            }
            if (embed.footer != null) {
                java.util.Map<String, Object> footer = new java.util.HashMap<>();
                footer.put("text", replacePlaceholders(embed.footer.text, countdown, placeholders));
                if (embed.footer.iconUrl != null) footer.put("icon_url", embed.footer.iconUrl);
                embedJson.put("footer", footer);
            }
            if (embed.thumbnailUrl != null && !embed.thumbnailUrl.isBlank()) {
                embedJson.put("thumbnail", java.util.Map.of("url", embed.thumbnailUrl));
            }
            if (embed.imageUrl != null && !embed.imageUrl.isBlank()) {
                embedJson.put("image", java.util.Map.of("url", embed.imageUrl));
            }
            if (embed.author != null) {
                java.util.Map<String, Object> author = new java.util.HashMap<>();
                author.put("name", replacePlaceholders(embed.author.name, countdown, placeholders));
                if (embed.author.iconUrl != null) author.put("icon_url", embed.author.iconUrl);
                embedJson.put("author", author);
            }
            DiscordWebhookSender.sendWebhook(webhook.url, embedJson);
        }
    }

    private String replacePlaceholders(String input, Countdown countdown, Map<String, String> extra) {
        if (input == null) return null;
        String out = input.replace("{countdown}", countdown.getName());
        long remaining = 0;
        if (countdown.getTargetInstant() != null) {
            remaining = Math.max(0L, countdown.getTargetInstant().getEpochSecond() - java.time.Instant.now().getEpochSecond());
        }
        TimeParts parts = TimeFormat.toParts(remaining);
        out = out.replace("{time_left}", TimeFormat.format(parts, timeFormatConfig));
        out = out.replace("{days}", String.valueOf(parts.days()));
        out = out.replace("{hours}", String.valueOf(parts.hours()));
        out = out.replace("{minutes}", String.valueOf(parts.minutes()));
        out = out.replace("{seconds}", String.valueOf(parts.seconds()));
        if (extra != null) {
            for (Map.Entry<String, String> e : extra.entrySet()) {
                out = out.replace(e.getKey(), e.getValue());
            }
        }
        return out;
    }

    private void executeEndCommands(Countdown countdown) {
        if (countdown.getEndCommands().isEmpty()) {
            return;
        }
        for (String command : countdown.getEndCommands()) {
            if (command == null || command.isBlank()) {
                continue;
            }
            String resolved = command.replace("{name}", countdown.getTemplateName());
            if (countdown.getSessionPlayer() != null) {
                org.bukkit.OfflinePlayer owner = Bukkit.getOfflinePlayer(countdown.getSessionPlayer());
                String playerName = owner == null ? null : owner.getName();
                if (playerName == null) {
                    registry.plugin().getLogger().warning("Skipping end command for countdown '" + countdown.getTemplateName()
                            + "': player " + countdown.getSessionPlayer() + " has no known name.");
                    continue;
                }
                resolved = resolved.replace("{player}", playerName);
            }
            if (resolved.startsWith("/")) {
                resolved = resolved.substring(1);
            }
            try {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), resolved);
                } catch (Exception ex) {
                    registry.plugin().getLogger().log(Level.WARNING,
                            "Error executing end command for countdown " + countdown.getName() + ": " + command, ex);
                }
        }
    }

    /**
     * Send a start/end message to everyone who can see the countdown. Unrestricted countdowns
     * keep the original broadcast-to-everyone behaviour.
     */
    private void broadcastToAudience(Countdown countdown, String message) {
        if (!countdown.hasAudienceRestriction()) {
            displayManager.broadcastMessage(message);
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (countdown.isVisibleTo(player)) player.sendMessage(message);
        }
    }

    private void playConfiguredSound(Countdown countdown, String configuredSound, String phase) {
        String countdownName = countdown.getTemplateName();
        if (configuredSound == null || configuredSound.isBlank()) {
            return;
        }
        final Sound sound;
        try {
            sound = Sound.valueOf(configuredSound.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            registry.plugin().getLogger().warning("Invalid " + phase + " sound '" + configuredSound + "' for countdown '" + countdownName + "'.");
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!countdown.isVisibleTo(player)) continue;
            try {
                player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
            } catch (Exception ignored) {
                // Best effort; continue delivering to other players.
            }
        }
    }

    private String normalizeName(String name) {
        return name == null ? "" : name.toLowerCase(Locale.ROOT);
    }
}
