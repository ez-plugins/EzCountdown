package com.skyblockexp.ezcountdown.util;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.display.DisplayType;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;

public final class CountdownCloner {
    private CountdownCloner() {}

    /**
     * Countdown settings are final, so the editor replaces the instance to change one. This keeps
     * every other setting, including boss bar style, clock alignment, auto restart and sounds.
     */
    public static Countdown rebuild(Countdown src, EnumSet<DisplayType> displayTypes, String formatMessage,
                                    String startMessage, String endMessage, List<String> endCommands,
                                    boolean autoRestart, String startCountdown) {
        Countdown copy = new Countdown(src.getName(), src.getType(), displayTypes, src.getUpdateIntervalSeconds(),
                src.getVisibilityPermission(), formatMessage, startMessage, endMessage, endCommands, src.getZoneId(),
                autoRestart, startCountdown, src.getRestartDelaySeconds(), src.isAlignToClock(), src.getAlignInterval(),
                src.getMissedRunPolicy(), src.getBossBarColor(), src.getBossBarStyle());
        copyRuntimeFields(src, copy);
        return copy;
    }

    public static void copyRuntimeFields(Countdown src, Countdown dest) {
        dest.setDurationSeconds(src.getDurationSeconds());
        dest.setTargetInstant(src.getTargetInstant() == null ? null : Instant.from(src.getTargetInstant()));
        dest.setRecurringMonth(src.getRecurringMonth());
        dest.setRecurringDay(src.getRecurringDay());
        dest.setRecurringTime(src.getRecurringTime());
        dest.setStartSound(src.getStartSound());
        dest.setEndSound(src.getEndSound());
        dest.setTitleFromSeconds(src.getTitleFromSeconds());
        dest.setRunning(src.isRunning());
    }
}
