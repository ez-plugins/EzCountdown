package com.skyblockexp.ezcountdown.bootstrap;

import com.skyblockexp.ezcountdown.EzCountdownPlugin;
import com.skyblockexp.ezcountdown.manager.DisplayManager;
import com.skyblockexp.ezcountdown.manager.CountdownManager;
import com.skyblockexp.ezcountdown.manager.CountdownDefaults;
import com.skyblockexp.ezcountdown.manager.MessageManager;
import com.skyblockexp.ezcountdown.storage.CountdownStorage;
import com.skyblockexp.ezcountdown.gui.GuiManager;
import com.skyblockexp.ezcountdown.command.CountdownPermissions;
import com.skyblockexp.ezcountdown.manager.LocationManager;
import com.skyblockexp.ezcountdown.command.LocationPermissions;
import org.bukkit.plugin.PluginManager;
import com.skyblockexp.ezcountdown.api.EzCountdownApi;
import com.skyblockexp.ezcountdown.type.CountdownTypeHandler;
import com.skyblockexp.ezcountdown.api.model.CountdownType;
import com.skyblockexp.ezcountdown.compat.scheduler.SchedulerAdapter;
import com.skyblockexp.ezcountdown.integration.placeholder.EzCountdownPlaceholderExpansion;
import java.util.Map;
import java.util.EnumMap;

public final class Registry {
    private final EzCountdownPlugin plugin;
    private final MessageManager messageManager;
    private CountdownDefaults defaults;
    private CountdownPermissions permissions;
    private final DisplayManager displayManager;
    private final CountdownStorage storage;
    private final LocationManager locationManager;
    private final LocationPermissions locationPermissions;
    private CountdownManager countdownManager;
    private GuiManager guiManager;
    private EzCountdownPlaceholderExpansion placeholderExpansion;
    private EzCountdownApi api;
    private com.skyblockexp.ezcountdown.reminder.ReminderService reminders;
    private com.skyblockexp.ezcountdown.hub.HubService hub;
    private final SchedulerAdapter scheduler;
    private final Map<CountdownType, CountdownTypeHandler> handlers = new EnumMap<>(CountdownType.class);
    private volatile boolean debug = false;

    public Registry(EzCountdownPlugin plugin, MessageManager messageManager, CountdownDefaults defaults, CountdownPermissions permissions, DisplayManager displayManager, CountdownStorage storage, LocationManager locationManager, LocationPermissions locationPermissions, CountdownManager countdownManager, GuiManager guiManager, SchedulerAdapter scheduler) {
        this.plugin = plugin;
        this.messageManager = messageManager;
        this.defaults = defaults;
        this.permissions = permissions;
        this.displayManager = displayManager;
        this.storage = storage;
        this.locationManager = locationManager;
        this.locationPermissions = locationPermissions;
        this.countdownManager = countdownManager;
        this.guiManager = guiManager;
        this.scheduler = scheduler;
    }

    public void setDefaults(CountdownDefaults defaults) {
        this.defaults = defaults;
    }

    public void setPermissions(CountdownPermissions permissions) {
        this.permissions = permissions;
    }

    public void setCountdownManager(CountdownManager countdownManager) {
        this.countdownManager = countdownManager;
    }

    public void setPlaceholderExpansion(EzCountdownPlaceholderExpansion expansion) {
        this.placeholderExpansion = expansion;
    }

    public void setReminders(com.skyblockexp.ezcountdown.reminder.ReminderService reminders) { this.reminders = reminders; }
    public com.skyblockexp.ezcountdown.reminder.ReminderService reminders() { return reminders; }
    private com.skyblockexp.ezcountdown.hub.LiveEvents liveEvents;
    public void setLiveEvents(com.skyblockexp.ezcountdown.hub.LiveEvents liveEvents) { this.liveEvents = liveEvents; }
    public com.skyblockexp.ezcountdown.hub.LiveEvents liveEvents() { return liveEvents; }
    public void setHub(com.skyblockexp.ezcountdown.hub.HubService hub) { this.hub = hub; }
    public com.skyblockexp.ezcountdown.hub.HubService hub() { return hub; }

    public void setApi(EzCountdownApi api) { this.api = api; }
    public EzCountdownApi api() { return api; }

    public void setGuiManager(GuiManager guiManager) {
        this.guiManager = guiManager;
    }

    public void registerHandler(CountdownTypeHandler handler) {
        if (handler == null) return;
        handlers.put(handler.getType(), handler);
    }

    public CountdownTypeHandler getHandler(CountdownType type) {
        return handlers.get(type);
    }

    public java.util.Map<CountdownType, CountdownTypeHandler> handlersMap() {
        return java.util.Map.copyOf(handlers);
    }

    public EzCountdownPlugin plugin() { return plugin; }
    public MessageManager messages() { return messageManager; }
    public CountdownDefaults defaults() { return defaults; }
    public CountdownPermissions permissions() { return permissions; }
    public DisplayManager display() { return displayManager; }
    public CountdownStorage storage() { return storage; }
    public LocationManager locations() { return locationManager; }
    public LocationPermissions locationPermissions() { return locationPermissions; }
    public CountdownManager countdowns() { return countdownManager; }
    public boolean debug() { return debug; }
    public void setDebug(boolean debug) { this.debug = debug; }

    public GuiManager gui() { return guiManager; }

    public SchedulerAdapter scheduler() { return scheduler; }

    public PluginManager pluginManager() { return plugin.getServer().getPluginManager(); }

    public void shutdown() {
        if (countdownManager != null) countdownManager.shutdown();
        if (placeholderExpansion != null) {
            try { placeholderExpansion.unregister(); } catch (Throwable ignored) {}
            placeholderExpansion = null;
        }
        if (api != null) {
            try { plugin.getServer().getServicesManager().unregister(EzCountdownApi.class, api); } catch (Exception ignored) {}
            api = null;
        }
        if (plugin != null) {
            try { plugin.getLogger().info("Registry shutdown complete."); } catch (Exception ignored) {}
        }
    }
}
