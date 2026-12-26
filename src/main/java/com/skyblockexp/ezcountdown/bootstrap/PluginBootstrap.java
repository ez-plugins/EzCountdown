package com.skyblockexp.ezcountdown.bootstrap;

import com.skyblockexp.ezcountdown.EzCountdownPlugin;
import com.skyblockexp.ezcountdown.command.CountdownCommand;
import com.skyblockexp.ezcountdown.command.CountdownPermissions;
import com.skyblockexp.ezcountdown.command.LocationPermissions;
import com.skyblockexp.ezcountdown.manager.DisplayManager;
import com.skyblockexp.ezcountdown.config.LocationsConfig;
import com.skyblockexp.ezcountdown.manager.LocationManager;
import com.skyblockexp.ezcountdown.manager.CountdownDefaults;
import com.skyblockexp.ezcountdown.manager.CountdownManager;
import com.skyblockexp.ezcountdown.manager.MessageManager;
import com.skyblockexp.ezcountdown.storage.CountdownStorage;
import com.skyblockexp.ezcountdown.storage.YamlCountdownStorage;
import com.skyblockexp.ezcountdown.listener.ChatInputListener;
import com.skyblockexp.ezcountdown.gui.MainGui;
import com.skyblockexp.ezcountdown.gui.EditorMenu;
import com.skyblockexp.ezcountdown.gui.DisplayEditor;
import com.skyblockexp.ezcountdown.gui.CommandsEditor;
import com.skyblockexp.ezcountdown.listener.GuiClickListener;
import com.skyblockexp.ezcountdown.type.FixedDateHandler;
import com.skyblockexp.ezcountdown.type.DurationHandler;
import com.skyblockexp.ezcountdown.type.ManualHandler;
import com.skyblockexp.ezcountdown.type.RecurringHandler;
import com.skyblockexp.ezcountdown.config.ConfigService;
import com.skyblockexp.ezcountdown.config.DiscordWebhookConfig;
import com.skyblockexp.ezcountdown.gui.GuiManager;
import com.skyblockexp.ezcountdown.integration.PlaceholderIntegration;
import com.skyblockexp.ezcountdown.integration.SpigotIntegration;
import com.skyblockexp.ezcountdown.display.DisplayType;
import org.bukkit.Bukkit;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.configuration.file.FileConfiguration;
import org.bstats.bukkit.Metrics;
import com.skyblockexp.ezcountdown.compat.scheduler.SchedulerAdapter;
import com.skyblockexp.ezcountdown.compat.scheduler.SchedulerAdapterFactory;
import org.bstats.charts.SingleLineChart;

import java.io.File;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;

public final class PluginBootstrap {
    private PluginBootstrap() {}

