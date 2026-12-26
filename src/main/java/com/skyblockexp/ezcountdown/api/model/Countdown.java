package com.skyblockexp.ezcountdown.api.model;

import com.skyblockexp.ezcountdown.display.DisplayType;
import java.time.Instant;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;
import com.skyblockexp.ezcountdown.util.DurationParser;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;

/**
 * Represents a configured countdown with metadata and runtime state.
 * <p>
 * Instances are immutable for their configuration properties (name, type,
 * display types, messages, and zone) but maintain mutable runtime state such
 * as `running`, `durationSeconds`, and the computed `targetInstant`.
 */
public final class Countdown {

    /** The unique name of the countdown. */
    private final String name;

    /** The configured countdown type (fixed date, duration, manual, recurring). */
    private final CountdownType type;

    /** The set of display types enabled for this countdown. */
    private final EnumSet<DisplayType> displayTypes;

    /** How often (in seconds) the countdown updates its displays. */
    private final int updateIntervalSeconds;

    /** Optional permission required to see this countdown; null/blank means public. */
    private String visibilityPermission;

    /** Format string used to render the countdown's time (from messages.yml). */
    private final String formatMessage;

    /** Message template shown when the countdown starts. */
    private final String startMessage;

    /** Message template shown when the countdown ends. */
    private final String endMessage;

    /** Optional Bukkit sound name to play when the countdown starts. */
    private String startSound;

    /** Optional Bukkit sound name to play when the countdown ends. */
    private String endSound;

    /** Console commands to execute when the countdown completes. */
    private final java.util.List<String> endCommands;

    /** Time zone used for date/recurring calculations. */
    private final ZoneId zoneId;
    /** Whether the recurring schedule should align to clock boundaries. */
    private final boolean alignToClock;
    /** Interval string to align to (e.g. "2h", "1d"). May be null. */
    private final String alignInterval;
    /** Policy for handling missed runs across restarts. */
    private final MissedRunPolicy missedRunPolicy;
    /** Whether this countdown should automatically restart when it ends. */
    private final boolean autoRestart;
    /** Optional countdown name to start when this countdown ends. */
    private final String startCountdown;
    /** Delay in seconds before performing the restart/start action. */
    private final int restartDelaySeconds;
    /** Boss bar color for this countdown's boss bar display. */
    private final BarColor bossBarColor;
    /** Boss bar style for this countdown's boss bar display. */
    private final BarStyle bossBarStyle;

    /* Mutable runtime state */
    private long durationSeconds;
    private Instant targetInstant;
    private int recurringMonth;
    private int recurringDay;
    private LocalTime recurringTime;
    private boolean running;
    /**
     * When {@code true} this countdown was created programmatically via
     * {@link com.skyblockexp.ezcountdown.api.EzCountdownApi#sendNotification} and should
     * never be persisted to storage and should be removed from memory once it ends.
     */
    private boolean ephemeral = false;

    /**
     * When non-null and non-empty, only the players whose UUIDs are in this set
     * will see this countdown's display output. {@code null} (the default) means
     * the countdown is visible to all players (subject to {@link #visibilityPermission}).
     */
    private Set<UUID> targetPlayers = null;

    /** Whether this countdown is shared (GLOBAL) or a per-player template (PLAYER). */
    private CountdownScope scope = CountdownScope.GLOBAL;

    /**
     * Lower-case world names this countdown is restricted to. Empty means every world.
     * A player is only shown the countdown while standing in one of these worlds.
     */
    private Set<String> audienceWorlds = new HashSet<>();

    /** Titles are only shown once this many seconds or fewer remain; 0 shows them for the whole run. */
    private long titleFromSeconds = 0;

    /** Set on per-player sessions: the owning player. {@code null} for normal countdowns. */
    private UUID sessionPlayer = null;

    /** Set on per-player sessions: the name of the PLAYER-scope template it was copied from. */
    private String templateName = null;

    private String displayName = null;

    private EventSettings eventSettings = EventSettings.NONE;

