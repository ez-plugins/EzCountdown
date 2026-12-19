package com.skyblockexp.ezcountdown.command.subcommand;

import com.skyblockexp.ezcountdown.bootstrap.Registry;
import com.skyblockexp.ezcountdown.manager.CountdownManager;
import com.skyblockexp.ezcountdown.manager.MessageManager;
import org.bukkit.command.CommandSender;

import java.util.Map;
import java.util.Locale;

public final class StopSubcommand implements Subcommand {
    private final Registry registry;

    public StopSubcommand(Registry registry) {
        this.registry = registry;
    }

    @Override
    public String name() { return "stop"; }

    @Override
    public void execute(CommandSender sender, String[] args) {
        MessageManager messageManager = registry.messages();
        CountdownManager manager = registry.countdowns();

        if (args.length < 2) {
            sender.sendMessage(messageManager.message("commands.stop.usage"));
            return;
        }
        var opt = manager.getCountdown(args[1]);
        boolean admin = hasPermission(sender, registry.permissions().stop());
        if (opt.isPresent() && opt.get().getScope() == com.skyblockexp.ezcountdown.api.model.CountdownScope.PLAYER) {
            stopPlayerScoped(sender, args, admin);
            return;
        }
        if (!admin) {
            sender.sendMessage(messageManager.message("commands.stop.no-permission"));
            return;
        }
        if (opt.isEmpty()) {
            sender.sendMessage(messageManager.message("commands.stop.missing", Map.of("name", args[1])));
            return;
        }
        if (!opt.get().isRunning()) {
            sender.sendMessage(messageManager.message("commands.stop.already", Map.of("name", args[1])));
            return;
        }
        if (manager.stopCountdown(args[1])) {
            sender.sendMessage(messageManager.message("commands.stop.success", Map.of("name", args[1])));
        } else {
            sender.sendMessage(messageManager.message("commands.stop.missing", Map.of("name", args[1])));
        }
    }

    /** {@code /countdown stop <name> [player]} for PLAYER-scope countdowns (see StartSubcommand). */
    private void stopPlayerScoped(CommandSender sender, String[] args, boolean admin) {
        MessageManager messageManager = registry.messages();
        org.bukkit.entity.Player target = PlayerTargets.resolve(sender, args, 2, admin, "ezcountdown.player.stop");
        if (target == null) {
            sender.sendMessage(PlayerTargets.failure(messageManager, sender, args, 2, admin, "ezcountdown.player.stop", "stop"));
            return;
        }
        var result = registry.countdowns().stopForPlayer(args[1], target);
        Map<String, String> ph = Map.of("name", args[1], "player", target.getName());
        switch (result) {
            case STOPPED -> sender.sendMessage(messageManager.message(target == sender ? "commands.stop.success" : "commands.stop.success-player", ph));
            case NOT_RUNNING -> sender.sendMessage(messageManager.message("commands.stop.already-player", ph));
            default -> sender.sendMessage(messageManager.message("commands.stop.missing", ph));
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
