package com.skyblockexp.ezcountdown.hub;

import com.skyblockexp.ezcountdown.api.event.CountdownEndEvent;
import com.skyblockexp.ezcountdown.api.event.CountdownTickEvent;
import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.api.model.CountdownScope;
import com.skyblockexp.ezcountdown.api.model.CountdownType;
import com.skyblockexp.ezcountdown.display.DisplayType;
import com.skyblockexp.ezcountdown.test.MockBukkitTestBase;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class EventHubTest extends MockBukkitTestBase {

    private Countdown countdown(String name, long seconds, String permission) {
        Countdown c = new Countdown(name, CountdownType.DURATION, EnumSet.of(DisplayType.ACTION_BAR), 1, permission,
                "{formatted}", "", "", List.of(), ZoneId.of("UTC"));
        c.setDurationSeconds(seconds);
        c.setRunning(true);
        return c;
    }

    private List<String> names(List<HubEntry> entries) {
        return entries.stream().map(HubEntry::name).toList();
    }

    private String drain(PlayerMock player) {
        StringBuilder all = new StringBuilder();
        for (String line = player.nextMessage(); line != null; line = player.nextMessage()) all.append(line).append('\n');
        return all.toString();
    }

    @Test
    public void listsRunningVisibleCountdownsSoonestFirst() {
        var player = addPlayer("viewer");
        manager.createCountdown(countdown("later", 500, null));
        manager.createCountdown(countdown("sooner", 100, null));
        manager.createCountdown(countdown("secret", 50, "some.other.permission"));
        Countdown stopped = countdown("stopped", 60, null);
        stopped.setRunning(false);
        manager.createCountdown(stopped);

        assertEquals(List.of("sooner", "later"), names(registry.hub().entries(player)));
    }

    @Test
    public void perPlayerTimerNeedsPermissionAndOffersStartThenStop() {
        var plain = addPlayer("plain");
        var allowed = addWithPermission("allowed", HubModel.SELF_START);
        allowed.addAttachment(plugin, HubModel.SELF_STOP, true);
        Countdown kit = countdown("kit", 30, null);
        kit.setScope(CountdownScope.PLAYER);
        manager.createCountdown(kit);

        assertTrue(registry.hub().entries(plain).isEmpty());
        HubEntry idle = registry.hub().find(allowed, "kit").orElseThrow();
        assertEquals(HubEntry.Kind.PERSONAL_IDLE, idle.kind());
        assertTrue(idle.canStart());

        registry.hub().start(allowed, "kit");
        HubEntry running = registry.hub().find(allowed, "kit").orElseThrow();
        assertEquals(HubEntry.Kind.PERSONAL_RUNNING, running.kind());
        assertTrue(running.canStop());

        registry.hub().stop(allowed, "kit");
        assertEquals(HubEntry.Kind.PERSONAL_IDLE, registry.hub().find(allowed, "kit").orElseThrow().kind());
    }

    @Test
    public void remindedPlayerIsToldOncePerThresholdAndOptInEndsWithTheRun() {
        PlayerMock player = (PlayerMock) addPlayer("waiter");
        Countdown c = countdown("event", 700, null);
        manager.createCountdown(c);
        registry.hub().toggleReminder(player, "event");
        assertEquals(1, registry.reminders().waiting("event"));
        drain(player);

        registry.reminders().onTick(new CountdownTickEvent(c, 601));
        assertEquals("", drain(player));
        registry.reminders().onTick(new CountdownTickEvent(c, 599));
        assertTrue(drain(player).contains("starts in"));
        registry.reminders().onTick(new CountdownTickEvent(c, 598));
        assertEquals("", drain(player));

        registry.reminders().onEnd(new CountdownEndEvent(c));
        assertTrue(drain(player).contains("starting now"));
        assertEquals(0, registry.reminders().waiting("event"));
    }

    @Test
    public void optInsAreSavedAndDroppedWhenTheCountdownIsDeleted() {
        var player = addPlayer("saver");
        manager.createCountdown(countdown("saved", 700, null));
        registry.hub().toggleReminder(player, "saved");

        var reloaded = new com.skyblockexp.ezcountdown.reminder.ReminderService(
                new java.io.File(plugin.getDataFolder(), "reminders.yml"), registry.messages(),
                manager::getTimeFormatConfig, plugin.getLogger());
        assertTrue(reloaded.isOptedIn("saved", player.getUniqueId()));

        manager.deleteCountdown("saved");
        assertEquals(0, registry.reminders().waiting("saved"));
    }

    @Test
    public void eventsCommandFallsBackToSomethingReadableForTheViewer() {
        PlayerMock player = (PlayerMock) addPlayer("reader");
        manager.createCountdown(countdown("listed", 90, null));
        // The dialog view is not implemented by MockBukkit, so assert on the chat view directly.
        new HubChat(registry, registry.hub()).openList(player);
        assertTrue(drain(player).contains("Listed"));
    }
}
