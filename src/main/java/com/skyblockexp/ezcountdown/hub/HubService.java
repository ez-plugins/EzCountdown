package com.skyblockexp.ezcountdown.hub;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.bootstrap.Registry;
import com.skyblockexp.ezcountdown.display.DisplayType;
import com.skyblockexp.ezcountdown.manager.CountdownManager;
import com.skyblockexp.ezcountdown.util.TimeFormat;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** The hub's data, screens and actions, shared by the dialog and chat views. */
public final class HubService {

    private final Registry registry;
    private final LiveEvents live;
    private final ClickKeys keys;
    private final HubView chat;
    private final HubView dialog;

    /** Players with a hub dialog open: the screen they are on, redrawn when {@code hub.live} is set. */
    private final Map<UUID, Open> open = new HashMap<>();

    private record Open(String command, HubScreen screen) {}

    public HubService(Registry registry, LiveEvents live) {
        this.registry = registry;
        this.live = live;
        this.keys = new ClickKeys(() -> text("hub.button.close", Map.of()));
        this.chat = new HubChat(registry, this);
        this.dialog = createDialogView();
    }

    private HubView createDialogView() {
        try {
            Class.forName("io.papermc.paper.dialog.Dialog");
            Class.forName("io.papermc.paper.registry.data.dialog.action.DialogAction");
            return new HubDialog(registry, keys);
        } catch (ClassNotFoundException | LinkageError e) {
            return null;
        }
    }

    public HubSettings settings() {
        return HubSettings.from(registry.plugin().getConfig().getConfigurationSection("hub"));
    }

    private HubView view() {
        return dialog == null || "chat".equals(settings().style()) ? chat : dialog;
    }

    public boolean mayOpen(Player player) {
        return allowed(player, "permissions.events", registry.permissions().base());
    }

    public boolean mayAdminister(Player player) {
        return allowed(player, "permissions.events-admin", "ezcountdown.admin");
    }

    private boolean allowed(Player player, String path, String fallback) {
        String permission = registry.plugin().getConfig().getString(path, fallback);
        return permission == null || permission.isBlank() || player.hasPermission(permission);
    }

    public void open(Player player) {
        show(player, "list");
    }

    private void show(Player player, String command) {
        HubScreen screen = screen(player, command);
        HubView view = view();
        if (view == dialog) {
            // This replaces any countdown dialog, so that countdown ending must not close the hub.
            registry.display().releaseDialog(player.getUniqueId());
            open.put(player.getUniqueId(), new Open(command, screen));
        }
        view.show(player, screen);
    }

    /** Something else took over the player's screen: stop redrawing the hub. */
    public void release(UUID player) {
        open.remove(player);
    }

    /** Redraws open dialogs whose text changed. Called once a second. */
    public void tick() {
        if (open.isEmpty()) return;
        boolean ticking = settings().live();
        for (UUID uid : List.copyOf(open.keySet())) {
            Player player = Bukkit.getPlayer(uid);
            if (player == null) {
                open.remove(uid);
                continue;
            }
            if (!ticking) continue;
            Open current = open.get(uid);
            HubScreen screen = screen(player, current.command());
            if (screen.equals(current.screen())) continue;
            open.put(uid, new Open(current.command(), screen));
            dialog.show(player, screen);
        }
    }

    /** Runs the command behind a clicked dialog button. */
    public void click(Player player, String path) {
        keys.command(path).ifPresent(command -> perform(player, command));
    }

