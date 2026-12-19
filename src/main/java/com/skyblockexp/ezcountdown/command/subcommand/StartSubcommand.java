package com.skyblockexp.ezcountdown.command.subcommand;

import com.skyblockexp.ezcountdown.bootstrap.Registry;
import com.skyblockexp.ezcountdown.manager.CountdownManager;
import com.skyblockexp.ezcountdown.manager.MessageManager;
import org.bukkit.command.CommandSender;

import java.util.Map;
import java.util.Locale;

public final class StartSubcommand implements Subcommand {
    private final Registry registry;

    public StartSubcommand(Registry registry) {
        this.registry = registry;
    }

    @Override
    public String name() { return "start"; }

    @Override
    public void execute(CommandSender sender, String[] args) {
        MessageManager messageManager = registry.messages();
        CountdownManager manager = registry.countdowns();

        if (args.length < 2) {
            sender.sendMessage(messageManager.message("commands.start.usage"));
            return;
        }
        var opt = manager.getCountdown(args[1]);
        boolean admin = hasPermission(sender, registry.permissions().start());
        if (opt.isPresent() && opt.get().getScope() == com.skyblockexp.ezcountdown.api.model.CountdownScope.PLAYER) {
            startPlayerScoped(sender, args, admin);
            return;
        }
        if (!admin) {
            sender.sendMessage(messageManager.message("commands.start.no-permission"));
            return;
        }
        if (opt.isEmpty()) {
            sender.sendMessage(messageManager.message("commands.start.missing", Map.of("name", args[1])));
            return;
        }
        if (opt.get().isRunning()) {
            sender.sendMessage(messageManager.message("commands.start.already", Map.of("name", args[1])));
            return;
        }
        if (manager.startCountdown(args[1])) {
            sender.sendMessage(messageManager.message("commands.start.success", Map.of("name", args[1])));
        } else {
            sender.sendMessage(messageManager.message("commands.start.missing", Map.of("name", args[1])));
        }
    }

    /**
     * {@code /countdown start <name> [player]} for PLAYER-scope countdowns. Players may start
     * their own copy with {@code ezcountdown.player.start}; starting someone else's (or any
     * copy from the console) needs the regular start permission.
     */
    private void startPlayerScoped(CommandSender sender, String[] args, boolean admin) {
        MessageManager messageManager = registry.messages();
        org.bukkit.entity.Player target = PlayerTargets.resolve(sender, args, 2, admin, "ezcountdown.player.start");
        if (target == null) {
            sender.sendMessage(PlayerTargets.failure(messageManager, sender, args, 2, admin, "ezcountdown.player.start", "start"));
            return;
        }
        var result = registry.countdowns().startForPlayer(args[1], target);
        Map<String, String> ph = Map.of("name", args[1], "player", target.getName());
        switch (result) {
            case STARTED -> sender.sendMessage(messageManager.message(target == sender ? "commands.start.success" : "commands.start.success-player", ph));
            case ALREADY_RUNNING -> sender.sendMessage(messageManager.message("commands.start.already-player", ph));
            default -> sender.sendMessage(messageManager.message("commands.start.missing", ph));
        }
    }

    private boolean hasPermission(CommandSender sender, String permission) {
        return permission == null || permission.isBlank() || sender.hasPermission(permission);
    }

    @Override
    public java.util.List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 2) {
            return registry.countdowns().getCountdowns().stream()
                    .map(com.skyblockexp.ezcountdown.api.model.Countdown::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT)))
                    .sorted()
                    .toList();
        }
        if (args.length == 3) {
            return PlayerTargets.tabComplete(args[2]);
        }
        return java.util.List.of();
    }
}
