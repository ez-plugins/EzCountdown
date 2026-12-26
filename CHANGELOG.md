# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [2.3.0] - 2026-12-26

### Added

- **New Year countdown** - fresh installs get a `new_year` countdown in `countdowns.yml`, switched off: boss bar, a title for the last 10 seconds and fireworks at midnight. Start it with `/countdown start new_year`. Existing installs keep their own `countdowns.yml`.
- **Late titles** - `display.title.from` shows the title only for the last stretch, for example `10s`.
- Fireworks at a location named `spawn` use the main world's spawn point until you set one.
- **Event presets** - `/countdown preset <preset> [name] [duration]` creates a countdown from `presets.yml`. Bundled: `drop_party`, `restart`, `season_launch`.
- **Event settings in the GUI** - a new button in the countdown editor edits the display name, description, join location, join window, rewards, reminder sound and hidden flag.

### Security

- `/countdown gui` could be opened by any player, who could then start, stop and edit countdowns. The GUI and every click in it now require the create permission (default `ezcountdown.admin`).

### Fixed

- **GUI edits lost settings** - editing messages, display types, end commands or auto restart reset the boss bar style and clock alignment, and some of these also removed sounds and auto restart.
- **Docs** - end commands are documented as `commands.end` (not `commands_on_end`), and the default setting keys in the configuration page are corrected.

### Changed

- Releases are only marked compatible with Minecraft 1.18 and newer on Modrinth.
- Date examples use 2027.

## [2.2.0] - 2026-12-23

### Added

- **Display names** - optional `display-name` per countdown, shown to players in the hub, dialog, reminders and `{name}`. Without it the id is made readable (`kit_cooldown` is shown as "Kit cooldown").
- **Event hub** - `/countdown events` lists the countdowns a player can see (a dialog on Paper 1.21.7+, clickable chat elsewhere), with per-player start/stop.
- **Reminders** - "Remind me" in the hub or `/countdown remind <name>`; `reminders` section in `config.yml`; optional `teleport.only_reminded`.
- **Event details** - `event` section per countdown: description, location, join window, rewards, reminder sound, hidden.
- **Joining** - "Happening now" with a Join button, location set in game (`/countdown eventlocation` or the hub), rewards for showing up.
- **Hub options** - `hub` section in `config.yml`: day grouping, scheduled events, live updating, chat or dialog, button switches.
- **Always remind me**, plus optional reminder sound and title.
- **Ticking dialog** - optional `display.dialog.live` in `config.yml`.
- **Pause menu button** - optional data pack (Minecraft 1.21.9+), attached to the GitHub release as `ezcountdown-menu-datapack.zip`.

### Changed

- `{name}` in countdown messages now shows the display name ("Kit cooldown") instead of the id (`kit_cooldown`).
- Several countdowns on the action bar are now shown side by side instead of replacing each other.
- A `DIALOG` countdown opens once per run, showing the time at that moment, instead of being re-sent on every text change.

### Fixed

- **Flashing displays** - the dialog reopened every second (also after being closed), the scoreboard sidebar was rebuilt on every refresh, titles faded in again on every update, and two action bar countdowns alternated.
- **Lost settings** - saving `countdowns.yml` deleted `teleport` and `firework` sections.

### Tested on

Paper 26.4.1: the event hub as a dialog and as chat, the pause menu button, joining with a reward, setting an event location in game, and the ticking dialog.

### Known limitations

- Reminder sounds and titles, rewards on arrival and scheduled events in the hub are not yet tested in game; Spigot, Folia and older versions are not tested either.
- Per-player timers are not persisted; running copies are lost on restart or `/countdown reload`.

## [2.1.0] - 2026-12-19

### Added

- **Per-player countdowns** - `scope: PLAYER` (`/countdown create <name> duration <time> --scope player`) turns a `DURATION` or `MANUAL` countdown into a template. Each player runs their own copy with `/countdown start <name> [player]` / `/countdown stop <name> [player]`; displays, sounds, start/end messages and teleports reach only that player, and `{player}` is available in end commands. New permissions `ezcountdown.player.start` / `ezcountdown.player.stop` (default `false`) let players manage their own copy.
- **Per-player placeholders** - `%ezcountdown_<name>_...%` resolves the requesting player's own copy of a PLAYER-scope countdown (`0` when they have none running).
- **World audience** - `display.worlds` (and `--world <name>` on create) shows a countdown only to players currently in the listed worlds. `--permission <node>` on create sets the existing `display.visibility` permission.
- **Audience in `/countdown info` and the GUI editor** - info now lists scope, permission and worlds; the editor has new buttons for the visibility permission, audience worlds and the per-player scope toggle.
- **Docs** - new [Per-player countdowns & audience](docs/feature/player_countdowns.md) page; README and listings now link the other EzPlugins.

