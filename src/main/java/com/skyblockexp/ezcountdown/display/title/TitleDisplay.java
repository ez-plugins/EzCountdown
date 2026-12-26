package com.skyblockexp.ezcountdown.display.title;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.compat.title.TitleCompat;
import com.skyblockexp.ezcountdown.display.DisplayHandler;
import com.skyblockexp.ezcountdown.display.MessageBatch;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Title display. Only the first title of a run fades in: fading in on every update made the text
 * blink once per interval.
 */
public class TitleDisplay implements DisplayHandler {

    private final Map<String, Set<UUID>> fadedIn = new HashMap<>();

    @Override
    public void display(Countdown countdown, String message, long remainingSeconds) {
        if (remainingSeconds <= 0L) return;
        if (countdown.getTitleFromSeconds() > 0 && remainingSeconds > countdown.getTitleFromSeconds()) return;
        // Long enough to still be on screen when the next update arrives.
        int stay = Math.max(40, countdown.getUpdateIntervalSeconds() * 20 + 20);
        Set<UUID> seen = fadedIn.computeIfAbsent(countdown.getName(), k -> new HashSet<>());
        seen.removeIf(uid -> Bukkit.getPlayer(uid) == null);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (countdown.isVisibleTo(player)) {
                int fadeIn = seen.add(player.getUniqueId()) ? 10 : 0;
                TitleCompat.sendTitle(player, message, fadeIn, stay, 10);
            }
        }
    }

    @Override
    public void displayBatched(Countdown countdown, String message, long remainingSeconds, MessageBatch batch) {
        display(countdown, message, remainingSeconds);
    }

    @Override
    public void clear(Countdown countdown) {
        fadedIn.remove(countdown.getName());
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (countdown.isVisibleTo(player)) {
                TitleCompat.clearTitle(player);
            }
        }
    }

    @Override
    public void clearAll() {
        fadedIn.clear();
    }
}
