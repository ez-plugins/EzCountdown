---
title: Event hub and reminders
parent: Features
---

# Event hub and reminders

`/countdown events` opens a screen listing the countdowns the player can see.

- On Paper **1.21.7+** it is a dialog. On Spigot and older versions it is a chat list with clickable lines.
- Events are grouped under **Happening now**, **Today**, **Coming up** and **Later**.
- Selecting one shows its description, start time and location, with buttons to join, set reminders,
  or start and stop your own timer.

The list follows each countdown's `display.visibility` permission and `display.worlds`. API
notifications are not listed. Per-player timers need `ezcountdown.player.start` to be started and
`ezcountdown.player.stop` to be stopped.

## Event settings

Everything in `event` is optional.

```yaml
# countdowns.yml
countdowns:
  drop_party:
    event:
      description:
        - "<gray>Free loot at the arena.</gray>"
      location: arena          # a saved location, or set it in game (below)
      join-window: 10m         # default: hub.join.window
      rewards:                 # once per player per run
        - "give {player} diamond 3"
      reminder-sound: "minecraft:block.note_block.pling"
      hidden: false            # true leaves it out of the hub
```

## Setting the location in game

Stand where players should arrive, then either run `/countdown eventlocation set <name>` or press
**Set location here** on the event's screen. `/countdown eventlocation clear <name>` removes it.
Both need `permissions.events-admin` (default `ezcountdown.admin`).

## Joining and rewards

When a countdown with a location ends, it is listed as **Happening now** for the join window, with a
**Join** button that teleports the player. `rewards` are run from the console for players who press
Join or come within `hub.rewards.radius` blocks of the location during that window.
A `teleport.end` setting still moves players automatically; leave it out if joining should be a choice.

## Configuration

```yaml
# config.yml (defaults)
hub:
  style: auto              # chat: never use dialogs
  live: false              # tick the open dialog once a second
  group-by-day: true
  soon-days: 7
  show-scheduled: false    # also list dated countdowns that are not running
  show-start-time: true
  date-format: "EEE d MMM HH:mm z"
  buttons: {refresh: true, remind: true, always-remind: true, join: true, set-location: true}
  join: {enabled: true, window: "5m"}
  rewards: {enabled: true, on: [JOIN, ARRIVE], radius: 10}
```

All texts, buttons and group headers are in the `hub` and `reminders` sections of `messages.yml`.
With `live: true` a list that needs scrolling returns to the top on every update.

## Names

The hub shows each countdown's `display-name`. Without one, the id is made readable: `kit_cooldown`
becomes "Kit cooldown". Commands always use the id.

```yaml
# countdowns.yml
countdowns:
  kit_cooldown:
    display-name: "<aqua>Kit cooldown</aqua>"
```

The name also appears in dialog titles, reminders and the `{name}` placeholder in countdown
messages. It follows the same colour format as `messages.yml`.

## Reminders

Players opt in from the hub or with `/countdown remind <name>`. They get a message at each time in
`reminders.at` and again when the countdown ends. That opt-in covers one run. **Always remind me**
(`/countdown remind <name> always`) covers every run. Both are saved in `reminders.yml`.

```yaml
# config.yml
reminders:
  enabled: true
  at: ["10m", "1m"]
  allow-always: true
  sound: ""                # e.g. "minecraft:block.note_block.pling"
  title: false             # also show a title on screen
permissions:
  events: "ezcountdown.use"
  events-admin: "ezcountdown.admin"
```

To teleport only the players who opted in when a countdown ends:

```yaml
# countdowns.yml
    teleport:
      end: arena
      only_reminded: true
```

With `only_reminded: true` and reminders disabled, nobody is teleported.

## Pause menu and Quick Actions button (optional)

Vanilla lets a data pack add a button to the pause menu and the Quick Actions key (**G** by default).
Put `ezcountdown-menu-datapack.zip` from the [GitHub release](https://github.com/ez-plugins/EzCountdown/releases) into your world's `datapacks` folder and **restart the
server** (dialogs are only loaded at startup). The button opens a small screen whose **Show events**
button runs `/countdown events`. Requires Minecraft 1.21.9+.