    /**
     * Create a new Countdown instance.
     *
     * @param name                 unique name of the countdown
     * @param type                 countdown mode
     * @param displayTypes         enabled display types
     * @param updateIntervalSeconds update frequency in seconds
     * @param visibilityPermission permission required to view the countdown
     * @param formatMessage        formatting template for the display
     * @param startMessage         message to show on start
     * @param endMessage           message to show on end
     * @param endCommands          console commands to run on end
     * @param zoneId               time zone for date calculations
     */
    public Countdown(String name,
                     CountdownType type,
                     EnumSet<DisplayType> displayTypes,
                     int updateIntervalSeconds,
                     String visibilityPermission,
                     String formatMessage,
                     String startMessage,
                     String endMessage,
                     java.util.List<String> endCommands,
                     ZoneId zoneId,
                     boolean autoRestart,
                     String startCountdown,
                     int restartDelaySeconds) {
        this.name = Objects.requireNonNull(name, "name");
        this.type = Objects.requireNonNull(type, "type");
        this.displayTypes = displayTypes == null ? EnumSet.noneOf(DisplayType.class) : EnumSet.copyOf(displayTypes);
        this.updateIntervalSeconds = updateIntervalSeconds;
        this.visibilityPermission = visibilityPermission;
        this.formatMessage = formatMessage;
        this.startMessage = startMessage;
        this.endMessage = endMessage;
        this.startSound = null;
        this.endSound = null;
        this.endCommands = endCommands == null ? java.util.List.of() : java.util.List.copyOf(endCommands);
        this.zoneId = zoneId;
        this.alignToClock = false;
        this.alignInterval = null;
        this.missedRunPolicy = MissedRunPolicy.SKIP;
        this.autoRestart = autoRestart;
        this.startCountdown = startCountdown;
        this.restartDelaySeconds = restartDelaySeconds;
        this.bossBarColor = BarColor.BLUE;
        this.bossBarStyle = BarStyle.SOLID;
    }

    /**
     * Backwards-compatible constructor matching the previous API that did not
     * include the auto-restart fields. Delegates to the full constructor with
     * sensible defaults (no auto-restart, no start-target, zero delay).
     */
    public Countdown(String name,
                     CountdownType type,
                     EnumSet<DisplayType> displayTypes,
                     int updateIntervalSeconds,
                     String visibilityPermission,
                     String formatMessage,
                     String startMessage,
                     String endMessage,
                     java.util.List<String> endCommands,
                     ZoneId zoneId) {
        this(name, type, displayTypes, updateIntervalSeconds, visibilityPermission,
            formatMessage, startMessage, endMessage, endCommands, zoneId,
            false, null, 0);
    }

        /**
         * New full constructor including alignment options.
         */
        public Countdown(String name,
                 CountdownType type,
                 EnumSet<DisplayType> displayTypes,
                 int updateIntervalSeconds,
                 String visibilityPermission,
                 String formatMessage,
                 String startMessage,
                 String endMessage,
                 java.util.List<String> endCommands,
                 ZoneId zoneId,
                 boolean autoRestart,
                 String startCountdown,
                 int restartDelaySeconds,
                 boolean alignToClock,
                 String alignInterval,
                 MissedRunPolicy missedRunPolicy) {
        this.name = Objects.requireNonNull(name, "name");
        this.type = Objects.requireNonNull(type, "type");
        this.displayTypes = displayTypes == null ? EnumSet.noneOf(DisplayType.class) : EnumSet.copyOf(displayTypes);
        this.updateIntervalSeconds = updateIntervalSeconds;
        this.visibilityPermission = visibilityPermission;
        this.formatMessage = formatMessage;
        this.startMessage = startMessage;
        this.endMessage = endMessage;
        this.startSound = null;
        this.endSound = null;
        this.endCommands = endCommands == null ? java.util.List.of() : java.util.List.copyOf(endCommands);
        this.zoneId = zoneId;
        this.autoRestart = autoRestart;
        this.startCountdown = startCountdown;
        this.restartDelaySeconds = restartDelaySeconds;
        this.alignToClock = alignToClock;
        this.alignInterval = alignInterval;
        this.missedRunPolicy = missedRunPolicy == null ? MissedRunPolicy.SKIP : missedRunPolicy;
        this.bossBarColor = BarColor.BLUE;
        this.bossBarStyle = BarStyle.SOLID;
        }

