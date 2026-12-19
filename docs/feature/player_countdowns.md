---
title: Per-player countdowns & audience
parent: Features
---

# Per-player countdowns & audience

## Per-player countdowns (`scope: PLAYER`)

A normal countdown is shared by the whole server. A countdown with `scope: PLAYER` is a **template**:
it never runs by itself. Each player starts and finishes their own copy.

```yaml
countdowns:
  personal_cooldown:
    type: DURATION        # only DURATION and MANUAL are supported
    scope: PLAYER
    duration: 30s
    display:
      types: [ACTION_BAR, BOSS_BAR]
    sounds:
      end: ENTITY_PLAYER_LEVELUP
    commands:
      end:
        - "msg {player} Your cooldown is over!"
```

Or from the command line:

```
/countdown create personal_cooldown duration 30s --scope player
```

### Commands

| Command | Who | Effect |
|---|---|---|
| `/countdown start <name>` | player with `ezcountdown.player.start` (or the start permission) | starts your own copy |
| `/countdown start <name> <player>` | start permission (`ezcountdown.admin` by default), also console | starts a copy for another online player |
| `/countdown stop <name> [player]` | `ezcountdown.player.stop` / stop permission | cancels the copy without firing end actions |

Starting a copy that is already running is refused; stop it first.

### What is per player

- Boss bar, action bar, title, chat, scoreboard and dialog displays are shown only to the owning player.
- Start/end messages, start/end sounds and teleports reach only the owning player.
- End commands run on the console once per player; `{player}` is replaced by the player name and `{name}` by the template name.
- `CountdownStartEvent` / `CountdownEndEvent` fire once per copy. `countdown.getSessionPlayer()` returns the owner and `countdown.getTemplateName()` the template name.
- Discord webhooks are **not** sent for personal copies.
- PlaceholderAPI: `%ezcountdown_<name>_formatted%` (and `_days`, `_hours`, `_minutes`, `_seconds`) resolve the requesting player's own copy, or `0` when they have none running.

### Limitations

- Running copies are kept in memory only. They are lost on server restart and on `/countdown reload`.
- A copy keeps running while its player is offline; its end commands still run, but messages and sounds are skipped.
- `auto_restart` / `start_countdown` are ignored for copies.

## Audience scoping

Any countdown can be limited to a subset of players:

```yaml
countdowns:
  nether_event:
    type: DURATION
    duration: 10m
    display:
      types: [BOSS_BAR]
      visibility: "events.nether"      # permission node; "all" = no permission needed
      worlds: [world_nether]           # only players currently in these worlds (case-insensitive)
```

A player sees the countdown only when **both** the permission (if set) and the world list (if set) match.
The same filter applies to every display type and to the countdown's start/end messages, sounds and teleports.
Console end commands and Discord webhooks are not filtered.

On the command line: `--permission <node>` and `--world <name>` (repeatable) on `/countdown create`.

## Screenshots

Captured on Paper 26.4.1.

![A per-player cooldown shown as a boss bar and action bar](../images/per-player-timer.jpg)

![A boss bar that only appears in the Nether (world audience)](../images/world-scoped-bossbar.jpg)

![The GUI editor with the per-player scope toggle](../images/editor-scope-toggle.jpg)