### Changed

- Start/end messages, start/end sounds and teleports of a countdown with an audience restriction (permission, worlds or target players) now only reach players who can see it. Unrestricted countdowns behave as before.
- Editor actions that rebuild a countdown (messages, display types, commands, auto-restart) now keep its scope and audience worlds.
- Messages added in newer releases now fall back to the defaults bundled in the jar when an existing `messages.yml` does not contain them yet, instead of showing blank text. Your own wording is never overwritten.

### Fixed

- **End commands ran twice** - a countdown could fire its end commands, messages and sounds a second time one second after finishing, because expiry is detected on whole seconds and the old target was mistaken for a rescheduled run. Found while testing on Paper 26.4.1.
- **Blank chat lines in the GUI editor and some commands** - the `gui.*` feedback messages and a few `commands.*` messages (`create.invalid-args`, `invalid-timezone`, `invalid-missed-run-policy`, `gui.*`, `location.no-permission`) were missing from `messages.yml`, so players saw an empty line. They are defined now, and a unit test fails if code references a message key that is not in the bundled `messages.yml`.
- `/countdown info` no longer prints a misleading `Running: false` for per-player templates.

### Screenshots

- ![Per-player timer](docs/images/per-player-timer.jpg)
- ![World-scoped boss bar](docs/images/world-scoped-bossbar.jpg)
- ![GUI editor scope toggle](docs/images/editor-scope-toggle.jpg)

### Tested on

Paper 26.4.1 (Java 25): per-player start/stop, boss bar and action bar delivery, end commands with `{player}`, world and permission audience, and the new GUI editor buttons.

### Known limitations

- Per-player timers are not persisted; running copies are lost on restart or `/countdown reload`.

## [2.0.3] - 2026-12-14

### Changed

- **Minecraft 26.4 support** - CI Paper/Folia smoke tests now target the latest MC 26.4 builds (Java 25) instead of 26.1 (Folia uses 26.3, its latest release).

### Fixed

- **Flaky GUI editor unit tests** - `DisplayEditorUnitTest` and `CommandsEditorUnitTest` now unmock any leaked MockBukkit server before creating a new one, avoiding intermittent "Cannot redefine singleton Server" failures.

## [2.0.2] - 2026-07-07

### Added

- **Placeholder formatted output regression tests** - added unit coverage in `EzCountdownPlaceholderExpansionUnitTest` to verify `%ezcountdown_<name>_formatted%` honors `display.time-format.hide-leading-zeros` for both enabled and disabled configurations.
- **Optional countdown start/end sounds** - countdowns can now define `sounds.start` and `sounds.end` with Bukkit `Sound` enum names in `countdowns.yml`.
- **GUI sound editors** - the in-game editor now includes dedicated actions to configure and validate start/end sounds, including `none` to disable either sound.

### Changed

- **Runtime start/end flow** - when a configured start/end sound is valid, EzCountdown now plays it to online players at countdown start/end alongside existing message, teleport, firework, and command actions.

## [2.0.1] - 2026-05-22

### Fixed

- **JitPack build compatibility** - corrected `jitpack.yml` Java selector to `openjdk21` and pinned JitPack install to `./mvnw -B -ntp -DskipTests install` so builds consistently use Java 21 when compiling against `paper-api 1.21.11`.
- **GitHub Actions version drift** - updated workflow actions to current major versions across CI/release publishing (`actions/checkout@v6`, `actions/setup-java@v5`, `actions/cache@v5`, `actions/upload-artifact@v7`).
- **Paper/Folia smoke test resolution for 26.x** - CI smoke jobs now resolve builds from `fill.papermc.io/v3` and correctly include MC `26.1` with Java 25 where required.

### Changed

- **Modrinth release step** - replaced the legacy `Kir-Antipov/mc-publish` action invocation in release workflow with a direct Modrinth v2 API upload path for clearer failure diagnostics and up-to-date version resolution.

