package com.skyblockexp.ezcountdown.command.subcommand;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.api.model.CountdownType;
import com.skyblockexp.ezcountdown.bootstrap.Registry;
import com.skyblockexp.ezcountdown.manager.MessageManager;
import com.skyblockexp.ezcountdown.storage.YamlCountdownStorage;
import com.skyblockexp.ezcountdown.util.DurationParser;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** {@code /countdown preset <preset> [name] [duration]}: create a countdown from presets.yml. */
public final class PresetSubcommand implements Subcommand {
    private static final String FILE = "presets.yml";

    private final Registry registry;

    public PresetSubcommand(Registry registry) {
        this.registry = registry;
    }

    @Override
    public String name() { return "preset"; }

    @Override
    public void execute(CommandSender sender, String[] args) {
        MessageManager messages = registry.messages();
        if (!mayCreate(sender)) {
            sender.sendMessage(messages.message("commands.create.no-permission"));
            return;
        }
        ConfigurationSection presets = loadPresets();
        if (args.length < 2) {
            list(sender, presets);
            return;
        }
        String id = args[1].toLowerCase(Locale.ROOT);
        ConfigurationSection preset = presets == null ? null : presets.getConfigurationSection(id);
        if (preset == null) {
            sender.sendMessage(messages.message("commands.preset.unknown", Map.of("preset", args[1])));
            list(sender, presets);
            return;
        }

        String name = args.length > 2 ? args[2] : id;
        String duration = args.length > 3 ? args[3] : null;
        // "/countdown preset drop_party 30m" means a duration, not a countdown called "30m".
        if (args.length == 3 && args[2].matches("(?i)(\\d+[smhd])+")) {
            name = id;
            duration = args[2];
        }

        Countdown countdown;
        try {
            countdown = ((YamlCountdownStorage) registry.storage()).parse(name, preset);
            if (countdown.getType() != CountdownType.DURATION && countdown.getType() != CountdownType.MANUAL) {
                throw new IllegalArgumentException("Presets must be of type DURATION or MANUAL.");
            }
            if (duration != null) countdown.setDurationSeconds(DurationParser.parseToSeconds(duration));
            if (countdown.getDurationSeconds() <= 0) throw new IllegalArgumentException("Duration must be above zero.");
        } catch (IllegalArgumentException ex) {
            sender.sendMessage(messages.message("commands.preset.invalid", Map.of("preset", id, "reason", ex.getMessage())));
            return;
        }
        boolean startNow = countdown.getType() == CountdownType.DURATION && registry.defaults().startOnCreate()
                && countdown.getScope() == com.skyblockexp.ezcountdown.api.model.CountdownScope.GLOBAL;
        countdown.setRunning(startNow);
        countdown.setTargetInstant(null);

        if (!registry.countdowns().createCountdown(countdown)) {
            sender.sendMessage(messages.message("commands.create.exists", Map.of("name", name)));
            return;
        }
        registry.countdowns().save();
        sender.sendMessage(messages.message(startNow ? "commands.preset.started" : "commands.preset.ready",
                Map.of("name", name)));
    }

    private void list(CommandSender sender, ConfigurationSection presets) {
        MessageManager messages = registry.messages();
        if (presets == null || presets.getKeys(false).isEmpty()) {
            sender.sendMessage(messages.message("commands.preset.none"));
            return;
        }
        sender.sendMessage(messages.message("commands.preset.header"));
        for (String id : presets.getKeys(false)) {
            sender.sendMessage(messages.message("commands.preset.entry",
                    Map.of("preset", id, "description", presets.getString(id + ".preset-description", ""))));
        }
    }

    /** Read on every use, so edits apply without a reload. */
    private ConfigurationSection loadPresets() {
        File file = new File(registry.plugin().getDataFolder(), FILE);
        if (!file.exists()) registry.plugin().saveResource(FILE, false);
        return YamlConfiguration.loadConfiguration(file).getConfigurationSection("presets");
    }

    private boolean mayCreate(CommandSender sender) {
        String permission = registry.permissions().create();
        return permission == null || permission.isBlank() || sender.hasPermission(permission);
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length != 2 || !mayCreate(sender)) return List.of();
        ConfigurationSection presets = loadPresets();
        if (presets == null) return List.of();
        return presets.getKeys(false).stream()
                .filter(id -> id.startsWith(args[1].toLowerCase(Locale.ROOT)))
                .sorted()
                .toList();
    }
}