    /** Runs {@code list}, {@code show <id>}, {@code join <id>} and the other hub commands. */
    public void perform(Player player, String command) {
        String[] parts = command.trim().split(" ", 2);
        String verb = parts[0].toLowerCase(Locale.ROOT);
        String name = parts.length > 1 ? parts[1] : "";

        if (verb.equals("close")) {
            open.remove(player.getUniqueId());
            player.closeDialog();
            return;
        }
        if (verb.equals("noop")) return;
        if (!mayOpen(player)) {
            player.sendMessage(text("hub.no-permission", Map.of()));
            return;
        }

        String feedback = null;
        switch (verb) {
            case "list" -> {
                show(player, "list");
                return;
            }
            case "show", "refresh" -> {
                show(player, name.isEmpty() ? "list" : "show " + name);
                return;
            }
            case "remind" -> feedback = toggleReminder(player, name);
            case "always" -> feedback = toggleAlways(player, name);
            case "start" -> feedback = start(player, name);
            case "stop" -> feedback = stop(player, name);
            case "join" -> {
                if (join(player, name)) {
                    open.remove(player.getUniqueId());
                    view().close(player);
                    // closeDialog returns to the screen underneath (the pause menu, when the hub was
                    // opened from there); closing the "inventory" drops the player back into the game.
                    player.closeInventory();
                    return;
                }
                feedback = text("hub.gone", Map.of("name", label(name)));
            }
            case "setloc" -> feedback = mayAdminister(player)
                    ? setLocation(name, player.getLocation()) : text("hub.no-permission", Map.of());
            case "clearloc" -> feedback = mayAdminister(player)
                    ? clearLocation(name) : text("hub.no-permission", Map.of());
            default -> {
                show(player, "list");
                return;
            }
        }
        if (feedback != null) player.sendMessage(feedback);
        // A started DIALOG countdown puts up its own dialog on the next tick; reopening the hub
        // first would only flash it for that one tick.
        if (verb.equals("start") && opensOwnDialog(player, name)) {
            open.remove(player.getUniqueId());
            return;
        }
        show(player, "show " + name);
    }

    private boolean opensOwnDialog(Player player, String name) {
        return registry.countdowns().getPlayerSession(name, player.getUniqueId())
                .map(session -> session.getDisplayTypes().contains(DisplayType.DIALOG))
                .orElse(false);
    }

    private HubScreen screen(Player player, String command) {
        if (command.startsWith("show ")) {
            Optional<HubEntry> entry = find(player, command.substring(5));
            if (entry.isPresent()) return detailScreen(player, entry.get());
        }
        return listScreen(player);
    }

    HubScreen listScreen(Player player) {
        HubSettings settings = settings();
        List<HubEntry> entries = entries(player);
        List<HubScreen.Button> buttons = new ArrayList<>();
        String group = null;
        for (HubEntry entry : entries) {
            if (settings.groupByDay()) {
                String next = group(entry, settings, Instant.now());
                if (!next.equals(group)) {
                    group = next;
                    buttons.add(new HubScreen.Button(text("hub.group." + group, Map.of()), null));
                }
            }
            buttons.add(new HubScreen.Button(row(entry), "show " + entry.name()));
        }
        if (settings.refreshButton() && !settings.live()) {
            buttons.add(new HubScreen.Button(text("hub.button.refresh", Map.of()), "refresh"));
        }
        List<String> body = new ArrayList<>();
        if (entries.isEmpty()) body.add(text("hub.empty", Map.of()));
        else if (!settings.live() && view() == dialog) body.add(text("hub.snapshot", Map.of()));
        body.removeIf(String::isEmpty);
        return new HubScreen(text("hub.title", Map.of()), body, buttons);
    }

    private String group(HubEntry entry, HubSettings settings, Instant now) {
        if (entry.kind() == HubEntry.Kind.LIVE) return "now";
        if (entry.kind() == HubEntry.Kind.PERSONAL_RUNNING || entry.kind() == HubEntry.Kind.PERSONAL_IDLE) {
            return "personal";
        }
        ZoneId zone = zone(entry.name());
        LocalDate day = entry.startsAt().atZone(zone).toLocalDate();
        LocalDate today = now.atZone(zone).toLocalDate();
        if (!day.isAfter(today)) return "today";
        return day.isBefore(today.plusDays(settings.soonDays())) ? "soon" : "later";
    }

