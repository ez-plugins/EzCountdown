---
title: Configuration
parent: Server Owners
nav_order: 2
---

# Configuration

Configuration files live in `plugins/EzCountdown/` and are reloaded with `/countdown reload` or on server restart.

## Files overview

| File | Purpose |
|---|---|
| `config.yml` | Global plugin settings: update intervals, default displays, time format, compatibility overrides |
| `messages.yml` | All user-facing text; supports MiniMessage for colors and formatting |
| `countdowns.yml` | Per-countdown definitions: type, date/duration, display types, messages, end commands, teleport |
| `locations.yml` | Named teleport locations (world, x, y, z, yaw, pitch) |
| `presets.yml` | Ready-made events for [`/countdown preset`](commands.md); created on first use |
| `reminders.yml` | Written by the plugin: who asked to be reminded of which countdown |
| `events.yml` | Written by the plugin: open join windows and who has already been rewarded |

---

## `config.yml`  -  key settings

| Key | Description |
|---|---|
| `defaults.update-interval` | How often (in seconds) new countdowns update. Lower = smoother display but more CPU. |
| `defaults.display-types` | Display types used when a countdown does not list its own (`ACTION_BAR`, `BOSS_BAR`, `CHAT`, `TITLE`, `SCOREBOARD`, `DIALOG`). |
| `display-overrides.force-enable.<display>` | Force-enable a display type regardless of runtime support (use with caution). |
| `display.dialog.live` | `false` by default. `true` makes a `DIALOG` countdown tick while the player keeps it open. See [Dialog](feature/display/dialog.md). |

