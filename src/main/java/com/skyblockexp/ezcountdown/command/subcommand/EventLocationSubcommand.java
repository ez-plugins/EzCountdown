package com.skyblockexp.ezcountdown.command.subcommand;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.bootstrap.Registry;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

/** {@code /countdown eventlocation set|clear <name>}: where players join an event. */
public final class EventLocationSubcommand implements Subcommand {
    private final Registry registry;

    public EventLocationSubcommand(Registry registry) {
        this.registry = registry;
    }

    @Override
    public String name() { return "eventlocation"; }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(registry.messages().message("hub.only-players"));
            return;
        }
        if (!registry.hub().mayAdminister(player)) {
            sender.sendMessage(registry.messages().message("hub.no-permission"));
            return;
        }
        String action = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
        if (args.length < 3 || !(action.equals("set") || action.equals("clear"))) {
            sender.sendMessage(registry.messages().message("commands.eventlocation.usage"));
            return;
        }
        sender.sendMessage(action.equals("set")
                ? registry.hub().setLocation(args[2], player.getLocation())
                : registry.hub().clearLocation(args[2]));
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 2) return List.of("set", "clear").stream().filter(a -> a.startsWith(args[1])).toList();
        if (args.length != 3) return List.of();
        return registry.countdowns().getCountdowns().stream()
                .filter(c -> !c.isEphemeral())
                .map(Countdown::getName)
                .filter(n -> n.toLowerCase(Locale.ROOT).startsWith(args[2].toLowerCase(Locale.ROOT)))
                .sorted()
                .toList();
    }
}
