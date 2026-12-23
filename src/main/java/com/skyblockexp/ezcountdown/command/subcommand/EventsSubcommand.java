package com.skyblockexp.ezcountdown.command.subcommand;

import com.skyblockexp.ezcountdown.bootstrap.Registry;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** {@code /countdown events}: opens the event hub. */
public final class EventsSubcommand implements Subcommand {
    private final Registry registry;

    public EventsSubcommand(Registry registry) {
        this.registry = registry;
    }

    @Override
    public String name() { return "events"; }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(registry.messages().message("hub.only-players"));
            return;
        }
        // Further arguments are what the clickable chat lines and the menu data pack run.
        String command = args.length > 1 ? String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)) : "list";
        registry.hub().perform(player, command);
    }
}
