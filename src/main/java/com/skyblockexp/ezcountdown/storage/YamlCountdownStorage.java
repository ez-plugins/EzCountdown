package com.skyblockexp.ezcountdown.storage;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.api.model.CountdownType;
import com.skyblockexp.ezcountdown.api.model.EventSettings;
import com.skyblockexp.ezcountdown.display.DisplayType;
import com.skyblockexp.ezcountdown.manager.CountdownDefaults;
import com.skyblockexp.ezcountdown.type.CountdownTypeHandler;
import com.skyblockexp.ezcountdown.util.DurationParser;
import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.logging.Level;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class YamlCountdownStorage implements CountdownStorage {

    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private CountdownDefaults defaults;
    private final File storageFile;
    private final java.util.logging.Logger logger;
    private java.util.Map<CountdownType, CountdownTypeHandler> handlers = java.util.Map.of();

    public YamlCountdownStorage(CountdownDefaults defaults, File storageFile, java.util.logging.Logger logger) {
        this.defaults = Objects.requireNonNull(defaults, "defaults");
        this.storageFile = Objects.requireNonNull(storageFile, "storageFile");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    public void setDefaults(CountdownDefaults defaults) {
        if (defaults == null) return;
        this.defaults = defaults;
    }

     public void setHandlerRegistry(java.util.Map<CountdownType, CountdownTypeHandler> handlers) {
        if (handlers == null) return;
        this.handlers = handlers;
    }

    @Override
    public Collection<Countdown> loadCountdowns() {
        if (!storageFile.exists()) {
            // Resource copy should be handled by bootstrap; log if missing
            logger.warning("Storage file missing: " + storageFile.getAbsolutePath());
            return new ArrayList<>();
        }
        FileConfiguration config = YamlConfiguration.loadConfiguration(storageFile);
        ConfigurationSection root = config.getConfigurationSection("countdowns");
        Collection<Countdown> countdowns = new ArrayList<>();
        if (root == null) {
            return countdowns;
        }
        for (String key : root.getKeys(false)) {
            ConfigurationSection section = root.getConfigurationSection(key);
            if (section == null) continue;
            try {
                // Treat missing display.types differently from an explicit empty list.
                // If the key is absent, pass null so parseDisplayTypes uses defaults; if present but empty, use empty list.
                List<String> displayEntries = section.isSet("display.types") ? section.getStringList("display.types") : null;
                Countdown countdown = parseCountdown(key, section, displayEntries);
                if (countdown != null) countdowns.add(countdown);
            } catch (IllegalArgumentException ex) {
                logger.log(Level.WARNING, "Failed to load countdown " + key + ": " + ex.getMessage(), ex);
            }
        }
        return countdowns;
    }

    @Override
    public void saveCountdowns(Collection<Countdown> countdowns) {
        FileConfiguration config = new YamlConfiguration();
        ConfigurationSection root = config.createSection("countdowns");
        FileConfiguration previous = storageFile.exists() ? YamlConfiguration.loadConfiguration(storageFile) : null;
        for (Countdown countdown : countdowns) {
            // Ephemeral countdowns (created via sendNotification) are never persisted.
            if (countdown.isEphemeral()) continue;
            ConfigurationSection section = root.createSection(countdown.getName());
            section.set("type", countdown.getType().name());
            keepHandEditedSections(previous, countdown.getName(), section);
            if (countdown.getConfiguredDisplayName() != null) section.set("display-name", countdown.getConfiguredDisplayName());
            saveEvent(countdown.getEventSettings(), section);
            section.set("running", countdown.isRunning());
            section.set("display.types", countdown.getDisplayTypes().stream().map(Enum::name).toList());
            section.set("display.update-interval", countdown.getUpdateIntervalSeconds());
            if (countdown.getVisibilityPermission() == null || countdown.getVisibilityPermission().isBlank()) {
                section.set("display.visibility", "all");
            } else {
                section.set("display.visibility", countdown.getVisibilityPermission());
            }
            if (!countdown.getAudienceWorlds().isEmpty()) {
                section.set("display.worlds", new ArrayList<>(countdown.getAudienceWorlds()));
            }
            if (countdown.getScope() != com.skyblockexp.ezcountdown.api.model.CountdownScope.GLOBAL) {
                section.set("scope", countdown.getScope().name());
            }
            section.set("messages.format", countdown.getFormatMessage());
            section.set("messages.start", countdown.getStartMessage());
            section.set("messages.end", countdown.getEndMessage());
            section.set("sounds.start", countdown.getStartSound());
            section.set("sounds.end", countdown.getEndSound());
            section.set("commands.end", countdown.getEndCommands());
            section.set("zone", countdown.getZoneId().getId());
            section.set("timezone", countdown.getZoneId().getId());
            section.set("align_to_clock", countdown.isAlignToClock());
            if (countdown.getAlignInterval() != null) section.set("align_interval", countdown.getAlignInterval());
            section.set("missed_run_policy", countdown.getMissedRunPolicy().name());
            section.set("auto_restart", countdown.isAutoRestart());
            if (countdown.getStartCountdown() != null) section.set("start_countdown", countdown.getStartCountdown());
            section.set("restart_delay_seconds", countdown.getRestartDelaySeconds());
            CountdownTypeHandler handler = handlers.get(countdown.getType());
            if (handler != null) {
                handler.serialize(countdown, section);
            } else {
                switch (countdown.getType()) {
                    case FIXED_DATE -> section.set("target", DATE_TIME_FORMAT.format(countdown.getTargetInstant().atZone(countdown.getZoneId())));
                    case DURATION, MANUAL -> section.set("duration", countdown.getDurationSeconds() + "s");
                    case RECURRING -> {
                        section.set("recurring.month", countdown.getRecurringMonth());
                        section.set("recurring.day", countdown.getRecurringDay());
                        section.set("recurring.time", countdown.getRecurringTime().toString());
                    }
                }
            }
            if (countdown.getTitleFromSeconds() > 0) {
                section.set("display.title.from", countdown.getTitleFromSeconds() + "s");
            }
            // Persist boss bar color/style for per-countdown customization
            try {
                section.set("display.bossbar.color", countdown.getBossBarColor().name());
                section.set("display.bossbar.style", countdown.getBossBarStyle().name());
            } catch (NoClassDefFoundError ignored) {
                // If running in an environment without the BossBar API, skip persisting these values
            }
        }
        try {
            config.save(storageFile);
        } catch (IOException ex) {
            logger.log(Level.SEVERE, "Failed to save countdowns.yml", ex);
        }
    }

    /** Parses one countdown section, for example a preset. */
    public Countdown parse(String name, ConfigurationSection section) {
        return parseCountdown(name, section, section.isSet("display.types") ? section.getStringList("display.types") : null);
    }

    private Countdown parseCountdown(String name, ConfigurationSection section, List<String> displayEntries) {
        Countdown countdown = parseBase(name, section, displayEntries);
        if (countdown == null) return null;
        // Audience + scope are type-independent, so they are applied here once for every handler.
        countdown.setAudienceWorlds(section.getStringList("display.worlds"));
        countdown.setDisplayName(section.getString("display-name"));
        if (section.isSet("display.title.from")) {
            try {
                countdown.setTitleFromSeconds(DurationParser.parseToSeconds(section.getString("display.title.from")));
            } catch (IllegalArgumentException ex) {
                logger.warning("Invalid display.title.from for countdown '" + name + "', showing the title for the whole run.");
            }
        }
        countdown.setEventSettings(parseEvent(name, section.getConfigurationSection("event")));
        String scopeRaw = section.getString("scope", "GLOBAL");
        com.skyblockexp.ezcountdown.api.model.CountdownScope scope;
        try {
            scope = com.skyblockexp.ezcountdown.api.model.CountdownScope.valueOf(scopeRaw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unknown scope '" + scopeRaw + "' (use GLOBAL or PLAYER).");
        }
        if (scope == com.skyblockexp.ezcountdown.api.model.CountdownScope.PLAYER) {
            if (!com.skyblockexp.ezcountdown.api.model.CountdownScope.supportsPlayerScope(countdown.getType())) {
                throw new IllegalArgumentException("scope PLAYER is only supported for DURATION and MANUAL countdowns.");
            }
            // A template never runs by itself; players start their own copies.
            countdown.setRunning(false);
            countdown.setTargetInstant(null);
        }
        countdown.setScope(scope);
        return countdown;
    }

    private EventSettings parseEvent(String name, ConfigurationSection event) {
        if (event == null) return EventSettings.NONE;
        Long window = null;
        if (event.isSet("join-window")) {
            try {
                window = DurationParser.parseToSeconds(event.getString("join-window"));
            } catch (IllegalArgumentException ex) {
                logger.warning("Invalid event.join-window for countdown '" + name + "', using hub.join.window.");
            }
        }
        List<String> description = event.isList("description") ? event.getStringList("description")
                : event.isSet("description") ? List.of(event.getString("description")) : List.of();
        return new EventSettings(description, event.getString("location"), window,
                event.getStringList("rewards"), event.getBoolean("hidden", false), event.getString("reminder-sound"));
    }

    private static void saveEvent(EventSettings settings, ConfigurationSection section) {
        if (!settings.description().isEmpty()) section.set("event.description", settings.description());
        if (settings.location() != null) section.set("event.location", settings.location());
        if (settings.joinWindowSeconds() != null) section.set("event.join-window", settings.joinWindowSeconds() + "s");
        if (!settings.rewards().isEmpty()) section.set("event.rewards", settings.rewards());
        if (settings.hidden()) section.set("event.hidden", true);
        if (settings.reminderSound() != null) section.set("event.reminder-sound", settings.reminderSound());
    }

    private Countdown parseBase(String name, ConfigurationSection section, List<String> displayEntries) {
        CountdownType type = CountdownType.valueOf(section.getString("type", "FIXED_DATE").toUpperCase(Locale.ROOT));
        CountdownTypeHandler handler = handlers.get(type);
        if (handler != null) {
            return handler.parse(name, section, defaults);
        }
        // Fallback to legacy parsing
        EnumSet<DisplayType> displayTypes = parseDisplayTypes(displayEntries);
        int updateInterval = section.getInt("display.update-interval", defaults.updateIntervalSeconds());
        String visibility = section.getString("display.visibility", defaults.visibilityPermission());
        if ("all".equalsIgnoreCase(visibility)) visibility = null;
        String format = section.getString("messages.format", defaults.formatMessage());
        String start = section.getString("messages.start", defaults.startMessage());
        String end = section.getString("messages.end", defaults.endMessage());
        String startSound = section.getString("sounds.start", null);
        String endSound = section.getString("sounds.end", null);
        List<String> endCommands = section.getStringList("commands.end").stream().filter(command -> command != null && !command.isBlank()).toList();
        String zoneKey = section.isSet("timezone") ? section.getString("timezone") : section.getString("zone", defaults.zoneId().getId());
        ZoneId zoneId = ZoneId.of(zoneKey);

        boolean autoRestart = section.getBoolean("auto_restart", false);
        String startCountdown = section.getString("start_countdown", null);
        int restartDelay = section.getInt("restart_delay_seconds", 0);

        boolean alignToClock = section.getBoolean("align_to_clock", false);
        String alignInterval = section.getString("align_interval", null);
        String missedRunRaw = section.getString("missed_run_policy", "SKIP");
        com.skyblockexp.ezcountdown.api.model.MissedRunPolicy missedPolicy;
        try {
            missedPolicy = com.skyblockexp.ezcountdown.api.model.MissedRunPolicy.valueOf(missedRunRaw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            missedPolicy = com.skyblockexp.ezcountdown.api.model.MissedRunPolicy.SKIP;
        }

        // Parse optional boss bar color/style (fallback to BLUE/SOLID on invalid/missing)
        String bossColorRaw = section.getString("display.bossbar.color", "BLUE");
        String bossStyleRaw = section.getString("display.bossbar.style", "SOLID");
        org.bukkit.boss.BarColor bossColor;
        org.bukkit.boss.BarStyle bossStyle;
        try {
            bossColor = org.bukkit.boss.BarColor.valueOf(bossColorRaw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            logger.warning("Invalid boss bar color '" + bossColorRaw + "' for countdown '" + name + "' — using default BLUE.");
            bossColor = org.bukkit.boss.BarColor.BLUE;
        }
        try {
            bossStyle = org.bukkit.boss.BarStyle.valueOf(bossStyleRaw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            logger.warning("Invalid boss bar style '" + bossStyleRaw + "' for countdown '" + name + "' — using default SOLID.");
            bossStyle = org.bukkit.boss.BarStyle.SOLID;
        }

        Countdown countdown = new Countdown(name, type, displayTypes, updateInterval, visibility, format, start, end, endCommands, zoneId, autoRestart, startCountdown, restartDelay, alignToClock, alignInterval, missedPolicy, bossColor, bossStyle);
        countdown.setStartSound(startSound);
        countdown.setEndSound(endSound);
        countdown.setRunning(section.getBoolean("running", type != CountdownType.MANUAL));

        switch (type) {
            case FIXED_DATE -> {
                String target = section.getString("target");
                if (target == null) throw new IllegalArgumentException("Missing target date for fixed date countdown.");
                countdown.setTargetInstant(ZonedDateTime.of(LocalDateTime.parse(target, DATE_TIME_FORMAT), zoneId).toInstant());
            }
            case DURATION, MANUAL -> {
                String durationValue = section.getString("duration", "0s");
                countdown.setDurationSeconds(DurationParser.parseToSeconds(durationValue));
                if (countdown.isRunning() && countdown.getTargetInstant() == null) countdown.setTargetInstant(Instant.now().plusSeconds(countdown.getDurationSeconds()));
            }
            case RECURRING -> {
                countdown.setRecurringMonth(section.getInt("recurring.month", 1));
                countdown.setRecurringDay(section.getInt("recurring.day", 1));
                String timeValue = section.getString("recurring.time", "00:00");
                countdown.setRecurringTime(LocalTime.parse(timeValue));
                countdown.setTargetInstant(countdown.resolveNextRecurringTarget(Instant.now()));
            }
        }
        if (type == CountdownType.FIXED_DATE && countdown.isRunning() && countdown.getTargetInstant() != null) {
            if (countdown.getTargetInstant().isBefore(Instant.now())) countdown.setRunning(false);
        }
        return countdown;
    }

    /**
     * {@code teleport} and {@code firework} are read straight from the file and are not part of the
     * {@link Countdown} model, so rewriting the file from the model alone would delete them.
     */
    private static void keepHandEditedSections(FileConfiguration previous, String name, ConfigurationSection target) {
        if (previous == null) return;
        for (String key : List.of("teleport", "firework")) {
            ConfigurationSection old = previous.getConfigurationSection("countdowns." + name + "." + key);
            if (old == null) continue;
            for (String path : old.getKeys(true)) {
                if (!old.isConfigurationSection(path)) target.set(key + "." + path, old.get(path));
            }
        }
    }

    private EnumSet<DisplayType> parseDisplayTypes(List<String> entries) {
        EnumSet<DisplayType> types = EnumSet.noneOf(DisplayType.class);
        if (entries == null) {
            // key missing -> use defaults
            types.addAll(defaults.displayTypes());
            return types;
        }
        if (entries.isEmpty()) {
            // explicit empty list -> no displays
            return types;
        }
        for (String entry : entries) {
            try {
                types.add(DisplayType.valueOf(entry.toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ex) {
                logger.warning("Unknown display type: " + entry);
            }
        }
        if (types.isEmpty()) {
            types.addAll(defaults.displayTypes());
        }
        return types;
    }
}
