package com.skyblockexp.ezcountdown.display.scoreboard;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.compat.scoreboard.ScoreboardCompat;
import com.skyblockexp.ezcountdown.display.ActiveLines;
import com.skyblockexp.ezcountdown.display.DisplayType;
import com.skyblockexp.ezcountdown.display.StackableDisplay;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;

/**
 * Sidebar display: one objective per player holding every countdown they can see.
 *
 * <p>The objective is kept and only changed lines are touched. Unregistering it on each refresh
 * made the whole sidebar flash.
 */
public class ScoreboardDisplay implements StackableDisplay {

    private final ActiveLines lines = new ActiveLines();
    /** Lines currently on each player's sidebar. */
    private final Map<UUID, List<String>> rendered = new HashMap<>();

    @Override
    public void display(Countdown countdown, String message, long remainingSeconds) {
        lines.put(countdown, message, remainingSeconds);
        render();
    }

    @Override
    public void displayMultiple(Collection<Countdown> countdowns, Map<Countdown, String> messages, Map<Countdown, Long> remaining) {
        for (Countdown countdown : countdowns) {
            if (!countdown.getDisplayTypes().contains(DisplayType.SCOREBOARD)) continue;
            lines.put(countdown, messages.get(countdown), remaining.getOrDefault(countdown, 0L));
        }
        render();
    }

    @Override
    public void clear(Countdown countdown) {
        lines.remove(countdown);
        render();
    }

    @Override
    public void clearAll() {
        lines.clear();
        render();
        rendered.clear();
    }

    private void render() {
        ScoreboardManager manager = Bukkit.getScoreboardManager();
        if (manager == null) return;
        rendered.keySet().removeIf(uid -> Bukkit.getOnlinePlayers().stream().noneMatch(p -> p.getUniqueId().equals(uid)));
        for (Player player : Bukkit.getOnlinePlayers()) {
            List<String> visible = lines.visibleSoonestFirst(player);
            try {
                render(manager, player, visible);
            } catch (NoClassDefFoundError | NoSuchMethodError | UnsupportedOperationException | IllegalArgumentException e) {
                // fall back to chat if scoreboard operations are unavailable
                if (!visible.equals(rendered.put(player.getUniqueId(), visible))) {
                    visible.forEach(player::sendMessage);
                }
            }
        }
    }

    private void render(ScoreboardManager manager, Player player, List<String> visible) {
        UUID uid = player.getUniqueId();
        String name = objectiveName(uid);
        if (visible.isEmpty()) {
            if (rendered.remove(uid) != null) {
                Objective existing = player.getScoreboard().getObjective(name);
                if (existing != null) existing.unregister();
            }
            return;
        }

        Scoreboard scoreboard = player.getScoreboard();
        if (scoreboard == manager.getMainScoreboard()) {
            scoreboard = manager.getNewScoreboard();
            player.setScoreboard(scoreboard);
        }

        Objective objective = scoreboard.getObjective(name);
        List<String> previous = rendered.getOrDefault(uid, List.of());
        if (objective == null) {
            objective = ScoreboardCompat.registerObjective(scoreboard, name, "Countdowns");
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        } else if (previous.equals(visible)) {
            return;
        }

        // Add the new lines before removing old ones so the sidebar is never empty in between.
        int score = visible.size();
        for (String line : visible) {
            objective.getScore(line).setScore(score--);
        }
        for (String line : previous) {
            if (!visible.contains(line)) scoreboard.resetScores(line);
        }
        rendered.put(uid, visible);
    }

    private static String objectiveName(UUID uid) {
        return "ezcd_b_" + uid.toString().replace("-", "").substring(0, 8);
    }
}