    private HubScreen detailScreen(Player player, HubEntry entry) {
        HubSettings settings = settings();
        String name = entry.name();
        Countdown countdown = registry.countdowns().getCountdown(name).orElse(null);
        List<String> body = new ArrayList<>();
        body.add(row(entry));
        Location location = null;
        if (countdown != null) {
            countdown.getEventSettings().description().forEach(line -> body.add(format(line)));
            location = live.location(countdown);
        }
        if (settings.showStartTime() && entry.startsAt() != null) {
            body.add(text("hub.detail.starts", Map.of("date", date(entry, settings))));
        }
        if (location != null) {
            body.add(text("hub.detail.location", Map.of("world", location.getWorld().getName(),
                    "x", String.valueOf(location.getBlockX()), "y", String.valueOf(location.getBlockY()),
                    "z", String.valueOf(location.getBlockZ()))));
        }
        if (entry.canRemind()) {
            body.add(text("hub.detail.waiting", Map.of("count", String.valueOf(entry.waiting()))));
        }
        body.removeIf(String::isEmpty);

        List<HubScreen.Button> buttons = new ArrayList<>();
        if (entry.kind() == HubEntry.Kind.LIVE && location != null && settings.joinEnabled() && settings.joinButton()) {
            buttons.add(button("hub.button.join", "join " + name));
        }
        if (entry.canRemind() && settings.remindButton()) {
            buttons.add(button(entry.reminded() ? "hub.button.unremind" : "hub.button.remind", "remind " + name));
        }
        if (entry.canRemind() && settings.alwaysButton() && registry.reminders().isAlwaysAllowed()) {
            buttons.add(button(entry.always() ? "hub.button.unalways" : "hub.button.always", "always " + name));
        }
        if (entry.canStart()) buttons.add(button("hub.button.start", "start " + name));
        if (entry.canStop()) buttons.add(button("hub.button.stop", "stop " + name));
        boolean shared = entry.kind() != HubEntry.Kind.PERSONAL_IDLE && entry.kind() != HubEntry.Kind.PERSONAL_RUNNING;
        if (shared && settings.setLocationButton() && mayAdminister(player)) {
            buttons.add(button("hub.button.set-location", "setloc " + name));
            if (countdown != null && countdown.getEventSettings().location() != null) {
                buttons.add(button("hub.button.clear-location", "clearloc " + name));
            }
        }
        if (settings.refreshButton() && !settings.live()) buttons.add(button("hub.button.refresh", "refresh " + name));
        buttons.add(button("hub.button.back", "list"));
        return new HubScreen(format(entry.displayName()), body, buttons);
    }

    private HubScreen.Button button(String key, String command) {
        return new HubScreen.Button(text(key, Map.of()), command);
    }

    private ZoneId zone(String name) {
        return registry.countdowns().getCountdown(name).map(Countdown::getZoneId).orElse(ZoneId.systemDefault());
    }

    private String date(HubEntry entry, HubSettings settings) {
        DateTimeFormatter formatter;
        try {
            formatter = DateTimeFormatter.ofPattern(settings.dateFormat(), Locale.ENGLISH);
        } catch (IllegalArgumentException ex) {
            formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm z", Locale.ENGLISH);
        }
        return formatter.format(entry.startsAt().atZone(zone(entry.name())));
    }

    public List<HubEntry> entries(Player player) {
        return new HubModel(registry.countdowns(), registry.reminders(), live, settings().showScheduled())
                .entries(player, registry.permissions().start(), registry.permissions().stop(), Instant.now());
    }

    public Optional<HubEntry> find(Player player, String name) {
        return entries(player).stream().filter(e -> e.name().equalsIgnoreCase(name)).findFirst();
    }

    public String text(String key, Map<String, String> placeholders) {
        return registry.messages().message(key, placeholders);
    }

    /** A configured text with its colour codes applied, as in messages. */
    public String format(String input) {
        return registry.messages().formatWithPrefix(input, Map.of());
    }

    public String time(long seconds) {
        return TimeFormat.format(TimeFormat.toParts(seconds), registry.countdowns().getTimeFormatConfig());
    }

    public String row(HubEntry entry) {
        Map<String, String> ph = Map.of("name", entry.displayName(), "time", time(entry.remainingSeconds()));
        return switch (entry.kind()) {
            case LIVE -> text("hub.row.live", ph);
            case RUNNING -> text("hub.row.running", ph);
            case SCHEDULED -> text("hub.row.scheduled", ph);
            case PERSONAL_RUNNING -> text("hub.row.personal", ph);
            case PERSONAL_IDLE -> text("hub.row.idle", ph);
        };
    }

