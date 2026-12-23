package com.skyblockexp.ezcountdown.storage;

import com.skyblockexp.ezcountdown.manager.CountdownDefaults;
import com.skyblockexp.ezcountdown.display.DisplayType;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class YamlCountdownStorageKeepsSectionsTest {

    @Test
    public void savingKeepsTeleportAndFireworkSettings(@TempDir Path dir) throws Exception {
        File file = dir.resolve("countdowns.yml").toFile();
        Files.writeString(file.toPath(), """
                countdowns:
                  party:
                    type: DURATION
                    duration: 60s
                    teleport:
                      end: arena
                      only_reminded: true
                    firework:
                      end:
                        location: arena
                        count: 3
                """);
        CountdownDefaults defaults = new CountdownDefaults(EnumSet.of(DisplayType.ACTION_BAR), 1, null,
                "{formatted}", "", "", true, ZoneId.of("UTC"));
        YamlCountdownStorage storage = new YamlCountdownStorage(defaults, file, java.util.logging.Logger.getLogger("test"));

        storage.saveCountdowns(storage.loadCountdowns());

        YamlConfiguration saved = YamlConfiguration.loadConfiguration(file);
        assertEquals("arena", saved.getString("countdowns.party.teleport.end"));
        assertTrue(saved.getBoolean("countdowns.party.teleport.only_reminded"));
        assertEquals(3, saved.getInt("countdowns.party.firework.end.count"));
    }

    @Test
    public void displayNameSurvivesSaveAndLoad(@TempDir Path dir) throws Exception {
        File file = dir.resolve("countdowns.yml").toFile();
        Files.writeString(file.toPath(), """
                countdowns:
                  party:
                    display-name: "<aqua>Drop party</aqua>"
                    type: DURATION
                    duration: 60s
                """);
        CountdownDefaults defaults = new CountdownDefaults(EnumSet.of(DisplayType.ACTION_BAR), 1, null,
                "{formatted}", "", "", true, ZoneId.of("UTC"));
        YamlCountdownStorage storage = new YamlCountdownStorage(defaults, file, java.util.logging.Logger.getLogger("test"));

        storage.saveCountdowns(storage.loadCountdowns());

        assertEquals("<aqua>Drop party</aqua>", storage.loadCountdowns().iterator().next().getDisplayName());
    }
}