PlaceholderAPI support needs no setting: it is enabled when [PlaceholderAPI](https://github.com/PlaceholderAPI/PlaceholderAPI) is installed.

---

## Event hub and reminders

Settings for [`/countdown events`](feature/event_hub.md). Texts are in the `hub` and `reminders` sections of `messages.yml`.

| Key | Default | Description |
|---|---|---|
| `hub.style` | `auto` | `auto`: dialogs on Paper 1.21.7+, chat elsewhere. `chat`: always chat. |
| `hub.live` | `false` | Tick the open hub once a second. A long list scrolls back to the top on each update. |
| `hub.group-by-day` | `true` | Group the list under "Happening now", "Today", "Coming up" and "Later". |
| `hub.soon-days` | `7` | Events within this many days are "Coming up"; the rest are "Later". |
| `hub.show-scheduled` | `false` | Also list fixed-date and recurring countdowns that are not running. |
| `hub.show-start-time` | `true` | Show the date and time of an event. |
| `hub.date-format` | `"EEE d MMM HH:mm z"` | Java date pattern, in the countdown's own time zone. |
| `hub.buttons.<name>` | `true` | Show or hide `refresh`, `remind`, `always-remind`, `join` and `set-location`. |
| `hub.join.enabled` | `true` | Let players join a countdown's location after it ends. |
| `hub.join.window` | `"5m"` | How long joining stays open. `event.join-window` overrides it. |
| `hub.rewards.enabled` | `true` | Run `event.rewards`. |
| `hub.rewards.on` | `[JOIN, ARRIVE]` | `JOIN`: pressing Join. `ARRIVE`: coming near the location. |
| `hub.rewards.radius` | `10` | Distance in blocks that counts as arriving. |
| `reminders.enabled` | `true` | Let players ask for reminders. |
| `reminders.at` | `["10m", "1m"]` | Time left at which opted-in players get a message. They also get one at the end. |
| `reminders.allow-always` | `true` | Offer "Always remind me", which covers every run. |
| `reminders.sound` | `""` | Sound played with a reminder, for example `minecraft:block.note_block.pling`. |
| `reminders.title` | `false` | Also show reminders as a title on screen. |
| `permissions.events` | `ezcountdown.use` | Needed to open the hub and set reminders. |
| `permissions.events-admin` | `ezcountdown.admin` | Needed to set or clear an event's location. |

---

## Display names and event details

Set these per countdown in `countdowns.yml`. All are optional.

| Key | Description |
|---|---|
| `display-name` | Name shown to players. Without it the id is made readable (`kit_cooldown` becomes "Kit cooldown"). |
| `event.description` | Text on the event's screen; a line or a list of lines. |
| `event.location` | Name of a saved location players can join at. |
| `event.join-window` | How long players can join after the end, for example `10m`. |
| `event.rewards` | Console commands run once per player per run. `{player}` is the player, `{name}` the countdown id. |
| `event.reminder-sound` | Replaces `reminders.sound` for this countdown. |
| `event.hidden` | `true` leaves the countdown out of the hub. |

Joining and rewards need `event.location`. See [Event hub and reminders](feature/event_hub.md).

---

## Time format

The `{formatted}` placeholder (and `%ezcountdown_<name>_formatted%`) is controlled by `display.time-format` in `config.yml`:

| Key | Type | Default | Description |
|---|---|---|---|
| `display.time-format.pattern` | string | `"{days}d {hours}h {minutes}m {seconds}s"` | Token layout. Supported tokens: `{days}`, `{hours}`, `{minutes}`, `{seconds}`. |
| `display.time-format.hide-leading-zeros` | boolean | `true` | When `true`, leading zero-valued segments are omitted. The last segment is always shown. |

Examples with `hide-leading-zeros: true`:

| Remaining | Output |
|---|---|
| 2d 5h 3m 7s | `2d 5h 3m 7s` |
| 0d 2h 5m 3s | `2h 5m 3s` |
| 0d 0h 0m 45s | `45s` |
| 0d 0h 0m 0s | `0s` |

---

## Boss bar customization

Set per-countdown inside `countdowns.yml` under `display.bossbar`:

| Key | Type | Default | Valid values |
|---|---|---|---|
| `color` | string | `BLUE` | `BLUE`, `RED`, `GREEN`, `YELLOW`, `PINK`, `PURPLE`, `WHITE` |
| `style` | string | `SOLID` | `SOLID`, `SEGMENTED_6`, `SEGMENTED_10`, `SEGMENTED_12`, `SEGMENTED_20` |

**Compatibility:** boss bar requires Minecraft 1.9+. On older servers the plugin silently skips the boss bar display.

---

## Start/end sounds

Set optional per-countdown sounds in `countdowns.yml`:

| Key | Type | Default | Description |
|---|---|---|---|
| `sounds.start` | string | not set | Bukkit `Sound` enum name played when the countdown starts |
| `sounds.end` | string | not set | Bukkit `Sound` enum name played when the countdown ends |

Notes:

- Sound names must match Bukkit `Sound` enum values (for example `ENTITY_PLAYER_LEVELUP`).
- If a sound key is missing or blank, no sound is played for that phase.
- If an invalid sound is configured, EzCountdown logs a warning and continues other start/end actions.
- The GUI sound editor now prints the full list of sounds available on your running server version.

Common choices:

- `ENTITY_PLAYER_LEVELUP` - positive "start" cue.
- `BLOCK_NOTE_BLOCK_PLING` - short neutral confirmation.
- `ENTITY_EXPERIENCE_ORB_PICKUP` - subtle reward-like ping.
- `UI_BUTTON_CLICK` - lightweight interface-style sound.
- `BLOCK_BELL_USE` - event bell/chime.
- `ENTITY_FIREWORK_ROCKET_BLAST` - celebratory end sound.
- `BLOCK_RESPAWN_ANCHOR_CHARGE` - energetic build-up tone.
- `ENTITY_ENDER_DRAGON_GROWL` - dramatic finale.

Full references:

- Spigot `Sound` enum: https://hub.spigotmc.org/javadocs/spigot/org/bukkit/Sound.html
- Paper `Sound` enum: https://jd.papermc.io/paper/1.21/org/bukkit/Sound.html

Example:

```yaml
countdowns:
  arena_event:
    type: DURATION
    duration: "15m"
    sounds:
      start: "ENTITY_PLAYER_LEVELUP"
      end: "BLOCK_NOTE_BLOCK_PLING"
```

---

## Clock-aligned recurring options

Set these per-countdown in `countdowns.yml`:

| Key | Type | Default | Description |
|---|---|---|---|
| `align_to_clock` | boolean | `false` | Enable clock-aligned repeats |
| `align_interval` | string |  -  | Alignment interval (e.g. `2h`, `1d`, `30m`) |
| `timezone` | string | server default | IANA timezone identifier (e.g. `UTC`, `Europe/London`) |
| `missed_run_policy` | string | `SKIP` | `SKIP`, `RUN_SINGLE`, or `RUN_ALL` |

---

## Translation tokens

Reference `messages.yml` keys from inside `countdowns.yml` using `{translate:key.path}`:

```yaml
# messages.yml
sales:
  format: "<white>Sale</white> <gray>ends in</gray> <yellow>{formatted}</yellow>"
  start: "<green>Sale started!</green>"
  end: "<red>Sale ended.</red>"

# countdowns.yml
countdowns:
  my_sale:
    messages:
      format: "{translate:sales.format}"
      start: "{translate:sales.start}"
      end: "{translate:sales.end}"
```

Translation tokens are resolved before MiniMessage serialization and before runtime placeholders like `{formatted}`, so translated text may include both. Nested `{translate:...}` tokens are resolved up to 3 levels deep. Missing keys are replaced with an empty string and logged as a warning.

---

## Full `countdowns.yml` example

```yaml
countdowns:
  new_year:
    type: FIXED_DATE
    target: "2027-01-01 00:00"
    timezone: "UTC"
    display:
      types: [ACTION_BAR, BOSS_BAR]
      update-interval: 1
      bossbar:
        color: YELLOW
        style: SOLID
    messages:
      format: "New Year in {formatted}"
      start: "Countdown started!"
      end: "Happy New Year!"
    sounds:
      start: "ENTITY_PLAYER_LEVELUP"
      end: "BLOCK_NOTE_BLOCK_PLING"
    commands:
      end:
        - "broadcast &6Happy New Year!"
    teleport:
      end: spawn

  two_hour_announce:
    type: RECURRING
    align_to_clock: true
    align_interval: "2h"
    timezone: "UTC"
    missed_run_policy: SKIP
    display:
      types: [CHAT]
    messages:
      format: "Next reset in {formatted}"

  maintenance:
    type: DURATION
    duration: "2h"
    display:
      types: [ACTION_BAR, TITLE]
    messages:
      format: "Maintenance in {formatted}"
      end: "Maintenance complete!"
    commands:
      end:
        - "broadcast &aServer is back online!"

  holiday_sale:
    type: FIXED_DATE
    target: "2027-12-20 12:00"
    display:
      types: [BOSS_BAR, ACTION_BAR]
      bossbar:
        color: RED
        style: SEGMENTED_10
    messages:
      format: "{translate:sales.format}"
      start: "{translate:sales.start}"
      end: "{translate:sales.end}"
```

---

## Server-owner tips

- Back up `countdowns.yml` before large edits  -  a YAML syntax error will prevent the file from loading.
- Use `messages.yml` to centralize all player-visible text; test MiniMessage formatting on a staging server.
- Use `display-overrides.force-enable` only when you understand the compatibility risks. The plugin already includes runtime fallbacks for most display types.
- `commands.end` and `event.rewards` run as console with full operator permissions  -  keep the list minimal and review it regularly.
