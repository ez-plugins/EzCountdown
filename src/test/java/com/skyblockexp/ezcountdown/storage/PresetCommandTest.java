package com.skyblockexp.ezcountdown.storage;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.test.MockBukkitTestBase;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.*;

public class PresetCommandTest extends MockBukkitTestBase {

    private PlayerMock admin() {
        return (PlayerMock) addWithPermission("admin", "ezcountdown.admin");
    }

    private Countdown get(String name) {
        return manager.getCountdown(name).orElseThrow();
    }

    @Test
    public void durationPresetIsCreatedStartedAndSaved() {
        admin().performCommand("countdown preset drop_party");

        assertTrue(get("drop_party").isRunning());
        assertEquals(600, get("drop_party").getDurationSeconds());
        manager.load();
        assertEquals("<gold>Drop party</gold>", get("drop_party").getConfiguredDisplayName());
        assertFalse(get("drop_party").getEventSettings().description().isEmpty());
    }

    @Test
    public void everyBundledPresetLoads() {
        PlayerMock admin = admin();
        for (String id : new String[] {"drop_party", "restart", "season_launch"}) {
            admin.performCommand("countdown preset " + id);
            assertTrue(manager.getCountdown(id).isPresent(), id);
        }
    }

    @Test
    public void restartPresetWaitsForStart() {
        admin().performCommand("countdown preset restart");

        assertFalse(get("restart").isRunning());
        assertTrue(get("restart").getEndCommands().contains("restart"));
    }

    @Test
    public void nameAndDurationCanBeGiven() {
        PlayerMock admin = admin();
        admin.performCommand("countdown preset drop_party friday 30m");
        admin.performCommand("countdown preset drop_party 2h");

        assertEquals(1800, get("friday").getDurationSeconds());
        assertEquals(7200, get("drop_party").getDurationSeconds());
    }

    @Test
    public void existingCountdownIsNotReplaced() {
        PlayerMock admin = admin();
        admin.performCommand("countdown preset drop_party");
        admin.performCommand("countdown preset drop_party 2h");
        admin.performCommand("countdown preset drop_party drop_party 2h");

        assertEquals(600, get("drop_party").getDurationSeconds());
    }

    @Test
    public void playersWithoutCreatePermissionAreRefused() {
        ((PlayerMock) addPlayer("plain")).performCommand("countdown preset drop_party");

        assertTrue(manager.getCountdown("drop_party").isEmpty());
    }

    @Test
    public void ownersCanAddPresetsAndBrokenOnesCreateNothing() throws Exception {
        File file = new File(plugin.getDataFolder(), "presets.yml");
        Files.writeString(file.toPath(), """
                presets:
                  quick:
                    type: DURATION
                    duration: "1m"
                  broken:
                    type: DURATION
                    duration: "soon"
                """);
        PlayerMock admin = admin();
        admin.performCommand("countdown preset quick");
        admin.performCommand("countdown preset broken");

        assertTrue(manager.getCountdown("quick").isPresent());
        assertTrue(manager.getCountdown("broken").isEmpty());
    }
}
