---
title: Countdown
parent: Models
grand_parent: Developer API
nav_order: 1
---

# Countdown (model)

Represents a countdown configuration and runtime state.

- Package: `com.skyblockexp.ezcountdown.api.model`
- Class: `Countdown`

Constructor (primary):

- `Countdown(String name, CountdownType type, EnumSet<DisplayType> displayTypes, int updateIntervalSeconds, String visibilityPermission, String formatMessage, String startMessage, String endMessage, List<String> endCommands, ZoneId zoneId)`

Important accessors and behavior:

 - `String getName()` - unique countdown name.
 - `CountdownType getType()` - type of countdown (see `CountdownType`).
 - `EnumSet<DisplayType> getDisplayTypes()` - which displays are used.
 - `int getUpdateIntervalSeconds()` - tick/update interval used by the plugin.
 - `String getVisibilityPermission()` - permission node controlling visibility.
 - `String getFormatMessage()` - format string used for display messages.
 - `String getStartMessage()` - message broadcasted on start (if configured).
 - `String getEndMessage()` - message broadcasted on end (if configured).
 - `String getStartSound()` / `void setStartSound(String)` - optional Bukkit `Sound` enum name for start.
 - `String getEndSound()` / `void setEndSound(String)` - optional Bukkit `Sound` enum name for end.
 - `List<String> getEndCommands()` - commands executed when countdown ends.
 - `ZoneId getZoneId()` - timezone used when resolving fixed/recurring dates.
 - `String getDisplayName()` - name shown to players; the readable id when none is set.
 - `String getConfiguredDisplayName()` / `void setDisplayName(String)` - the `display-name` as configured, `null` when unset.
 - `EventSettings getEventSettings()` / `void setEventSettings(EventSettings)` - the `event` section; `EventSettings.NONE` when absent.

Runtime fields (mutable):

 - `boolean isRunning()` / `void setRunning(boolean)` - whether it's currently running.
 - `long getDurationSeconds()` / `void setDurationSeconds(long)` - duration for DURATION type.
 - `Instant getTargetInstant()` / `void setTargetInstant(Instant)` - resolved target for FIXED_DATE or recurring.
 - Recurring fields: `getRecurringMonth()`, `getRecurringDay()`, `getRecurringTime()`, and resolver `resolveNextRecurringTarget(Instant now)`.

`EventSettings` is a record in the same package:

 - `List<String> description()` - lines shown on the event's screen.
 - `String location()` - saved location players can join at, or `null`.
 - `Long joinWindowSeconds()` - join window, or `null` to use `hub.join.window`.
 - `List<String> rewards()` - console commands run once per player per run.
 - `boolean hidden()` - leaves the countdown out of the event hub.
 - `String reminderSound()` - reminder sound, or `null` to use `reminders.sound`.
 - `EventSettings withLocation(String)` - copy with another location.

Notes

- The constructor establishes the immutable configuration; runtime fields are updated by the plugin when starting/stopping the countdown.
- `startSound` / `endSound` are optional mutable fields. Passing `null` or blank disables that phase sound.
- YAML-backed countdowns map these fields to `sounds.start` and `sounds.end`.
