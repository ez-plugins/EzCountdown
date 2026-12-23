package com.skyblockexp.ezcountdown.display.dialog;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.api.model.CountdownType;
import com.skyblockexp.ezcountdown.display.DisplayType;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class DialogDisplayTest {

    private ServerMock server;

    @BeforeEach
    public void mockServer() throws Exception {
        // Earlier tests may have left a plain Mockito server behind.
        var field = org.bukkit.Bukkit.class.getDeclaredField("server");
        field.setAccessible(true);
        field.set(null, null);
        server = MockBukkit.mock();
    }

    @AfterEach
    public void unmockServer() {
        MockBukkit.unmock();
    }

    /** Records what would be sent; MockBukkit cannot build real dialogs. */
    private static final class Recording extends DialogDisplay {
        final List<String> shown = new ArrayList<>();

        Recording(boolean live) {
            super(live);
        }

        @Override
        void showDialogToPlayer(Player player, Countdown countdown, String message) {
            shown.add(message);
        }
    }

    private Countdown countdown() {
        Countdown c = new Countdown("dialog", CountdownType.DURATION, EnumSet.of(DisplayType.DIALOG), 1, null,
                "{formatted}", "", "", List.of(), ZoneId.of("UTC"));
        c.setTargetInstant(Instant.now().plusSeconds(60));
        return c;
    }

    @Test
    public void staticDialogIsSentOncePerRun() {
        server.addPlayer("viewer");
        var display = new Recording(false);
        Countdown c = countdown();
        display.display(c, "10s", 10);
        display.display(c, "9s", 9);
        assertEquals(List.of("10s"), display.shown);

        c.setTargetInstant(Instant.now().plusSeconds(120));
        display.display(c, "2m", 120);
        assertEquals(List.of("10s", "2m"), display.shown);
    }

    @Test
    public void liveDialogTicksUntilItIsReleased() {
        Player player = server.addPlayer("viewer");
        var display = new Recording(true);
        Countdown c = countdown();
        display.display(c, "10s", 10);
        display.display(c, "10s", 10);
        display.display(c, "9s", 9);
        assertEquals(List.of("10s", "9s"), display.shown);

        display.release(player.getUniqueId());
        display.display(c, "8s", 8);
        assertEquals(List.of("10s", "9s"), display.shown);
    }
}
