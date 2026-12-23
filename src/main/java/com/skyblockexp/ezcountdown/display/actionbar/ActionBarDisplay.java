package com.skyblockexp.ezcountdown.display.actionbar;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.display.ActiveLines;
import com.skyblockexp.ezcountdown.display.DisplayHandler;
import com.skyblockexp.ezcountdown.display.MessageBatch;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Action bar display. A player has one action bar, so all countdowns they can see are joined into
 * it; sending them separately made the text alternate between timers.
 */
public class ActionBarDisplay implements DisplayHandler {

    private static final String SEPARATOR = "\u00a7r \u00a78| \u00a7r";

    private final ActiveLines lines = new ActiveLines();

    @Override
    public void display(Countdown countdown, String message, long remainingSeconds) {
        displayBatched(countdown, message, remainingSeconds, null);
    }

    @Override
    public void displayBatched(Countdown countdown, String message, long remainingSeconds, MessageBatch batch) {
        if (remainingSeconds <= 0L) return;
        lines.put(countdown, message, remainingSeconds);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!countdown.isVisibleTo(player)) continue;
            String text = String.join(SEPARATOR, lines.visibleTo(player));
            if (text.isEmpty()) continue;
            try {
                player.sendActionBar(text);
            } catch (NoSuchMethodError err) {
                try {
                    player.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR,
                            net.md_5.bungee.api.chat.TextComponent.fromLegacyText(text));
                } catch (NoClassDefFoundError ignored) {
                    // Fall back to chat via batch to avoid duplicate messages
                    if (batch != null) batch.add(player, countdown, message);
                    else player.sendMessage(message);
                }
            }
        }
    }

    @Override
    public void clear(Countdown countdown) {
        lines.remove(countdown);
    }

    @Override
    public void clearAll() {
        lines.clear();
    }
}