    /**
     * Extended constructor that allows specifying boss bar color and style.
     */
    public Countdown(String name,
                     CountdownType type,
                     EnumSet<DisplayType> displayTypes,
                     int updateIntervalSeconds,
                     String visibilityPermission,
                     String formatMessage,
                     String startMessage,
                     String endMessage,
                     java.util.List<String> endCommands,
                     ZoneId zoneId,
                     boolean autoRestart,
                     String startCountdown,
                     int restartDelaySeconds,
                     boolean alignToClock,
                     String alignInterval,
                     MissedRunPolicy missedRunPolicy,
                     BarColor bossBarColor,
                     BarStyle bossBarStyle) {
        this.name = Objects.requireNonNull(name, "name");
        this.type = Objects.requireNonNull(type, "type");
        this.displayTypes = displayTypes == null ? EnumSet.noneOf(DisplayType.class) : EnumSet.copyOf(displayTypes);
        this.updateIntervalSeconds = updateIntervalSeconds;
        this.visibilityPermission = visibilityPermission;
        this.formatMessage = formatMessage;
        this.startMessage = startMessage;
        this.endMessage = endMessage;
        this.startSound = null;
        this.endSound = null;
        this.endCommands = endCommands == null ? java.util.List.of() : java.util.List.copyOf(endCommands);
        this.zoneId = zoneId;
        this.autoRestart = autoRestart;
        this.startCountdown = startCountdown;
        this.restartDelaySeconds = restartDelaySeconds;
        this.alignToClock = alignToClock;
        this.alignInterval = alignInterval;
        this.missedRunPolicy = missedRunPolicy == null ? MissedRunPolicy.SKIP : missedRunPolicy;
        this.bossBarColor = bossBarColor == null ? BarColor.BLUE : bossBarColor;
        this.bossBarStyle = bossBarStyle == null ? BarStyle.SOLID : bossBarStyle;
    }

    /** @return countdown name */
    public String getName() { return name; }

    /** @return configured countdown type */
    public CountdownType getType() { return type; }

    /**
     * @return a copy of the display types enabled for this countdown
     */
    public EnumSet<DisplayType> getDisplayTypes() { return EnumSet.copyOf(displayTypes); }

    /** @return update interval in seconds */
    public int getUpdateIntervalSeconds() { return updateIntervalSeconds; }

    /** @return visibility permission or null if public */
    public String getVisibilityPermission() { return visibilityPermission; }

    /** Set the permission players need to see this countdown; null/blank/"all" removes the requirement. */
    public void setVisibilityPermission(String permission) {
        this.visibilityPermission = (permission == null || permission.isBlank() || "all".equalsIgnoreCase(permission.trim()))
                ? null : permission.trim();
    }

    /** @return raw format message (from messages.yml) */
    public String getFormatMessage() { return formatMessage; }

    /** @return start message template */
    public String getStartMessage() { return startMessage; }

    /** @return end message template */
    public String getEndMessage() { return endMessage; }

    /** @return optional sound name to play on start, or null when disabled */
    public String getStartSound() { return startSound; }

    /** Set optional start sound name; null/blank disables start sound. */
    public void setStartSound(String startSound) {
        this.startSound = (startSound == null || startSound.isBlank()) ? null : startSound;
    }

    /** @return optional sound name to play on end, or null when disabled */
    public String getEndSound() { return endSound; }

    /** Set optional end sound name; null/blank disables end sound. */
    public void setEndSound(String endSound) {
        this.endSound = (endSound == null || endSound.isBlank()) ? null : endSound;
    }

    /** @return immutable copy of end commands */
    public java.util.List<String> getEndCommands() { return java.util.List.copyOf(endCommands); }

    /** @return configured ZoneId used for date operations */
    public ZoneId getZoneId() { return zoneId; }

    /** @return whether the countdown is currently running */
    public boolean isRunning() { return running; }

    /** Set whether the countdown is running. */
    public void setRunning(boolean running) { this.running = running; }

    /**
     * @return {@code true} if this countdown was created as an ephemeral notification
     *         (never persisted to storage and auto-removed from memory on end)
     */
    public boolean isEphemeral() { return ephemeral; }

    /** Package-private — set by {@link CountdownBuilder#ephemeral(boolean)}. */
    void setEphemeral(boolean ephemeral) { this.ephemeral = ephemeral; }

    /**
     * Returns an unmodifiable snapshot of the player UUIDs this countdown is
     * restricted to, or {@code null} if the countdown is visible to all players
     * (subject to {@link #getVisibilityPermission()}).
     */
    public Set<UUID> getTargetPlayers() {
        return targetPlayers == null ? null : java.util.Collections.unmodifiableSet(targetPlayers);
    }

    /**
     * Restrict this countdown's display output to the given players.
     * Pass {@code null} or an empty collection to remove the restriction and
     * make the countdown visible to all players again.
     *
     * @param players target player UUIDs; {@code null} clears the restriction
     */
    public void setTargetPlayers(Collection<UUID> players) {
        this.targetPlayers = (players == null || players.isEmpty()) ? null : new HashSet<>(players);
    }

