package com.skyblockexp.ezcountdown.hub;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.api.model.CountdownScope;
import com.skyblockexp.ezcountdown.api.model.CountdownType;
import com.skyblockexp.ezcountdown.manager.CountdownManager;
import com.skyblockexp.ezcountdown.reminder.ReminderService;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Decides what the hub lists for a player. Free of dialog code so it works on every server. */
public final class HubModel {

    public static final String SELF_START = "ezcountdown.player.start";
    public static final String SELF_STOP = "ezcountdown.player.stop";

    private final CountdownManager countdowns;
    private final ReminderService reminders;
    private final LiveEvents live;
    private final boolean showScheduled;

    public HubModel(CountdownManager countdowns, ReminderService reminders) {
        this(countdowns, reminders, null, false);
    }

    public HubModel(CountdownManager countdowns, ReminderService reminders, LiveEvents live, boolean showScheduled) {
        this.countdowns = countdowns;
        this.reminders = reminders;
        this.live = live;
        this.showScheduled = showScheduled;
    }

    /** Live events, then upcoming ones soonest first, then per-player timers that can be started. */
    public List<HubEntry> entries(Player player, String startPermission, String stopPermission, Instant now) {
        List<HubEntry> result = new ArrayList<>();
        for (Countdown countdown : countdowns.getCountdowns()) {
            entry(countdown, player, startPermission, stopPermission, now).ifPresent(result::add);
        }
        result.sort(Comparator.<HubEntry>comparingInt(e -> rank(e.kind()))
                .thenComparingLong(e -> e.kind() == HubEntry.Kind.PERSONAL_IDLE ? 0L : e.remainingSeconds())
                .thenComparing(HubEntry::name, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    private static int rank(HubEntry.Kind kind) {
        return switch (kind) {
            case LIVE -> 0;
            case PERSONAL_IDLE -> 2;
            default -> 1;
        };
    }

    private Optional<HubEntry> entry(Countdown countdown, Player player, String startPermission,
                                     String stopPermission, Instant now) {
        // API notifications are transient toasts, not events.
        if (countdown.isEphemeral() || !countdown.isVisibleTo(player)
                || countdown.getEventSettings().hidden()) return Optional.empty();
        String name = countdown.getName();
        String title = countdown.getDisplayName();

        if (countdown.getScope() == CountdownScope.PLAYER) {
            boolean mayStart = has(player, startPermission) || player.hasPermission(SELF_START);
            boolean mayStop = has(player, stopPermission) || player.hasPermission(SELF_STOP);
            Optional<Countdown> session = countdowns.getPlayerSession(name, player.getUniqueId());
            if (session.isPresent() && session.get().getTargetInstant() != null) {
                Instant target = session.get().getTargetInstant();
                return Optional.of(new HubEntry(name, title, HubEntry.Kind.PERSONAL_RUNNING,
                        remaining(target, now), target, false, mayStop, false, false, false, 0));
            }
            if (!mayStart) return Optional.empty();
            return Optional.of(new HubEntry(name, title, HubEntry.Kind.PERSONAL_IDLE,
                    countdown.getDurationSeconds(), null, true, false, false, false, false, 0));
        }

        boolean canRemind = reminders != null && reminders.isEnabled();
        boolean reminded = canRemind && reminders.isOptedIn(name, player.getUniqueId());
        boolean always = canRemind && reminders.isAlways(name, player.getUniqueId());
        int waiting = canRemind ? reminders.waiting(name) : 0;

        long joinable = live == null ? 0L : live.secondsLeft(name, now);
        if (joinable > 0) {
            // A recurring event is already counting towards its next run, so it can still be opted into.
            boolean again = countdown.isRunning() && countdown.getTargetInstant() != null;
            return Optional.of(new HubEntry(name, title, HubEntry.Kind.LIVE, joinable,
                    again ? countdown.getTargetInstant() : null, false, false,
                    again && canRemind, again && reminded, again && always, again ? waiting : 0));
        }

        if (countdown.isRunning() && countdown.getTargetInstant() != null) {
            Instant target = countdown.getTargetInstant();
            return Optional.of(new HubEntry(name, title, HubEntry.Kind.RUNNING, remaining(target, now), target,
                    false, false, canRemind, reminded, always, waiting));
        }

        Instant next = showScheduled ? nextRun(countdown, now) : null;
        if (next == null) return Optional.empty();
        return Optional.of(new HubEntry(name, title, HubEntry.Kind.SCHEDULED, remaining(next, now), next,
                false, false, canRemind, reminded, always, waiting));
    }

    private static Instant nextRun(Countdown countdown, Instant now) {
        Instant next = null;
        if (countdown.getType() == CountdownType.FIXED_DATE) next = countdown.getTargetInstant();
        if (countdown.getType() == CountdownType.RECURRING && countdown.getRecurringTime() != null) {
            next = countdown.resolveNextRecurringTarget(now);
        }
        return next != null && next.isAfter(now) ? next : null;
    }

    private static long remaining(Instant target, Instant now) {
        return Math.max(0L, target.getEpochSecond() - now.getEpochSecond());
    }

    private static boolean has(Player player, String permission) {
        return permission == null || permission.isBlank() || player.hasPermission(permission);
    }
}
