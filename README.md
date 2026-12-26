# EzCountdown

**Requires Paper or Spigot 1.18 or newer and Java 17+.** It does not run on Minecraft 1.17 or older.

[![CI](https://github.com/ez-plugins/EzCountdown/actions/workflows/ci.yml/badge.svg)](https://github.com/ez-plugins/EzCountdown/actions/workflows/ci.yml) [![Coverage](https://codecov.io/gh/ez-plugins/EzCountdown/branch/main/graph/badge.svg)](https://codecov.io/gh/ez-plugins/EzCountdown) [![Release](https://img.shields.io/github/v/release/ez-plugins/EzCountdown)](https://github.com/ez-plugins/EzCountdown/releases) [![License](https://img.shields.io/github/license/ez-plugins/EzCountdown)](https://github.com/ez-plugins/EzCountdown/blob/main/LICENSE) [![Issues](https://img.shields.io/github/issues/ez-plugins/EzCountdown)](https://github.com/ez-plugins/EzCountdown/issues)

EzCountdown provides configurable countdown timers for events, launches, and maintenance windows across your server.

**Download:** [Modrinth](https://modrinth.com/plugin/ezcountdown) · [Hangar](https://hangar.papermc.io/EzPlugins/EzCountdown) · [GitHub Releases](https://github.com/ez-plugins/EzCountdown/releases) · **Support:** [EzPlugins Discord](https://discord.gg/yWP95XfmBS) · **More plugins:** [EzPlugins on Modrinth](https://modrinth.com/user/Shadow48402)

![Boss bar, scoreboard and action bar countdowns running together](docs/images/displays.gif)

| Title countdown and fireworks | Event hub | Live dialog |
| --- | --- | --- |
| ![Title countdown followed by fireworks](docs/images/launch-countdown.gif) | ![Joining an event from the event hub](docs/images/event-hub.gif) | ![Dialog counting down](docs/images/live-dialog.gif) |

## Quick start
```
/countdown preset drop_party
```
That creates and starts a 10 minute drop party. There are also `restart` and `season_launch` presets, and you can add your own in `presets.yml` ([commands](docs/commands.md)).

**New Year:** fresh installs include a `new_year` countdown with fireworks, switched off. Set its `timezone` in `countdowns.yml`, run `/countdown reload`, then `/countdown start new_year` ([setup](docs/topics/new-year-update.md)).

## Features
- Event presets: `/countdown preset` creates a ready-made event without YAML.
- Fixed date, duration, recurring, and manual countdown modes.
- Display options: action bar, boss bar (1.9+), chat, title, scoreboard, and dialog (Paper 1.21.7+).
- Optional start/end sounds per countdown (`sounds.start`, `sounds.end`) using Bukkit `Sound` names.
- PlaceholderAPI support for `%ezcountdown_<name>_days%`, `_hours`, `_minutes`, `_seconds`, and `_formatted`.
- Customizable messages (messages.yml), permissions, and update intervals.
- Run console commands when countdowns finish.
- **Per-player countdowns** (`scope: PLAYER`): each player starts and finishes their own timer; `{player}` works in end commands.
- **Event hub** (`/countdown events`): upcoming events grouped by day, with Join, reminders, rewards, in-game event locations and per-player start/stop ([docs](docs/feature/event_hub.md)).
- **Audience scoping**: limit a countdown to a permission and/or specific worlds (`display.visibility`, `display.worlds`).
- GUI editor support for start/end messages, display modes, end commands, and start/end sounds.
- **Developer API**: send ephemeral one-shot notifications from your plugin without touching YAML (see [API overview](docs/api/README.md)).

![Per-player cooldown](https://raw.githubusercontent.com/ez-plugins/EzCountdown/main/docs/images/per-player-timer.jpg)

## Commands
See [docs/commands.md](docs/commands.md) for the full command list and usage.

## Countdown Types
- **Fixed date**: Runs toward a specific date/time (e.g. `2027-01-01 00:00`).
- **Duration**: Runs for a set amount of time starting immediately (or on create if enabled).
- **Manual**: Uses a duration but stays stopped until `/countdown start` is run.
- **Recurring**: Repeats on the same month/day/time every year.

## Permissions
See [docs/permissions.md](docs/permissions.md) for permission details.

## Configuration
See [docs/configuration.md](docs/configuration.md) for configuration details and examples.

### Clock-aligned recurring schedules

You can configure recurring countdowns to align to real-world clock boundaries and specify a timezone. Example keys in `countdowns.yml`:

```
# every 2 hours on the UTC clock: 00:00, 02:00, 04:00...
my_recurring_countdown:
  type: RECURRING
  align_to_clock: true
  align_interval: "2h"
  timezone: "UTC"
  missed_run_policy: SKIP
```

Behavior:
- `align_to_clock` (default: `false`) enables clock alignment.
- `align_interval` accepts duration strings like `2h`, `1d`, `30m`.
- `timezone` is an IANA ZoneId (e.g. `Europe/London`). If omitted the plugin default zone is used.
- `missed_run_policy` controls what happens if the server was down for one or more scheduled occurrences (defaults to `SKIP`).

See the full timezone reference for recommended IANA identifiers: [docs/feature/timezones.md](docs/feature/timezones.md)

## Documentation

Comprehensive documentation is available in the `docs/` folder. Quick links:

- **Commands & Configuration**
	- [Commands](docs/commands.md)
	- [Configuration](docs/configuration.md)
	- [Permissions](docs/permissions.md)

- **Features**
	- [Countdown types](docs/feature/countdown_types.md)
	- [Teleport integration](docs/feature/teleport.md)
	- [Placeholder support](docs/feature/placeholders.md)
	- [Discord integration](docs/feature/discord_integration.md)
	- [GUI editor](docs/feature/gui.md)
	- [Firework shows](docs/feature/firework_shows.md)
	- Display-specific docs:
		- [Action bar](docs/feature/display/action_bar.md)
		- [Boss bar](docs/feature/display/boss_bar.md)
		- [Chat](docs/feature/display/chat.md)
		- [Title](docs/feature/display/title.md)
		- [Scoreboard](docs/feature/display/scoreboard.md)

- **API**
	- [API overview](docs/api/README.md)
	- [EzCountdown API](docs/api/EzCountdownApi.md)
	- [Model: Countdown](docs/api/model/Countdown.md)
	- [Model: CountdownType](docs/api/model/CountdownType.md)
	- [Model: Notification](docs/api/model/Notification.md)
	- [Events: CountdownStartEvent](docs/api/event/CountdownStartEvent.md)
	- [Events: CountdownTickEvent](docs/api/event/CountdownTickEvent.md)
	- [Events: CountdownEndEvent](docs/api/event/CountdownEndEvent.md)

## Example
```
/countdown create new_year_party 2027-01-01 00:00
```

## Teleporting Players on Countdown Start/End

You can configure a countdown to teleport all online players to a named location at the start or end:

```yaml
countdowns:
  my_event:
    # ...
    teleport:
      start: spawn
      end: arena
```

## More plugins from EzPlugins

EzCountdown is part of the **EzPlugins** series: lightweight plugins for Paper, Spigot and Purpur (most with Folia support) that share the same style of configuration.

**Economy & shops**

- [EzEconomy](https://modrinth.com/plugin/ezeconomy) - Fast Vault economy provider (YML, MySQL, SQLite, MongoDB), multi-currency
- [EzShops](https://modrinth.com/plugin/ezshops) - Shop menus with smart pricing and sign trading
- [EzAuction](https://modrinth.com/plugin/ezauction) - Menu-first marketplace with listings and buy orders
- [EzTax](https://modrinth.com/plugin/eztax) - Taxes, money sinks and inflation control
- [EzBounty](https://modrinth.com/plugin/ezplugins-ezbounty) - Put money on players' heads

**Events & world management**

- [EzSeasons](https://modrinth.com/plugin/ezseasons) - Scheduled resets for your world and other plugins
- [EzClean](https://modrinth.com/plugin/ezclean) - Recurring entity clears and lag prevention
- [EzFlyTime](https://modrinth.com/plugin/ezflytime) - Sell flight time with vouchers, particles and a countdown boss bar
- [EzRTP](https://modrinth.com/plugin/ezplugins-ezrtp) - Safe random teleport with biome filters, GUI world selection and cooldowns

**Gameplay**

- [EzLifesteal](https://modrinth.com/plugin/ezlifesteal) - Heart stealing with leaderboard and auto-ban
- [EzBoost](https://modrinth.com/plugin/ezboost) - Token-based speed, movement and gameplay boosters
- [EzMine](https://modrinth.com/plugin/ezmine) - Mining ranks, smarter ore drops and custom pickaxes
- [EzSkills](https://modrinth.com/plugin/ez-skills) - Skill XP, leveling and timed abilities with a clean API
- [EzGenerators](https://modrinth.com/plugin/ezgenerators) - Fast, upgradeable block generators

**Utilities & security**

- [EzAfk](https://modrinth.com/plugin/ezafk) - Lightweight AFK management for staff and players
- [EzAuth](https://modrinth.com/plugin/ezplugins-ezauth) - Authentication with 2FA, syncs with XenForo, WordPress or Laravel
- [Teams API](https://modrinth.com/plugin/teams-api) - Passive bridge plugin so team plugins can talk to each other

Browse the full series on the [EzPlugins Modrinth profile](https://modrinth.com/user/Shadow48402) or in the [EzPlugins collection](https://modrinth.com/collection/Q98Ov6dA). Questions or ideas? Join the [EzPlugins Discord](https://discord.gg/yWP95XfmBS).
