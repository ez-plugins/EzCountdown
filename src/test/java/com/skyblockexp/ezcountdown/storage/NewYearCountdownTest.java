package com.skyblockexp.ezcountdown.storage;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.display.title.TitleDisplay;
import com.skyblockexp.ezcountdown.test.MockBukkitTestBase;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.*;

public class NewYearCountdownTest extends MockBukkitTestBase {

    private Countdown newYear() {
        return manager.getCountdown("new_year").orElseThrow();
    }

    @Test
    public void shipsSwitchedOffAndStartsWithOneCommand() {
        assertFalse(newYear().isRunning());
        assertEquals(10, newYear().getTitleFromSeconds());

        ((PlayerMock) addWithPermission("admin", "ezcountdown.admin")).performCommand("countdown start new_year");

        assertTrue(newYear().isRunning());
        manager.load();
        assertEquals(10, newYear().getTitleFromSeconds());
    }

    @Test
    public void titleOnlyShowsForTheLastSeconds() {
        PlayerMock player = (PlayerMock) addPlayer("viewer");
        TitleDisplay display = new TitleDisplay();

        display.display(newYear(), "early", 11);
        assertNull(player.nextTitle());

        display.display(newYear(), "late", 10);
        assertNotNull(player.nextTitle());
    }
}
