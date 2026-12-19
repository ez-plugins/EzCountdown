package com.skyblockexp.ezcountdown.command.subcommand;

import com.skyblockexp.ezcountdown.manager.MessageManager;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Resolves which player a {@code start}/{@code stop} command on a PLAYER-scope countdown
 * applies to, and enforces who may act for whom.
 *
 * <ul>
 *   <li>No player argument: the sender, if it is a player holding {@code selfPermission}
 *       or the admin permission.</li>
 *   <li>With a player argument: only the admin permission may target someone else
 *       (a player naming themselves is treated like no argument).</li>
 * </ul>
 */
final class PlayerTargets {
    private PlayerTargets() {}

    /** @return the resolved online player, or {@code null} when the command must be refused */
    static Player resolve(CommandSender sender, String[] args, int argIndex, boolean admin, String selfPermission) {
        Player named = args.length > argIndex ? Bukkit.getPlayerExact(args[argIndex]) : null;
        if (args.length > argIndex) {
            if (named == null) return null;
            if (sender instanceof Player self && self.getUniqueId().equals(named.getUniqueId())) {
                return (admin || sender.hasPermission(selfPermission)) ? named : null;
            }
            return admin ? named : null;
        }
        if (sender instanceof Player self) {
            return (admin || sender.hasPermission(selfPermission)) ? self : null;
        }
        return null;
    }

    /** Message explaining why {@link #resolve} refused. */
    static String failure(MessageManager messages, CommandSender sender, String[] args, int argIndex,
                          boolean admin, String selfPermission, String action) {
        if (args.length > argIndex) {
            Player named = Bukkit.getPlayerExact(args[argIndex]);
            if (named == null) {
                return messages.message("commands.player-not-found", Map.of("player", args[argIndex]));
            }
            return messages.message("commands." + action + ".no-permission");
        }
        if (!(sender instanceof Player)) {
            return messages.message("commands." + action + ".player-required", Map.of("name", args.length > 1 ? args[1] : ""));
        }
        return messages.message("commands." + action + ".no-permission");
    }

    static java.util.List<String> tabComplete(String prefix) {
        String p = prefix.toLowerCase(Locale.ROOT);
        return Bukkit.getOnlinePlayers().stream()
                .map(Player::getName)
                .filter(n -> n.toLowerCase(Locale.ROOT).startsWith(p))
                .sorted()
                .toList();
    }
}
