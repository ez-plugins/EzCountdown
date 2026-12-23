package com.skyblockexp.ezcountdown.display;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The latest text of every countdown currently shown on a shared surface (sidebar, action bar).
 *
 * <p>Countdowns are not all due on the same tick, so a surface that renders only the ones passed to
 * it would swap its content back and forth. Rendering from this collection keeps every active line
 * in place. A line that stops being refreshed expires on its own.
 */
public final class ActiveLines {

    public record Line(Countdown countdown, String message, long remainingSeconds, long expiresAtMillis) {}

    private final Map<String, Line> lines = new LinkedHashMap<>();

    public void put(Countdown countdown, String message, long remainingSeconds) {
        if (message == null || message.isEmpty() || remainingSeconds <= 0L) {
            if (remainingSeconds <= 0L) remove(countdown);
            return;
        }
        long ttl = (Math.max(1, countdown.getUpdateIntervalSeconds()) + 2) * 1000L;
        lines.put(countdown.getName(), new Line(countdown, message, remainingSeconds, System.currentTimeMillis() + ttl));
    }

    public void remove(Countdown countdown) {
        lines.remove(countdown.getName());
    }

    public void clear() {
        lines.clear();
    }

    /** Messages visible to {@code player}, in the order the countdowns first appeared. */
    public List<String> visibleTo(Player player) {
        return select(player).stream().map(Line::message).toList();
    }

    /** Messages visible to {@code player}, soonest first. */
    public List<String> visibleSoonestFirst(Player player) {
        return select(player).stream()
                .sorted(Comparator.comparingLong(Line::remainingSeconds).thenComparing(l -> l.countdown().getName()))
                .map(Line::message)
                .distinct()
                .toList();
    }

    private List<Line> select(Player player) {
        long now = System.currentTimeMillis();
        lines.values().removeIf(line -> line.expiresAtMillis() < now);
        List<Line> result = new ArrayList<>();
        for (Line line : lines.values()) {
            if (line.countdown().isVisibleTo(player)) result.add(line);
        }
        return result;
    }
}