    /**
     * Returns {@code true} if {@code player} should receive display updates
     * from this countdown.
     *
     * <p>A player is visible when both conditions are satisfied:
     * <ol>
     *   <li>The player is in the {@linkplain #getTargetPlayers() target set}
     *       (or no target set is configured).</li>
     *   <li>The player has the {@linkplain #getVisibilityPermission() visibility
     *       permission} (or no permission is configured).</li>
     * </ol>
     */
    public boolean isVisibleTo(Player player) {
        if (targetPlayers != null && !targetPlayers.isEmpty()
                && !targetPlayers.contains(player.getUniqueId())) {
            return false;
        }
        if (!audienceWorlds.isEmpty()) {
            org.bukkit.World world = player.getWorld();
            if (world == null || !audienceWorlds.contains(world.getName().toLowerCase(java.util.Locale.ROOT))) {
                return false;
            }
        }
        String perm = visibilityPermission;
        return perm == null || perm.isBlank() || player.hasPermission(perm);
    }

    /**
     * @return {@code true} if any audience restriction (player set, world list or
     *         permission) is configured, i.e. not every online player can see it
     */
    public boolean hasAudienceRestriction() {
        return (targetPlayers != null && !targetPlayers.isEmpty())
                || !audienceWorlds.isEmpty()
                || (visibilityPermission != null && !visibilityPermission.isBlank());
    }

    /** @return the countdown's scope */
    public CountdownScope getScope() { return scope; }

    /** Set the scope. Callers must make sure the type supports it ({@link CountdownScope#supportsPlayerScope}). */
    public void setScope(CountdownScope scope) {
        this.scope = scope == null ? CountdownScope.GLOBAL : scope;
    }

    /** @return {@code true} for a PLAYER-scope template (never ticks by itself) */
    public boolean isPlayerScoped() { return scope == CountdownScope.PLAYER && sessionPlayer == null; }

    /** @return unmodifiable set of lower-case world names, empty when every world is allowed */
    public Set<String> getAudienceWorlds() { return java.util.Collections.unmodifiableSet(audienceWorlds); }

    public long getTitleFromSeconds() { return titleFromSeconds; }

    public void setTitleFromSeconds(long seconds) { this.titleFromSeconds = Math.max(0, seconds); }

    /** Restrict display to the given worlds. {@code null}/empty clears the restriction. */
    public void setAudienceWorlds(Collection<String> worlds) {
        Set<String> next = new HashSet<>();
        if (worlds != null) {
            for (String w : worlds) {
                if (w != null && !w.isBlank()) next.add(w.trim().toLowerCase(java.util.Locale.ROOT));
            }
        }
        this.audienceWorlds = next;
    }

    /** @return the owning player when this is a per-player session, otherwise {@code null} */
    public UUID getSessionPlayer() { return sessionPlayer; }

    /** @return the name shown to players: the template name for sessions, else {@link #getName()} */
    public String getTemplateName() { return templateName != null ? templateName : name; }

    /**
     * Build a running-ready copy of this PLAYER-scope template for one player. The copy is
     * ephemeral (never persisted), visible only to that player and carries the same
     * messages, sounds, commands, displays, worlds and permission as the template.
     *
     * @param sessionName unique name for the session (used as display/boss bar key)
     * @param player      owning player
     */
    /** @return the configured {@code display-name}, or a readable form of the id: {@code kit_cooldown} is "Kit cooldown" */
    public String getDisplayName() {
        if (displayName != null) return displayName;
        String readable = getTemplateName().replace('_', ' ').replace('-', ' ').strip();
        if (readable.isEmpty()) return getTemplateName();
        return Character.toUpperCase(readable.charAt(0)) + readable.substring(1);
    }

    /** @return the {@code display-name} as configured, or null when none is set */
    public String getConfiguredDisplayName() { return displayName; }

    public void setDisplayName(String displayName) {
        this.displayName = displayName == null || displayName.isBlank() ? null : displayName;
    }

    public EventSettings getEventSettings() { return eventSettings; }

    public void setEventSettings(EventSettings settings) {
        this.eventSettings = settings == null ? EventSettings.NONE : settings;
    }

    public Countdown createPlayerSession(String sessionName, UUID player) {
        Countdown copy = new Countdown(sessionName, type, displayTypes, updateIntervalSeconds,
                visibilityPermission, formatMessage, startMessage, endMessage, endCommands, zoneId,
                false, null, 0, false, null, MissedRunPolicy.SKIP, bossBarColor, bossBarStyle);
        copy.startSound = startSound;
        copy.endSound = endSound;
        copy.durationSeconds = durationSeconds;
        copy.audienceWorlds = new HashSet<>(audienceWorlds);
        copy.titleFromSeconds = titleFromSeconds;
        copy.scope = CountdownScope.PLAYER;
        copy.sessionPlayer = Objects.requireNonNull(player, "player");
        copy.templateName = name;
        copy.displayName = displayName;
        copy.eventSettings = eventSettings;
        copy.ephemeral = true;
        copy.targetPlayers = new HashSet<>(java.util.List.of(player));
        return copy;
    }