    public static Registry start(EzCountdownPlugin plugin) {
        plugin.saveDefaultConfig();
        plugin.getDataFolder().mkdirs();
        ensureResource(plugin, "messages.yml");
        ensureResource(plugin, "discord.yml");

        // Use ConfigService to centralize config loading
        ConfigService configService = new ConfigService(plugin);
        MessageManager messageManager = configService.messages();
        CountdownDefaults defaults = configService.loadDefaults();
        CountdownPermissions permissions = configService.loadPermissions();
        DisplayManager displayManager = new DisplayManager(configService);

        ensureResource(plugin, "countdowns.yml");
        File storageFile = new File(plugin.getDataFolder(), "countdowns.yml");
        CountdownStorage storage = new YamlCountdownStorage(defaults, storageFile, plugin.getLogger());

        ensureResource(plugin, "locations.yml");
        LocationsConfig locationsConfig = new LocationsConfig(plugin.getDataFolder());
        LocationManager locationManager = new LocationManager(locationsConfig);
        LocationPermissions locationPermissions = configService.loadLocationPermissions();

        // Load Discord config
        DiscordWebhookConfig discordWebhookConfig = configService.loadDiscordConfig();

        // Scheduler abstraction — Folia uses GlobalRegionScheduler, Paper/Spigot uses BukkitScheduler
        SchedulerAdapter scheduler = SchedulerAdapterFactory.create(plugin);
        plugin.getLogger().info("Scheduler: " + scheduler.getClass().getSimpleName());

        // Create a registry placeholder so CountdownManager can reference plugin and other services
        Registry registry = new Registry(plugin, messageManager, defaults, permissions, displayManager, storage, locationManager, locationPermissions, null, null, scheduler);

        // Register default countdown type handlers
        registry.registerHandler(new FixedDateHandler());
        registry.registerHandler(new DurationHandler());
        registry.registerHandler(new ManualHandler());
        registry.registerHandler(new RecurringHandler());

        // Provide handler registry to storage if using YamlCountdownStorage
        if (storage instanceof YamlCountdownStorage yamlStorage) {
            yamlStorage.setHandlerRegistry(registry.handlersMap());
        }

        registry.setDebug(configService.loadDebug());
        displayManager.setDebug(registry.debug());

        CountdownManager countdownManager = new CountdownManager(registry, discordWebhookConfig, storage, displayManager, messageManager, locationManager);
        // register into registry
        registry.setCountdownManager(countdownManager);
        countdownManager.setTimeFormatConfig(configService.loadTimeFormatConfig());
        countdownManager.load();
        int loadedCount = countdownManager.getCountdownCount();
        long runningCount = countdownManager.getCountdowns().stream().filter(c -> c.isRunning()).count();
        plugin.getLogger().info("Loaded " + loadedCount + " countdown(s) (" + runningCount + " running).");

        // Reminders and the event hub
        com.skyblockexp.ezcountdown.reminder.ReminderService reminders = new com.skyblockexp.ezcountdown.reminder.ReminderService(
                new File(plugin.getDataFolder(), "reminders.yml"), messageManager,
                countdownManager::getTimeFormatConfig, plugin.getLogger());
        reminders.configure(plugin.getConfig().getConfigurationSection("reminders"));
        Bukkit.getPluginManager().registerEvents(reminders, plugin);
        registry.setReminders(reminders);
        com.skyblockexp.ezcountdown.hub.LiveEvents liveEvents = new com.skyblockexp.ezcountdown.hub.LiveEvents(
                registry, new File(plugin.getDataFolder(), "events.yml"));
        Bukkit.getPluginManager().registerEvents(liveEvents, plugin);
        registry.setLiveEvents(liveEvents);
        com.skyblockexp.ezcountdown.hub.HubService hub = new com.skyblockexp.ezcountdown.hub.HubService(registry, liveEvents);
        registry.setHub(hub);
        displayManager.setOnDialogShown(hub::release);
        scheduler.runTaskTimer(() -> {
            liveEvents.checkArrivals();
            hub.tick();
        }, 20L, 20L);

        try {
            Class.forName("io.papermc.paper.event.player.PlayerCustomClickEvent");
            Bukkit.getPluginManager().registerEvents(
                    new com.skyblockexp.ezcountdown.display.dialog.DialogListener(registry), plugin);
        } catch (ClassNotFoundException ignored) {
            // no dialog API on this server, so there are no dialogs to close
        }

        // GUI and input handlers
        ChatInputListener chatInput = new ChatInputListener(plugin, scheduler);
        // register chat input listener
        Bukkit.getPluginManager().registerEvents(chatInput, plugin);

        // Create GuiManager with shared chat input handler
        GuiManager guiManager = new GuiManager(countdownManager, messageManager, registry, chatInput);

        GuiClickListener guiListener = new GuiClickListener(guiManager.mainGui(), guiManager.editorMenu(), guiManager.displayEditor(), guiManager.commandsEditor(), chatInput, countdownManager, messageManager, registry);
        Bukkit.getPluginManager().registerEvents(guiListener, plugin);

        // register gui manager into registry
        registry.setGuiManager(guiManager);

        // Command registration - provide registry so command uses shared components
        var command = plugin.getCommand("countdown");
        if (command != null) {
            Runnable reloadAction = () -> {
                // stop ticking and clear existing displays to avoid duplicate visuals
                try {
                    if (registry.countdowns() != null) registry.countdowns().shutdown();
                } catch (Exception ex) {
                    plugin.getLogger().log(java.util.logging.Level.WARNING, "Error while shutting down countdowns before reload", ex);
                }

                try {
                    plugin.reloadConfig();
                } catch (Exception ex) {
                    plugin.getLogger().log(java.util.logging.Level.WARNING, "Failed to reload plugin config", ex);
                }

                try {
                    configService.messages().reload();
                } catch (Exception ex) {
                    plugin.getLogger().log(java.util.logging.Level.WARNING, "Failed to reload messages.yml", ex);
                }

                try {
                    CountdownDefaults newDefaults = configService.loadDefaults();
                    CountdownPermissions newPerms = configService.loadPermissions();
                    // update registry
                    registry.setDefaults(newDefaults);
                    registry.setPermissions(newPerms);
                    // update storage defaults if applicable
                    if (storage instanceof YamlCountdownStorage yamlStorage) {
                        yamlStorage.setDefaults(newDefaults);
                    }
                } catch (Exception ex) {
                    plugin.getLogger().log(java.util.logging.Level.WARNING, "Failed to reload defaults or permissions", ex);
                }

                try {
                    reminders.configure(plugin.getConfig().getConfigurationSection("reminders"));
                } catch (Exception ex) {
                    plugin.getLogger().log(java.util.logging.Level.WARNING, "Failed to reload reminder settings", ex);
                }

                try {
                    registry.setDebug(configService.loadDebug());
                    displayManager.setDebug(registry.debug());
                } catch (Exception ex) {
                    plugin.getLogger().log(java.util.logging.Level.WARNING, "Failed to reload debug flag", ex);
                }

                try {
                    // refresh display manager configuration (clears handlers)
                    displayManager.reload(configService);
                } catch (Exception ex) {
                    plugin.getLogger().log(java.util.logging.Level.WARNING, "Failed to reload display manager", ex);
                }

                try {
                    registry.countdowns().setTimeFormatConfig(configService.loadTimeFormatConfig());
                } catch (Exception ex) {
                    plugin.getLogger().log(java.util.logging.Level.WARNING, "Failed to reload time format config", ex);
                }

                try {
                    plugin.getLogger().info("Reloading countdowns from " + new File(plugin.getDataFolder(), "countdowns.yml").getAbsolutePath());
                    registry.countdowns().load();
                    // Initialize in-memory handlers for countdowns that were saved as running
                    try { registry.countdowns().resumeRunningCountdowns(); } catch (Exception ex) { plugin.getLogger().log(java.util.logging.Level.WARNING, "Failed to resume running countdowns after reload", ex); }
                    plugin.getLogger().info("Countdowns reloaded: " + registry.countdowns().getCountdownCount());
                } catch (Exception ex) {
                    plugin.getLogger().log(java.util.logging.Level.SEVERE, "Failed to reload countdowns from storage", ex);
                }

                // close any open GUI inventories so editors reflect reloaded countdown data
                try { if (registry.gui() != null) registry.gui().closeAllOpenInventories(); } catch (Exception ex) { plugin.getLogger().log(java.util.logging.Level.WARNING, "Failed to close GUIs after reload", ex); }
            };
            // instantiate subcommand implementations (scaffolding)
            java.util.Map<String, com.skyblockexp.ezcountdown.command.subcommand.Subcommand> subs = new java.util.HashMap<>();
            subs.put("create", new com.skyblockexp.ezcountdown.command.subcommand.CreateSubcommand(registry));
            subs.put("preset", new com.skyblockexp.ezcountdown.command.subcommand.PresetSubcommand(registry));
            subs.put("start", new com.skyblockexp.ezcountdown.command.subcommand.StartSubcommand(registry));
            subs.put("stop", new com.skyblockexp.ezcountdown.command.subcommand.StopSubcommand(registry));
            subs.put("delete", new com.skyblockexp.ezcountdown.command.subcommand.DeleteSubcommand(registry));
            subs.put("gui", new com.skyblockexp.ezcountdown.command.subcommand.GuiSubcommand(registry));
            subs.put("list", new com.skyblockexp.ezcountdown.command.subcommand.ListSubcommand(registry));
            subs.put("info", new com.skyblockexp.ezcountdown.command.subcommand.InfoSubcommand(registry));
            subs.put("reload", new com.skyblockexp.ezcountdown.command.subcommand.ReloadSubcommand(registry, reloadAction));
            subs.put("location", new com.skyblockexp.ezcountdown.command.subcommand.LocationSubcommand(registry));

            subs.put("events", new com.skyblockexp.ezcountdown.command.subcommand.EventsSubcommand(registry));
            subs.put("eventlocation", new com.skyblockexp.ezcountdown.command.subcommand.EventLocationSubcommand(registry));
            subs.put("remind", new com.skyblockexp.ezcountdown.command.subcommand.RemindSubcommand(registry));

            CountdownCommand executor = new CountdownCommand(registry, java.util.Map.copyOf(subs), reloadAction);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }

        // Discord config already loaded and provided to CountdownManager

        // Register PlaceholderAPI expansion if available and store on plugin
        var expansion = PlaceholderIntegration.registerIfPresent(registry);
        if (expansion != null) registry.setPlaceholderExpansion(expansion);

        // Create and register public API for other plugins to discover
        try {
            com.skyblockexp.ezcountdown.api.EzCountdownApi api = new com.skyblockexp.ezcountdown.api.EzCountdownApiImpl(registry);
            registry.setApi(api);
            Bukkit.getServicesManager().register(com.skyblockexp.ezcountdown.api.EzCountdownApi.class, api, plugin, ServicePriority.Normal);
            plugin.getLogger().info("EzCountdown API registered with ServicesManager.");
        } catch (Throwable t) {
            plugin.getLogger().warning("Failed to register EzCountdown API: " + t.getMessage());
        }

        // Initialize metrics
        try {
            Metrics metrics = new Metrics(plugin, 28545);
            metrics.addCustomChart(new SingleLineChart("countdown_total_count",
                    () -> registry == null || registry.countdowns() == null ? 0 : registry.countdowns().getCountdownCount()));
            metrics.addCustomChart(new SingleLineChart("countdown_executed",
                    () -> registry == null || registry.countdowns() == null ? 0 : registry.countdowns().drainExecutedCount()));
        } catch (Exception ex) {
            plugin.getLogger().warning("Failed to start bStats metrics: " + ex.getMessage());
        }

        // Run update checker
        try {
            new SpigotIntegration(registry, 131146).checkForUpdates((currentVersion, newVersion, link) -> {
                if (isNewerVersion(currentVersion, newVersion)) {
                    String template = registry == null ? null : registry.messages().raw("update-message");
                    if (template == null || template.isEmpty()) {
                        template = "&6Update available! %link% (Current: %current_version%, New: %new_version%)";
                    }
                    String message = template.replace("%link%", link)
                            .replace("%current_version%", currentVersion)
                            .replace("%new_version%", newVersion);
                    plugin.getServer().getConsoleSender().sendMessage(message);
                }
            });
        } catch (Exception ex) {
            plugin.getLogger().warning("Failed to start update checker: " + ex.getMessage());
        }

        plugin.reloadConfig();

        // Startup summary
        StringBuilder displaySb = new StringBuilder();
        for (DisplayType dt : defaults.displayTypes()) {
            if (displaySb.length() > 0) displaySb.append(", ");
            displaySb.append(dt.name());
        }
        String displayStr = displaySb.length() > 0 ? displaySb.toString() : "none";
        StringBuilder integrationsSb = new StringBuilder();
        if (expansion != null) integrationsSb.append("PlaceholderAPI");
        long enabledWebhooks = discordWebhookConfig.getWebhooks().stream().filter(w -> w.enabled).count();
        if (enabledWebhooks > 0) {
            if (integrationsSb.length() > 0) integrationsSb.append(", ");
            integrationsSb.append("Discord (").append(enabledWebhooks)
                    .append(enabledWebhooks == 1 ? " webhook)" : " webhooks)");
        }
        plugin.getLogger().info("Displays: [" + displayStr + "] | Timezone: " + defaults.zoneId().getId()
                + " | Integrations: " + (integrationsSb.length() > 0 ? integrationsSb : "none"));

        return registry;
    }