## [2.0.0] - 2026-05-30

### Added

- **Folia support** - the plugin now runs on Folia (marked `folia-supported: true` in `plugin.yml`). Folia's `GlobalRegionScheduler` is used automatically when detected at runtime; Paper/Spigot continue to use the Bukkit scheduler.
- **`compat/` package hierarchy** - clean OOP abstraction layer:
  - `compat.platform.PlatformDetector` - detects Folia vs. Paper/Spigot at startup via `RegionizedServer` class presence.
  - `compat.scheduler.SchedulerAdapter` / `TaskHandle` - platform-agnostic scheduler interface (`runTask`, `runTaskTimer`, `runTaskLater`, `runTaskAsync`).
  - `compat.scheduler.BukkitSchedulerAdapter` - `SchedulerAdapter` backed by `BukkitScheduler` (Paper/Spigot).
  - `compat.scheduler.FoliaSchedulerAdapter` - `SchedulerAdapter` backed by `GlobalRegionScheduler` (Folia); only class-loaded when Folia is detected.
  - `compat.scheduler.SchedulerAdapterFactory` - chooses the correct adapter with graceful fallback if Folia classes are missing.
  - `compat.version.ServerVersionUtil` - canonical location for runtime Minecraft version detection (replaces `util.ServerVersionUtil`).
  - `compat.material.MaterialCompat` - canonical location for cross-version material resolution (replaces `util.MaterialCompat`).
- **Startup platform log** - `PluginBootstrap` now logs the active scheduler adapter class on enable (e.g. `Scheduler: BukkitSchedulerAdapter`).

### Changed

- `util.ServerVersionUtil` and `util.MaterialCompat` are now `@Deprecated` delegation stubs that forward to their canonical `compat.*` counterparts; they will be removed in a future release.
- All internal scheduler usages (`CountdownManager`, `FireworkShowManager`, `PatternScheduler`, `ChatInputListener`, all `listener.actions.*` GUI action classes, `SpigotIntegration`, `SpigotUpdateChecker`) now go through `SchedulerAdapter` instead of `Bukkit.getScheduler()` / `BukkitRunnable` directly.
- **Scoreboard API modernised** - `ScoreboardDisplay` now delegates to `compat.scoreboard.ScoreboardCompat`. On Paper 1.20.3+ (`Criteria.DUMMY` available) the modern `registerNewObjective(String, Criteria, Component)` overload is used; older builds fall back to the legacy string overload. The deprecated `Scoreboard.resetScores(String)` calls are replaced by objective unregister/re-register via `ScoreboardCompat.resetObjective`.
- **Title API modernised** - `TitleDisplay` now delegates to `compat.title.TitleCompat`. On Paper 1.18+ the Adventure `Player.showTitle(Title)` / `Player.clearTitle()` APIs are preferred over the deprecated `sendTitle(String...)` / `resetTitle()`. `TitleValidator` now also accepts `showTitle` as a valid title capability. A Spigot/legacy string fallback is retained.

- **Per-player notification targeting**  -  `NotificationBuilder.players(Collection<Player>)` restricts a notification to specific players. `EzCountdownApi.sendNotification(Notification, Collection<Player>)` provides an inline alternative without building a `Notification` first.
- **`Countdown.isVisibleTo(Player)`**  -  centralises per-player visibility logic (permission gate + target-player set) in one method; all display handlers now use it instead of duplicated inline checks.
- **`CountdownBuilder.targetPlayers(Collection<Player>)`**  -  restrict a persistent countdown's display to specific players.
- **Developer-friendly exception hierarchy**  -  new `com.skyblockexp.ezcountdown.api.exception` package:
  - `EzCountdownException`  -  base unchecked exception; catch this for all EzCountdown API errors.
  - `CountdownNotFoundException`  -  thrown when referencing a countdown name that does not exist; carries `getCountdownName()`.
  - `DuplicateCountdownException`  -  thrown when creating a countdown whose name already exists; carries `getCountdownName()`.
  - `InvalidConfigurationException`  -  thrown by `NotificationBuilder.build()` and future builder validators when configuration is invalid; replaces the generic `IllegalStateException`.
