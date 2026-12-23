package com.skyblockexp.ezcountdown.command.subcommand;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.bootstrap.Registry;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** {@code /countdown remind <name> [always]}: toggles a reminder without opening the hub. */
public final class RemindSubcommand implements Subcommand {
    private final Registry registry;

    public RemindSubcommand(Registry registry) {
        this.registry = registry;
    }

    @Override
    public String name() { return "remind"; }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(registry.messages().message("hub.only-players"));
            return;
        }
        if (!registry.hub().mayOpen(player)) {
            sender.sendMessage(registry.messages().message("hub.no-permission"));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(registry.messages().message("commands.remind.usage"));
            return;
        }
        boolean always = args.length > 2 && args[2].equalsIgnoreCase("always");
        sender.sendMessage(always ? registry.hub().toggleAlways(player, args[1])
                : registry.hub().toggleReminder(player, args[1]));
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length != 2 || !(sender instanceof Player player)) return List.of();
        return registry.countdowns().getCountdowns().stream()
                .filter(c -> c.isRunning() && !c.isEphemeral() && c.isVisibleTo(player))
                .map(Countdown::getName)
                .filter(n -> n.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT)))
                .sorted()
                .toList();
    }
}
