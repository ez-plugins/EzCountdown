**Requires Paper or Spigot 1.18 or newer and Java 17+.** It does not run on Minecraft 1.17 or older. Dialog features need Paper 1.21.7+. PlaceholderAPI ready.

**Countdowns your players actually notice**: launches, drop parties, season resets, sales and cooldowns, shown on the boss bar, action bar, title, chat, scoreboard or a native dialog.

![Boss bar, scoreboard and action bar countdowns running together](https://raw.githubusercontent.com/ez-plugins/EzCountdown/main/docs/images/displays.gif)

---

## New Year countdown, ready to start

![Title countdown from five to zero followed by fireworks](https://raw.githubusercontent.com/ez-plugins/EzCountdown/main/docs/images/launch-countdown.gif)

A boss bar counts down to 2027, a big title takes over for the last 10 seconds, and fireworks go off at midnight. On a fresh install of 2.3.0:

1. In `plugins/EzCountdown/countdowns.yml`, set `timezone` under `new_year` to yours.
2. Run `/countdown reload`.
3. Run `/countdown start new_year`.

---

## Highlights

- **Six displays, mix and match** them per countdown. Several action bar timers sit side by side instead of fighting for the line.
- **Four countdown types**: fixed date, duration, manual and recurring (yearly or aligned to the clock).
- **Event hub**: players see what is coming, get reminded and join with one click.
- **Per-player timers** for cooldowns, kits and personal events.
- **Commands, teleports, sounds and fireworks** when a countdown starts or ends.
- **In-game editor** and YAML, with MiniMessage colors.

## Event hub

![Joining a Treasure hunt from the event hub in the pause menu](https://raw.githubusercontent.com/ez-plugins/EzCountdown/main/docs/images/event-hub.gif)

`/countdown events` shows what is coming, grouped into **Happening now**, **Today**, **Coming up** and **Later**. On Paper 1.21.7+ it is a native dialog; elsewhere it is clickable chat. An optional data pack adds an **Upcoming events** button to the pause menu (shown above); download it from the [GitHub release](https://github.com/ez-plugins/EzCountdown/releases).

- **Join**: when an event starts, players teleport to it with one click.
- **Set the spot in game**: stand there and run `/countdown eventlocation set <name>`, or press **Set location here**.
- **Rewards** for players who show up, once per run.
- **Reminders** for one run or every run, with an optional sound and title.
- **Your choice**: descriptions, start times, live updating, grouping and buttons are all configurable.

```yaml
countdowns:
  treasure_hunt:
    display-name: "Treasure hunt"
    type: DURATION
    duration: 1h
    running: true
    event:
      description: ["<gray>Meet at the end of the path.</gray>"]
      join-window: 10m
      rewards: ["give {player} diamond 3"]
```

## Live dialog countdowns

![A dialog counting down once a second](https://raw.githubusercontent.com/ez-plugins/EzCountdown/main/docs/images/live-dialog.gif)

Show a cooldown in a dialog. Set `display.dialog.live: true` in `config.yml` and it ticks while open; closing it keeps it closed.

---

## Quick start

1. Drop the jar into `plugins/` and start the server.
2. Add a countdown to `plugins/EzCountdown/countdowns.yml`:

````yaml
countdowns:
  drop_party:
    display-name: "Drop party"
    type: DURATION
    duration: 30m
    running: false
    display:
      types: [BOSS_BAR, ACTION_BAR]
    messages:
      format: "<yellow>Drop party</yellow> <gray>in</gray> <white>{formatted}</white>"
      end: "<gold>The drop party has started!</gold>"
    commands:
      end:
        - "broadcast Head to the arena!"
    firework:
      end:
        location: arena      # create it in game: /countdown location add arena
        color: yellow
        power: 1
        count: 24
````

3. Run `/countdown reload`, then `/countdown start drop_party`.

## Per-player timers and audiences

````yaml
countdowns:
  kit_cooldown:
    display-name: "Kit cooldown"
    type: DURATION
    scope: PLAYER            # every player runs their own copy
    duration: 45s
    running: false
    display:
      types: [ACTION_BAR, DIALOG]
    commands:
      end:
        - "msg {player} Your kit is ready!"

  nether_event:
    type: DURATION
    duration: 10m
    display:
      types: [BOSS_BAR]
      visibility: "events.nether"   # permission needed to see it
      worlds: [world_nether]        # only shown in these worlds
````

Players start their own copy with `/countdown start kit_cooldown`. Grant them `ezcountdown.player.start`.

![Per-player cooldown as boss bar and action bar](https://raw.githubusercontent.com/ez-plugins/EzCountdown/main/docs/images/per-player-timer.jpg)
![Boss bar shown only in the Nether](https://raw.githubusercontent.com/ez-plugins/EzCountdown/main/docs/images/world-scoped-bossbar.jpg)

## In-game editor

![GUI editor with the per-player scope toggle](https://raw.githubusercontent.com/ez-plugins/EzCountdown/main/docs/images/editor-scope-toggle.jpg)

## Commands and permissions

| Command | What it does | Permission |
| --- | --- | --- |
| `/countdown create <name> <yyyy-MM-dd HH:mm>` | Count down to a date | `ezcountdown.admin` |
| `/countdown create <name> duration\|manual <time>` | Run for a set time (manual waits for start) | `ezcountdown.admin` |
| `/countdown create <name> recurring <month> <day> <HH:mm>` | Repeat every year | `ezcountdown.admin` |
| `/countdown start\|stop <name> [player]` | Start or stop a countdown | `ezcountdown.admin` |
| `/countdown delete <name>` | Delete a countdown | `ezcountdown.admin` |
| `/countdown gui` | Open the in-game editor | `ezcountdown.admin` |
| `/countdown events` | Browse upcoming events | `ezcountdown.use` |
| `/countdown remind <name> [always]` | Toggle a reminder for yourself | `ezcountdown.use` |
| `/countdown eventlocation <set\|clear> <name>` | Where players join an event | `ezcountdown.admin` |
| `/countdown list, info <name>` | See what is configured | `ezcountdown.use` |
| `/countdown location add\|delete <name>` | Manage teleport and firework spots | `ezcountdown.location.add / .delete` |
| `/countdown reload` | Reload the config files | `ezcountdown.admin` |

`ezcountdown.player.start` and `ezcountdown.player.stop` let players run their own copy of a per-player countdown.

## Placeholders

`%ezcountdown_<name>_formatted%`, `_days%`, `_hours%`, `_minutes%`, `_seconds%`

## Video

<iframe width="560" height="315" src="https://www.youtube-nocookie.com/embed/r12mMkx4F9U" title="EzCountdown video" frameborder="0" allow="encrypted-media; picture-in-picture" allowfullscreen></iframe>

## Help

Questions or bugs: [EzPlugins Discord](https://discord.gg/yWP95XfmBS) · [GitHub](https://github.com/ez-plugins/EzCountdown)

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

[![Try the other Minecraft plugins in the EzPlugins series](https://i.ibb.co/PzfjNjh0/ezplugins-try-other-plugins.png)](https://modrinth.com/collection/Q98Ov6dA)