    /** @return configured duration in seconds for duration/manual types */
    public long getDurationSeconds() { return durationSeconds; }

    /** Set the duration in seconds. */
    public void setDurationSeconds(long durationSeconds) { this.durationSeconds = durationSeconds; }

    /** @return the current target Instant, or null if not set */
    public Instant getTargetInstant() { return targetInstant; }

    /** Set the target instant for fixed-date or duration-based countdowns. */
    public void setTargetInstant(Instant targetInstant) { this.targetInstant = targetInstant; }

    /** @return recurring month (1-12) for recurring countdowns */
    public int getRecurringMonth() { return recurringMonth; }

    /** Set the recurring month (1-12). */
    public void setRecurringMonth(int recurringMonth) { this.recurringMonth = recurringMonth; }

    /** @return recurring day-of-month for recurring countdowns */
    public int getRecurringDay() { return recurringDay; }

    /** Set the recurring day-of-month. */
    public void setRecurringDay(int recurringDay) { this.recurringDay = recurringDay; }

    /** @return recurring time for recurring countdowns */
    public LocalTime getRecurringTime() { return recurringTime; }

    /** Set the recurring time. */
    public void setRecurringTime(LocalTime recurringTime) { this.recurringTime = recurringTime; }

    /** @return whether this countdown should automatically restart when finished */
    public boolean isAutoRestart() { return autoRestart; }

    /** @return configured countdown name to start on end, or null if not set */
    public String getStartCountdown() { return startCountdown; }

    /** @return configured delay in seconds before restart/start actions */
    public int getRestartDelaySeconds() { return restartDelaySeconds; }

    /**
     * Resolve the next target Instant for a recurring countdown given the provided
     * current time. This considers the configured `recurringMonth`, `recurringDay`
     * and `recurringTime` as well as the countdown's `zoneId`.
     *
     * @param now current instant used as reference
     * @return the next occurrence Instant for the recurring countdown
     */
    public Instant resolveNextRecurringTarget(Instant now) {
        // If alignment to clock is enabled and an align interval is provided,
        // compute the next occurrence aligned to the given interval relative
        // to the start of day in the configured zone. This supports values
        // like "2h" or "1d" and ensures DST-handling via ZonedDateTime.
        if (alignToClock && alignInterval != null && !alignInterval.isBlank()) {
            try {
                long intervalSeconds = DurationParser.parseToSeconds(alignInterval);
                if (intervalSeconds > 0) {
                    ZonedDateTime zoneNow = ZonedDateTime.ofInstant(now, zoneId);
                    ZonedDateTime startOfDay = zoneNow.toLocalDate().atStartOfDay(zoneId);
                    long secondsSinceStart = Duration.between(startOfDay.toInstant(), zoneNow.toInstant()).getSeconds();
                    long rem = secondsSinceStart % intervalSeconds;
                    long delta = rem == 0 ? 0 : (intervalSeconds - rem);
                    ZonedDateTime candidate = zoneNow.plusSeconds(delta);
                    if (candidate.toInstant().isBefore(now)) candidate = candidate.plusSeconds(intervalSeconds);
                    return candidate.toInstant();
                }
            } catch (IllegalArgumentException ex) {
                // fall through to legacy behavior if parse fails
            }
        }

        // Legacy behavior: resolve next occurrence based on configured
        // recurring month/day/time (yearly-like behavior).
        LocalDate currentDate = LocalDate.ofInstant(now, zoneId);
        LocalDate targetDate = LocalDate.of(currentDate.getYear(), recurringMonth, recurringDay);
        if (!targetDate.isAfter(currentDate) || targetDate.isEqual(currentDate)) {
            if (!LocalTime.ofInstant(now, zoneId).isBefore(recurringTime)) {
                targetDate = targetDate.plusYears(1);
            }
        }
        return targetDate.atTime(recurringTime).atZone(zoneId).toInstant();
    }

    /** @return whether this countdown aligns recurring runs to clock boundaries */
    public boolean isAlignToClock() { return alignToClock; }

    /** @return align interval string (e.g. "2h"), or null if not set */
    public String getAlignInterval() { return alignInterval; }

    /** @return policy describing how missed runs are handled across restarts */
    public MissedRunPolicy getMissedRunPolicy() { return missedRunPolicy; }

    /** @return configured boss bar color for this countdown */
    public BarColor getBossBarColor() { return bossBarColor; }

    /** @return configured boss bar style for this countdown */
    public BarStyle getBossBarStyle() { return bossBarStyle; }
}
