package com.skyblockexp.ezcountdown.hub;

import com.skyblockexp.ezcountdown.api.event.CountdownEndEvent;
import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.api.model.CountdownType;
import com.skyblockexp.ezcountdown.api.model.EventSettings;
import com.skyblockexp.ezcountdown.display.DisplayType;
import com.skyblockexp.ezcountdown.test.MockBukkitTestBase;
import org.bukkit.Location;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class HubFeaturesTest extends MockBukkitTestBase {

    private Countdown countdown(String name, long seconds) {
        Countdown c = new Countdown(name, CountdownType.DURATION, EnumSet.of(DisplayType.ACTION_BAR), 1, null,
                "{formatted}", "", "", List.of(), ZoneId.of("UTC"));
        c.setDurationSeconds(seconds);
        c.setRunning(true);
        return c;
    }

    private PlayerMock player(String name) {
        return (PlayerMock) addPlayer(name);
    }

    @Test
    public void adminSetsAndRemovesTheLocationInGame() {
        PlayerMock admin = (PlayerMock) addWithPermission("admin", "ezcountdown.admin");
        PlayerMock plain = player("plain");
        Countdown party = countdown("party", 100);
        manager.createCountdown(party);

        // MockBukkit has no dialog API, and perform() redraws the screen afterwards.
        plugin.getConfig().set("hub.style", "chat");

        registry.hub().perform(plain, "setloc party");
        assertNull(party.getEventSettings().location());

        registry.hub().perform(admin, "setloc party");
        assertEquals("event_party", party.getEventSettings().location());
        assertNotNull(registry.locations().getLocation("event_party"));
        manager.load();
        assertEquals("event_party", manager.getCountdown("party").orElseThrow().getEventSettings().location());

        registry.hub().perform(admin, "clearloc party");
        assertNull(registry.locations().getLocation("event_party"));
        assertNull(manager.getCountdown("party").orElseThrow().getEventSettings().location());
    }

    @Test
    public void finishedEventIsListedAsLiveAndCanBeJoinedOnce() {
        PlayerMock player = player("joiner");
        Countdown party = countdown("party", 100);
        manager.createCountdown(party);
        Location spot = player.getLocation().clone().add(50, 0, 50);
        registry.locations().setLocation("spot", spot);
        party.setEventSettings(new EventSettings(List.of("Bring friends"), "spot", null,
                List.of("say {player}"), false, null));

        assertFalse(registry.hub().join(player, "party"));
        registry.liveEvents().onEnd(new CountdownEndEvent(party));
        party.setRunning(false);

        HubEntry entry = registry.hub().find(player, "party").orElseThrow();
        assertEquals(HubEntry.Kind.LIVE, entry.kind());
        assertTrue(registry.hub().join(player, "party"));
        assertEquals(spot.getBlockX(), player.getLocation().getBlockX());
    }

    @Test
    public void alwaysRemindMeSurvivesTheRunButNotDeletion() {
        PlayerMock player = player("fan");
        Countdown party = countdown("party", 700);
        manager.createCountdown(party);

        registry.hub().toggleAlways(player, "party");
        registry.reminders().onEnd(new CountdownEndEvent(party));

        assertTrue(registry.reminders().isAlways("party", player.getUniqueId()));
        assertEquals(1, registry.reminders().waiting("party"));
        manager.deleteCountdown("party");
        assertEquals(0, registry.reminders().waiting("party"));
    }

    @Test
    public void listIsGroupedAndHiddenCountdownsAreLeftOut() {
        PlayerMock player = player("reader");
        manager.createCountdown(countdown("soon", 60));
        Countdown secret = countdown("secret", 60);
        secret.setEventSettings(new EventSettings(List.of(), null, null, List.of(), true, null));
        manager.createCountdown(secret);

        HubScreen screen = registry.hub().listScreen(player);

        assertNull(screen.buttons().get(0).command(), "a group header comes first");
        assertTrue(screen.buttons().stream().anyMatch(b -> "show soon".equals(b.command())));
        assertTrue(screen.buttons().stream().noneMatch(b -> "show secret".equals(b.command())));
    }

    @Test
    public void eventSectionSurvivesSaveAndLoad() {
        Countdown party = countdown("party", 100);
        EventSettings settings = new EventSettings(List.of("Line one", "Line two"), "arena", 90L,
                List.of("give {player} diamond"), false, "minecraft:block.note_block.pling");
        party.setEventSettings(settings);
        manager.createCountdown(party);

        manager.save();
        manager.load();

        assertEquals(settings, manager.getCountdown("party").orElseThrow().getEventSettings());
    }

    @Test
    public void clickIdsAreStableAndRejectUnknownValues() {
        ClickKeys keys = new ClickKeys(() -> "Close");

        assertEquals(keys.path("show a"), keys.path("show a"));
        assertNotEquals(keys.path("show a"), keys.path("show b"));
        assertEquals("show a", keys.command(keys.path("show a")).orElseThrow());
        assertTrue(keys.command("hub/999").isEmpty());
        assertTrue(keys.command("hub/x").isEmpty());
    }
}