    private static boolean isNewerVersion(String current, String latest) {
        String[] c = current.split("\\.");
        String[] l = latest.split("\\.");
        int len = Math.max(c.length, l.length);
        for (int i = 0; i < len; i++) {
            int cv = i < c.length ? parseIntSafe(c[i]) : 0;
            int lv = i < l.length ? parseIntSafe(l[i]) : 0;
            if (lv > cv) return true;
            if (lv < cv) return false;
        }
        return false;
    }

    private static int parseIntSafe(String s) {
        try { return Integer.parseInt(s.replaceAll("[^0-9]", "")); } catch (Exception e) { return 0; }
    }

    private static void ensureResource(EzCountdownPlugin plugin, String name) {
        File f = new File(plugin.getDataFolder(), name);
        if (!f.exists()) plugin.saveResource(name, false);
    }

    private static CountdownDefaults loadDefaults(EzCountdownPlugin plugin, MessageManager messageManager, FileConfiguration config) {
        List<String> displayEntries = config.getStringList("defaults.display-types");
        EnumSet<DisplayType> displayTypes = EnumSet.noneOf(DisplayType.class);
        for (String entry : displayEntries) {
            try { displayTypes.add(DisplayType.valueOf(entry.toUpperCase(Locale.ROOT))); } catch (IllegalArgumentException ex) { plugin.getLogger().warning("Unknown display type: " + entry); }
        }
        if (displayTypes.isEmpty()) displayTypes.add(DisplayType.ACTION_BAR);
        int updateInterval = config.getInt("defaults.update-interval", 1);
        String visibility = config.getString("defaults.visibility", "all"); if ("all".equalsIgnoreCase(visibility)) visibility = null;
        String formatMessage = messageManager.raw("defaults.format");
        String startMessage = messageManager.raw("defaults.start");
        String endMessage = messageManager.raw("defaults.end");
        boolean startOnCreate = config.getBoolean("defaults.start-on-create", true);
        ZoneId zone = ZoneId.of(config.getString("defaults.zone", ZoneId.systemDefault().getId()));
        return new CountdownDefaults(displayTypes, updateInterval, visibility, formatMessage, startMessage, endMessage, startOnCreate, zone);
    }

    private static CountdownPermissions loadPermissions(FileConfiguration config) {
        String base = config.getString("permissions.base", "ezcountdown.use");
        String create = config.getString("permissions.create", "ezcountdown.admin");
        String start = config.getString("permissions.start", "ezcountdown.admin");
        String stop = config.getString("permissions.stop", "ezcountdown.admin");
        String delete = config.getString("permissions.delete", "ezcountdown.admin");
        String list = config.getString("permissions.list", "ezcountdown.use");
        String info = config.getString("permissions.info", "ezcountdown.use");
        String reload = config.getString("permissions.reload", "ezcountdown.admin");
        return new CountdownPermissions(base, create, start, stop, delete, list, info, reload);
    }

    private static LocationPermissions loadLocationPermissions(FileConfiguration config) {
        String base = config.getString("permissions.location.base", "ezcountdown.location");
        String add = config.getString("permissions.location.add", "ezcountdown.location.add");
        String delete = config.getString("permissions.location.delete", "ezcountdown.location.delete");
        return new LocationPermissions(base, add, delete);
    }
}