- **`api-version` bumped to `1.18`** in `plugin.yml`; minimum supported Minecraft version is Paper/Spigot 1.18. Dialog display continues to require Paper 1.21.7+.
- **Broadened Java compatibility** - release JARs now target Java 17 bytecode (previously Java 21), so the plugin runs on Paper 1.18 - 1.20.4 (Java 17) as well as Paper 1.20.5+ (Java 21). The `jdk21` Maven profile also targets Java 17 bytecode.
- **`ServerVersionUtil`** - new utility class (`com.skyblockexp.ezcountdown.util.ServerVersionUtil`) for runtime Minecraft version detection; enables future conditional feature gating without hard API dependencies.
- **Startup guard** - `onEnable` now logs the detected MC and Java version and disables the plugin with a clear error message if the server is too old (MC < 1.18 or Java < 17).

### Changed

- **All display handlers** (`ActionBarDisplay`, `TitleDisplay`, `ChatDisplay`, `BossBarDisplay`, `ScoreboardDisplay`, `DialogDisplay`) use `countdown.isVisibleTo(player)` instead of duplicated inline permission checks.
- **`NotificationBuilder.build()`** now throws `InvalidConfigurationException` (a subclass of `EzCountdownException`) instead of a plain `IllegalStateException`.
- **`ScoreboardDisplay`** catch blocks now include `NoSuchMethodError` so the scoreboard falls back to chat if the String-criteria `registerNewObjective` overload is ever removed in a future Paper build.
- Project version bumped from `1.4.3` to `2.0.0`.

### Fixed

- **DURATION countdown resets to full duration on `/countdown reload`**  -  `resumeRunningCountdowns()` previously called `handler.onStart()`, which always sets `targetInstant` to `now + fullDuration`, discarding the `target_epoch` saved in storage. It now calls `handler.ensureTarget()` instead, which is a no-op when a target is already present. The same guard was added to the legacy fallback path for handler-less countdown types. End-commands that fired once before a reload will no longer fire again unexpectedly due to the countdown silently restarting.

## [1.4.2] - 2026-05-16

### Added

- **Configurable time format**  -  new `display.time-format` section in `config.yml`.
  - `pattern` (default `"{days}d {hours}h {minutes}m {seconds}s"`)  -  customize the token layout used for the `{formatted}` placeholder and `%ezcountdown_<name>_formatted%` PAPI expansion.
  - `hide-leading-zeros` (default `true`)  -  when enabled, leading space-delimited segments whose unit value is zero are suppressed. For example, `0d 0h 5m 3s` is displayed as `5m 3s`.
  - Applies to countdown display messages, discord webhook `{time_left}`, PlaceholderAPI, and the GUI preview action.
  - Hot-reloads with `/countdown reload`.

## [1.4.1] - 2026-05-16

### Fixed

- **Bossbar color/style ignored** - `display.bossbar.color` and `display.bossbar.style` in `countdowns.yml` had no effect; the boss bar always rendered in the default blue/solid style. All four countdown-type handlers (`DurationHandler`, `FixedDateHandler`, `RecurringHandler`, `ManualHandler`) now read these fields from config and pass them to the `Countdown` constructor.

## [1.4.0] - 2026-05-11

### Added

- **Notification API**  -  `EzCountdownApi.sendNotification(Notification)` fires a one-shot ephemeral timed display from any plugin without creating a persistent countdown or touching `countdowns.yml`.
- **`Notification` model**  -  lightweight immutable value object with factory methods `Notification.ofSeconds(long)`, `Notification.of(Duration)`, and a fluent `NotificationBuilder` (display types, format message, start/end messages).
- **`NotificationBuilder`**  -  fluent builder for `Notification`; all fields have sensible defaults (`ACTION_BAR` display, `{formatted}` message); `build()` validates duration > 0.
- **Ephemeral countdown support**  -  `Countdown.isEphemeral()` / `CountdownBuilder.ephemeral(boolean)`; ephemeral countdowns are removed from memory automatically when they end and are never written to storage.

## [1.3.2] - 2026-04-27

### Fixed

- Fixed countdown count edge-case (PR #47).

## [1.3.1] - 2026-03-15

### Added

- Initial public release on GitHub Packages.
- Clock-aligned recurring countdowns (`align_to_clock`, `align_interval`, `missed_run_policy`).
- Timezone support for fixed-date and recurring countdowns.
- Discord webhook integration.
- Firework shows on countdown start/end.
- GUI editor (`/countdown gui`).
- PlaceholderAPI integration.
- Teleport players on start/end.
- Dialog display type.
