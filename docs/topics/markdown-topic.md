# EzCountdown

**EzCountdown** is the ultimate custom countdown timer plugin for Minecraft servers. Whether you’re launching a new map, running a flash sale, or celebrating a special event, EzCountdown lets you create, manage, and display any countdown you want, your way.

**Compatible with Paper/Spigot 1.18+ · Java 17+ · Action bar, boss bar, title, chat & scoreboard displays · PlaceholderAPI ready**

---

## Why EzCountdown?

- **Create any countdown** – Set up timers for launches, events, sales, or anything you can imagine. Fixed dates, durations, recurring, or manual, your choice.
- **Flexible displays** – Show countdowns in the action bar, boss bar, title, chat, or scoreboard. Make your timers visible everywhere players look.
- **Start/end sounds** – Configure optional `sounds.start` and `sounds.end` per countdown using Bukkit sound names.
 - **Easy configuration** – Define countdowns in YAML, customize messages, and reload instantly - no coding required.
 - **GUI sound editor** – Set or disable start/end sounds directly from the in-game editor with validation.
 - **Translation variables** – You can keep message text in `messages.yml` and reference it from `countdowns.yml` with the `{translate:key.path}` token. This lets you centralize translations and makes resetting `countdowns.yml` safe because messages are pulled from `messages.yml` at runtime.
- **Per-player countdowns** – Every player starts and finishes their own timer (`scope: PLAYER`). Ideal for cooldowns, kit timers and personal events; `{player}` works in end commands.
- **Audience scoping** – Show a countdown only to players with a permission and/or in specific worlds.
- **Permission control** – Limit who can see or manage each countdown.
- **PlaceholderAPI support** – Use countdown placeholders in any plugin or message.

<iframe width="560" height="315" src="https://www.youtube-nocookie.com/embed/r12mMkx4F9U" title="YouTube video player" frameborder="0" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share" allowfullscreen></iframe>

---

## Example: Custom Countdown

Want a countdown for a special event? Just add it to `countdowns.yml`:

````yaml
countdowns:
  event_launch:
    type: FIXED_DATE
    target: "2026-02-01 18:00"
    running: true

    display:
      types:
        - ACTION_BAR
        - TITLE
      update-interval: 1
      visibility: "all"

    messages:
      format: "<gold>Event Launch</gold> <gray>in</gray> <aqua>{formatted}</aqua>"
      start: "<green>The event countdown has started!</green>"
      end: "<gold>🎉 The event has begun! </gold>"

    commands:
      end:
        - "broadcast <gold>The event is live!</gold>"

    zone: "UTC"
````

**Tip:** Use `/countdown create <name> <date|duration|manual|recurring>` to make new countdowns in-game!

![New year countdown](https://i.ibb.co/7tg3Tgz9/image.png)

**New in 2.1.0 - per-player timers and audience scoping**

![Per-player cooldown as boss bar and action bar](https://raw.githubusercontent.com/ez-plugins/EzCountdown/main/docs/images/per-player-timer.jpg)
![Boss bar shown only in the Nether](https://raw.githubusercontent.com/ez-plugins/EzCountdown/main/docs/images/world-scoped-bossbar.jpg)
![GUI editor with the per-player scope toggle](https://raw.githubusercontent.com/ez-plugins/EzCountdown/main/docs/images/editor-scope-toggle.jpg)

---

## Quick Start

1. Drop `EzCountdown.jar` into your `plugins/` folder and start the server.
2. Edit `plugins/EzCountdown/countdowns.yml` to define your custom countdowns.
3. Use `/countdown list` to see active timers.
4. Reload changes instantly with `/countdown reload`.

---

## Commands & Permissions

| Command | Description | Permission |
| --- | --- | --- |
| `/countdown create <name> <date\|duration\|manual\|recurring>` | Create a countdown. | `ezcountdown.admin` |
| `/countdown start <name> [player]` | Start a countdown (or a player's own copy of a per-player countdown). | `ezcountdown.admin` (`ezcountdown.player.start` for your own copy) |
| `/countdown stop <name> [player]` | Stop a countdown (or a player's own copy). | `ezcountdown.admin` (`ezcountdown.player.stop` for your own copy) |
| `/countdown delete <name>` | Delete a countdown. | `ezcountdown.admin` |
| `/countdown list` | List countdowns. | `ezcountdown.use` |
| `/countdown info <name>` | Show countdown details. | `ezcountdown.use` |
| `/countdown reload` | Reload configuration files. | `ezcountdown.admin` |

---

## Countdown Types

- **Fixed Date** – Counts down to a specific date/time.  
  Example: `/countdown create launch 2026-02-01 18:00`
- **Duration** – Runs for a set time (e.g., 2h).  
  Example: `/countdown create sale duration 2h`
- **Manual** – Timer starts only when triggered.  
  Example: `/countdown create flashsale manual 15m`
- **Recurring** – Repeats at set intervals (e.g., every week).  
- **Recurring** – Repeats yearly on the same month/day/time.  
  Example: `/countdown create festival recurring 12 31 23:59`

---

## Display Types

- **ACTION_BAR** – Subtle, always-on timer above the hotbar.
- **BOSS_BAR** – Dramatic bar at the top of the screen.
- **TITLE** – Large center-screen titles for big moments.
- **CHAT** – Periodic chat messages.
- **SCOREBOARD** – Sidebar timer for ongoing events.

**Mix and match display types per countdown!**

---

## Advanced Features

- **Teleport players** at countdown start/end using named locations.
- **Firework shows** for celebration moments.
- **Custom messages and commands** for every countdown event.
- **Per-player timers** with `scope: PLAYER`, shown only to the player who started them.
- **World and permission audiences** via `display.worlds` and `display.visibility`.
- **PlaceholderAPI** – Use `%ezcountdown_<name>_formatted%` and more in any plugin.

---

## Locations & Fireworks

- Set teleport locations: `/ezcd locations add <name>`
- Configure fireworks and teleports in `countdowns.yml` under `teleport:` and `firework:` sections.

---

## PlaceholderAPI

Use these placeholders anywhere PlaceholderAPI is supported:

- `%ezcountdown_<name>_formatted%`
- `%ezcountdown_<name>_days%`
- `%ezcountdown_<name>_hours%`
- `%ezcountdown_<name>_minutes%`
- `%ezcountdown_<name>_seconds%`

---

## Per-player countdowns & audiences

````yaml
countdowns:
  personal_cooldown:
    type: DURATION
    scope: PLAYER          # every player runs their own copy
    duration: 30s
    display:
      types: [ACTION_BAR, BOSS_BAR]
    commands:
      end:
        - "msg {player} Your cooldown is over!"

  nether_event:
    type: DURATION
    duration: 10m
    display:
      types: [BOSS_BAR]
      visibility: "events.nether"   # permission needed to see it
      worlds: [world_nether]        # only shown in these worlds
````

Players start their own copy with `/countdown start personal_cooldown` (needs `ezcountdown.player.start`).

---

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

---

**Make your next event legendary, create custom countdowns for anything, anytime!**

[![Try the other Minecraft plugins in the EzPlugins series](https://i.ibb.co/PzfjNjh0/ezplugins-try-other-plugins.png)](https://modrinth.com/collection/Q98Ov6dA)