    private String label(String name) {
        return registry.countdowns().getCountdown(name).map(Countdown::getDisplayName).orElse(name);
    }

    // Actions re-read the entry: the countdown or the player's permissions may have changed
    // since the screen was opened. Each returns the feedback to show, or null.

    public String toggleReminder(Player player, String name) {
        Optional<HubEntry> entry = find(player, name);
        if (entry.isEmpty() || !entry.get().canRemind()) return text("hub.gone", Map.of("name", label(name)));
        boolean on = registry.reminders().toggle(entry.get().name(), player.getUniqueId());
        return text(on ? "reminders.on" : "reminders.off", Map.of("name", entry.get().displayName()));
    }

    public String toggleAlways(Player player, String name) {
        Optional<HubEntry> entry = find(player, name);
        if (entry.isEmpty() || !entry.get().canRemind() || !registry.reminders().isAlwaysAllowed()) {
            return text("hub.gone", Map.of("name", label(name)));
        }
        boolean on = registry.reminders().toggleAlways(entry.get().name(), player.getUniqueId());
        return text(on ? "reminders.always-on" : "reminders.always-off", Map.of("name", entry.get().displayName()));
    }

    public String start(Player player, String name) {
        Optional<HubEntry> entry = find(player, name);
        if (entry.isEmpty() || !entry.get().canStart()) return text("hub.gone", Map.of("name", label(name)));
        var result = registry.countdowns().startForPlayer(entry.get().name(), player);
        Map<String, String> ph = Map.of("name", entry.get().displayName(), "player", player.getName());
        return switch (result) {
            case STARTED -> text("commands.start.success", ph);
            case ALREADY_RUNNING -> text("commands.start.already-player", ph);
            default -> text("hub.gone", ph);
        };
    }

    public String stop(Player player, String name) {
        Optional<HubEntry> entry = find(player, name);
        if (entry.isEmpty() || !entry.get().canStop()) return text("hub.gone", Map.of("name", label(name)));
        var result = registry.countdowns().stopForPlayer(entry.get().name(), player);
        Map<String, String> ph = Map.of("name", entry.get().displayName(), "player", player.getName());
        return result == CountdownManager.PlayerStopResult.STOPPED
                ? text("commands.stop.success", ph)
                : text("hub.gone", ph);
    }

    public boolean join(Player player, String name) {
        Optional<HubEntry> entry = find(player, name);
        if (entry.isEmpty() || entry.get().kind() != HubEntry.Kind.LIVE) return false;
        return registry.countdowns().getCountdown(entry.get().name())
                .map(countdown -> live.join(player, countdown)).orElse(false);
    }

    /** Saves {@code where} as the place players join this event. Callers check {@link #mayAdminister}. */
    public String setLocation(String name, Location where) {
        Countdown countdown = registry.countdowns().getCountdown(name).orElse(null);
        if (countdown == null || countdown.isEphemeral()) return text("hub.gone", Map.of("name", name));
        String location = locationName(countdown);
        registry.locations().setLocation(location, where.clone());
        countdown.setEventSettings(countdown.getEventSettings().withLocation(location));
        registry.countdowns().save();
        return text("hub.location.set", Map.of("name", countdown.getDisplayName()));
    }

    public String clearLocation(String name) {
        Countdown countdown = registry.countdowns().getCountdown(name).orElse(null);
        if (countdown == null) return text("hub.gone", Map.of("name", name));
        // Only delete the location this command made; a hand-picked one may be used elsewhere.
        if (locationName(countdown).equals(countdown.getEventSettings().location())) {
            registry.locations().deleteLocation(locationName(countdown));
        }
        countdown.setEventSettings(countdown.getEventSettings().withLocation(null));
        registry.countdowns().save();
        return text("hub.location.cleared", Map.of("name", countdown.getDisplayName()));
    }

    private static String locationName(Countdown countdown) {
        return "event_" + countdown.getName().toLowerCase(Locale.ROOT);
    }
}
