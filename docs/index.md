---
title: Home
layout: home
nav_order: 1
---

# EzCountdown

**Requires Paper or Spigot 1.18 or newer and Java 17+.** It does not run on Minecraft 1.17 or older.

[![CI](https://github.com/ez-plugins/EzCountdown/actions/workflows/ci.yml/badge.svg)](https://github.com/ez-plugins/EzCountdown/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/ez-plugins/EzCountdown)](https://github.com/ez-plugins/EzCountdown/releases)
[![License](https://img.shields.io/github/license/ez-plugins/EzCountdown)](https://github.com/ez-plugins/EzCountdown/blob/main/LICENSE)

A feature-rich countdown plugin for Paper/Spigot servers. Create countdowns for events, launches, maintenance windows, and more  -  all configurable from YAML with no coding required.

## Features

- **Four countdown modes**  -  fixed date, duration, manual, and recurring (yearly or clock-aligned).
- **Six display types**  -  action bar, boss bar, title, chat, scoreboard, and dialog (Paper 1.21.7+).
- **Event hub**  -  players browse upcoming events with `/countdown events`, set reminders, and join at the location when one starts.
- **Per-player countdowns**  -  every player starts and finishes their own timer (`scope: PLAYER`), perfect for cooldowns, kit timers and personal events.
- **Audience scoping**  -  show any countdown only to players with a permission and/or in specific worlds.
- **PlaceholderAPI support**  -  expose countdown values to scoreboards, holograms, and other plugins.
- **Discord webhooks**  -  post start/end notifications to a Discord channel.
- **In-game GUI**  -  manage countdowns visually without editing YAML.
- **Firework shows**  -  trigger configurable firework displays on start or end.
- **Start/end sounds**  -  optionally play configurable Bukkit sounds when countdowns start or finish.
- **Teleport actions**  -  move all online players to a named location when a countdown starts or ends.
- **Console commands on end**  -  run any command when a countdown completes.
- **Developer API**  -  create, start, stop, listen to countdown events, and send per-player notifications from other plugins.

## Quick Start

1. Drop `EzCountdown.jar` into your `plugins/` folder and start the server.
2. Create your first countdown:

   ```
   /countdown create new_year_party 2027-01-01 00:00
   ```

3. The countdown starts automatically and shows on the action bar using defaults from `config.yml`.
4. Edit `plugins/EzCountdown/countdowns.yml` to configure displays, messages, and end commands.
5. Reload without restarting:

   ```
   /countdown reload
   ```

## Compatibility

| Requirement | Minimum version |
|---|---|
| Minecraft / server software | Paper or Spigot **1.18** (or any fork) |
| Java | **17** |
| Dialog display | Paper **1.21.7** (gracefully skipped on older builds) |
| PlaceholderAPI | Any compatible build (soft dependency) |

> **Server owners**: download the release jar from [GitHub Releases](https://github.com/ez-plugins/EzCountdown/releases). Java 17 and Paper/Spigot 1.18 or newer are all you need.
>
> **Plugin developers**: add EzCountdown as a `provided` dependency and compile your plugin against Java 17 or newer.

## Documentation

| Section | Description |
|---|---|
| [Tutorials](tutorials/) | Step-by-step guides: create your first countdown, set up recurring announcements |
| [Server Owners](server-owners) | Install, commands, permissions, configuration reference |
| [Features](feature/) | Countdown types, displays, Discord, fireworks, teleports, and more |
| [Developer API](api/) | Java API, events, and models for plugin developers |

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
