package com.skyblockexp.ezcountdown.hub;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Stable click ids for hub commands: a countdown id may contain characters a key cannot. A client
 * can send any id, so {@link HubService#perform} checks permissions again for every command.
 */
final class ClickKeys {

    static final String NAMESPACE = "ezcountdown";
    private static final String PREFIX = "hub/";

    private final List<String> commands = new ArrayList<>();
    private final Map<String, Integer> index = new HashMap<>();
    private final Supplier<String> closeLabel;

    ClickKeys(Supplier<String> closeLabel) {
        this.closeLabel = closeLabel;
    }

    synchronized String path(String command) {
        return PREFIX + index.computeIfAbsent(command, c -> {
            commands.add(c);
            return commands.size() - 1;
        });
    }

    synchronized Optional<String> command(String path) {
        if (!path.startsWith(PREFIX)) return Optional.empty();
        try {
            int i = Integer.parseInt(path.substring(PREFIX.length()));
            return i >= 0 && i < commands.size() ? Optional.of(commands.get(i)) : Optional.empty();
        } catch (NumberFormatException ex) {
            return Optional.empty();
        }
    }

    String closeLabel() {
        return closeLabel.get();
    }
}
