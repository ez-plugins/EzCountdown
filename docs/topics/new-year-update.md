# EzCountdown 2.3.0: the New Year countdown is ready

**Requires Paper or Spigot 1.18 or newer and Java 17+.** It does not run on Minecraft 1.17 or older.

![Title countdown from five to zero followed by fireworks](https://raw.githubusercontent.com/ez-plugins/EzCountdown/main/docs/images/launch-countdown.gif)

A big title counts down the last 10 seconds, then fireworks go off at midnight. Until then a boss bar shows how long is left.

## Set it up in under a minute

1. In `plugins/EzCountdown/countdowns.yml`, set `timezone` under `new_year` to yours, for example `Europe/Amsterdam`.
2. Run `/countdown reload`.
3. Run `/countdown start new_year`.

Fireworks go off at world spawn. To move them, stand where you want them and run `/countdown location add spawn`.

**Updating from an older version?** Your `countdowns.yml` is kept as it is. Copy the `new_year` block from the [default file](https://github.com/ez-plugins/EzCountdown/blob/main/src/main/resources/countdowns.yml) under `countdowns:`, then follow the steps above.

## Also in 2.3.0

- `/countdown preset` creates a drop party, restart warning or season launch without editing YAML.
- Edit event settings in the in-game editor.
- Security fix: `/countdown gui` now requires the admin permission. Update soon.

[Download on Modrinth](https://modrinth.com/plugin/ezcountdown) · [Hangar](https://hangar.papermc.io/EzPlugins/EzCountdown) · [GitHub](https://github.com/ez-plugins/EzCountdown/releases) · [Discord](https://discord.gg/yWP95XfmBS)
