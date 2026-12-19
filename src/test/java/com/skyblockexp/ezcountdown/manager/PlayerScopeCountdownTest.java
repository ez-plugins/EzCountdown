package com.skyblockexp.ezcountdown.manager;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.api.model.CountdownScope;
import com.skyblockexp.ezcountdown.api.model.CountdownType;
import com.skyblockexp.ezcountdown.bootstrap.Registry;
import com.skyblockexp.ezcountdown.display.DisplayType;
import com.skyblockexp.ezcountdown.manager.CountdownManager.PlayerStartResult;
import com.skyblockexp.ezcountdown.manager.CountdownManager.PlayerStopResult;
import com.skyblockexp.ezcountdown.storage.CountdownStorage;
import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class PlayerScopeCountdownTest {

    private CountdownManager manager;
    private DisplayManager displayManager;
    private Server bukkitServer;
    private ConsoleCommandSender console;

    @BeforeEach
    public void setup() throws Exception {
        Registry registry = mock(Registry.class);
        CountdownStorage storage = mock(CountdownStorage.class);
        displayManager = mock(DisplayManager.class);
        MessageManager messageManager = mock(MessageManager.class);
        when(messageManager.formatWithPrefix(any(), any())).thenAnswer(inv -> inv.getArgument(0));
        LocationManager locationManager = mock(LocationManager.class);
        com.skyblockexp.ezcountdown.EzCountdownPlugin plugin = mock(com.skyblockexp.ezcountdown.EzCountdownPlugin.class);
        when(registry.plugin()).thenReturn(plugin);
        when(plugin.getLogger()).thenReturn(java.util.logging.Logger.getLogger("test"));
        when(plugin.getDataFolder()).thenReturn(new java.io.File("target"));
        bukkitServer = mock(Server.class);
        console = mock(ConsoleCommandSender.class);
        when(bukkitServer.getPluginManager()).thenReturn(mock(PluginManager.class));
        when(bukkitServer.getConsoleSender()).thenReturn(console);
        java.lang.reflect.Field serverField = org.bukkit.Bukkit.class.getDeclaredField("server");
        serverField.setAccessible(true);
        serverField.set(null, bukkitServer);
        manager = new CountdownManager(registry, null, storage, displayManager, messageManager, locationManager);
    }

    @org.junit.jupiter.api.AfterEach
    public void tearDown() throws Exception {
        // Do not leak the mocked server into tests that create their own (MockBukkit).
        java.lang.reflect.Field serverField = org.bukkit.Bukkit.class.getDeclaredField("server");
        serverField.setAccessible(true);
        serverField.set(null, null);
    }

    private Countdown template(String name, long seconds) {
        Countdown c = new Countdown(name, CountdownType.DURATION, EnumSet.of(DisplayType.ACTION_BAR), 1, null,
                "{formatted}", "start {name}", "end {name}", List.of("msg {player} done {name}"), ZoneId.of("UTC"));
        c.setDurationSeconds(seconds);
        c.setScope(CountdownScope.PLAYER);
        c.setRunning(true); // createCountdown must force this off for templates
        return c;
    }

    private Player player(String name) {
        Player p = mock(Player.class);
        when(p.getUniqueId()).thenReturn(UUID.randomUUID());
        when(p.getName()).thenReturn(name);
        return p;
    }

    @Test
    public void templateNeverRunsOnItsOwn() {
        assertTrue(manager.createCountdown(template("cd", 30)));
        Countdown t = manager.getCountdown("cd").orElseThrow();
        assertFalse(t.isRunning());
        assertNull(t.getTargetInstant());
        assertFalse(manager.startCountdown("cd"), "global start must be refused for PLAYER scope");
        assertFalse(manager.stopCountdown("cd"));
    }

    @Test
    public void eachPlayerGetsAnIndependentCopy() {
        manager.createCountdown(template("cd", 30));
        Player a = player("Alice");
        Player b = player("Bob");

        assertEquals(PlayerStartResult.STARTED, manager.startForPlayer("cd", a));
        assertEquals(PlayerStartResult.ALREADY_RUNNING, manager.startForPlayer("cd", a));
        assertEquals(PlayerStartResult.STARTED, manager.startForPlayer("cd", b));

        Countdown sa = manager.getPlayerSession("cd", a.getUniqueId()).orElseThrow();
        Countdown sb = manager.getPlayerSession("CD", b.getUniqueId()).orElseThrow();
        assertNotSame(sa, sb);
        assertTrue(sa.isRunning());
        assertNotNull(sa.getTargetInstant());
        assertTrue(sa.isEphemeral());
        assertEquals(java.util.Set.of(a.getUniqueId()), sa.getTargetPlayers());
        assertEquals(a.getUniqueId(), sa.getSessionPlayer());
        assertEquals("cd", sa.getTemplateName());
        assertEquals(2, manager.getPlayerSessionCount());

        // sessions are not configured countdowns
        assertEquals(1, manager.getCountdownCount());
        assertEquals(1, manager.getCountdowns().size());
        assertTrue(manager.getCountdowns().stream().noneMatch(c -> c.getSessionPlayer() != null));
    }

    @Test
    public void stopOnlyAffectsThatPlayer() {
        manager.createCountdown(template("cd", 30));
        Player a = player("Alice");
        Player b = player("Bob");
        manager.startForPlayer("cd", a);
        manager.startForPlayer("cd", b);

        assertEquals(PlayerStopResult.STOPPED, manager.stopForPlayer("cd", a));
        assertEquals(PlayerStopResult.NOT_RUNNING, manager.stopForPlayer("cd", a));
        assertTrue(manager.getPlayerSession("cd", a.getUniqueId()).isEmpty());
        assertTrue(manager.getPlayerSession("cd", b.getUniqueId()).isPresent());
        verify(displayManager).clearCountdown(any());
        // can start again after stopping
        assertEquals(PlayerStartResult.STARTED, manager.startForPlayer("cd", a));
    }

    @Test
    public void wrongOrMissingTemplatesAreReported() {
        Countdown global = new Countdown("g", CountdownType.DURATION, EnumSet.noneOf(DisplayType.class), 1, null,
                "{formatted}", "s", "e", List.of(), ZoneId.of("UTC"));
        global.setDurationSeconds(10);
        manager.createCountdown(global);
        Player a = player("Alice");
        assertEquals(PlayerStartResult.NOT_PLAYER_SCOPE, manager.startForPlayer("g", a));
        assertEquals(PlayerStartResult.MISSING, manager.startForPlayer("nope", a));
        assertEquals(PlayerStopResult.NOT_PLAYER_SCOPE, manager.stopForPlayer("g", a));
        assertEquals(PlayerStopResult.MISSING, manager.stopForPlayer("nope", a));
    }

    @Test
    public void fixedDateCannotBePlayerScoped() {
        Countdown c = new Countdown("fx", CountdownType.FIXED_DATE, EnumSet.noneOf(DisplayType.class), 1, null,
                "{formatted}", "s", "e", List.of(), ZoneId.of("UTC"));
        c.setScope(CountdownScope.PLAYER);
        assertThrows(IllegalArgumentException.class, () -> manager.createCountdown(c));
    }

    @Test
    public void deletingTemplateEndsItsSessions() {
        manager.createCountdown(template("cd", 30));
        Player a = player("Alice");
        manager.startForPlayer("cd", a);
        assertTrue(manager.deleteCountdown("cd"));
        assertEquals(0, manager.getPlayerSessionCount());
        assertTrue(manager.getPlayerSession("cd", a.getUniqueId()).isEmpty());
    }

    @Test
    public void endRunsPlayerCommandAndRemovesSession() throws Exception {
        // 0-second template: the session is already expired on the first tick
        manager.createCountdown(template("cd", 0));
        Player a = player("Alice");
        OfflinePlayer offline = mock(OfflinePlayer.class);
        when(offline.getName()).thenReturn("Alice");
        when(bukkitServer.getOfflinePlayer(a.getUniqueId())).thenReturn(offline);
        assertEquals(PlayerStartResult.STARTED, manager.startForPlayer("cd", a));

        java.lang.reflect.Method tick = CountdownManager.class.getDeclaredMethod("tick");
        tick.setAccessible(true);
        tick.invoke(manager);

        verify(bukkitServer).dispatchCommand(console, "msg Alice done cd");
        assertTrue(manager.getPlayerSession("cd", a.getUniqueId()).isEmpty());
        assertTrue(manager.getCountdown("cd").isPresent(), "template survives the end of a copy");
        assertEquals(PlayerStartResult.STARTED, manager.startForPlayer("cd", a), "player can start again");
    }

    @Test
    public void editorReplacementKeepsScopeAndWorlds() {
        Countdown original = template("cd", 30);
        original.setAudienceWorlds(List.of("world_nether"));
        manager.createCountdown(original);
        // what the GUI actions do: build a fresh instance from a subset of fields
        Countdown rebuilt = new Countdown("cd", CountdownType.DURATION, EnumSet.of(DisplayType.ACTION_BAR), 1, null,
                "new format", "s", "e", List.of(), ZoneId.of("UTC"));
        assertTrue(manager.updateCountdown("cd", rebuilt));
        Countdown stored = manager.getCountdown("cd").orElseThrow();
        assertEquals(CountdownScope.PLAYER, stored.getScope());
        assertEquals(java.util.Set.of("world_nether"), stored.getAudienceWorlds());
    }

    @Test
    public void changeScopeStopsSharedRunAndEndsCopies() {
        Countdown global = new Countdown("sw", CountdownType.DURATION, EnumSet.noneOf(DisplayType.class), 1, null,
                "{formatted}", "s", "e", List.of(), ZoneId.of("UTC"));
        global.setDurationSeconds(60);
        manager.createCountdown(global);
        manager.startCountdown("sw");
        assertTrue(manager.getCountdown("sw").orElseThrow().isRunning());

        assertTrue(manager.changeScope("sw", CountdownScope.PLAYER));
        Countdown c = manager.getCountdown("sw").orElseThrow();
        assertEquals(CountdownScope.PLAYER, c.getScope());
        assertFalse(c.isRunning());

        Player a = player("Alice");
        assertEquals(PlayerStartResult.STARTED, manager.startForPlayer("sw", a));
        assertTrue(manager.changeScope("sw", CountdownScope.GLOBAL));
        assertEquals(0, manager.getPlayerSessionCount("sw"));
        assertEquals(CountdownScope.GLOBAL, manager.getCountdown("sw").orElseThrow().getScope());
    }

    @Test
    public void changeScopeRejectsFixedDate() {
        Countdown c = new Countdown("fx", CountdownType.FIXED_DATE, EnumSet.noneOf(DisplayType.class), 1, null,
                "{formatted}", "s", "e", List.of(), ZoneId.of("UTC"));
        manager.createCountdown(c);
        assertFalse(manager.changeScope("fx", CountdownScope.PLAYER));
        assertFalse(manager.changeScope("missing", CountdownScope.PLAYER));
    }

    @Test
    public void visibilityPermissionSetterNormalises() {
        Countdown c = template("p", 5);
        c.setVisibilityPermission("  events.use ");
        assertEquals("events.use", c.getVisibilityPermission());
        c.setVisibilityPermission("all");
        assertNull(c.getVisibilityPermission());
        c.setVisibilityPermission("");
        assertNull(c.getVisibilityPermission());
    }

    /**
     * Regression: expiry is detected on whole seconds, so the target can still be a few hundred
     * milliseconds in the future on the tick that fires the end. That used to be mistaken for a
     * rescheduled run and the end actions fired a second time one second later.
     */
    @Test
    public void endFiresOnlyOnceWhenTargetIsLaterInTheSameSecond() throws Exception {
        com.skyblockexp.ezcountdown.bootstrap.Registry registry = org.mockito.Mockito.mock(com.skyblockexp.ezcountdown.bootstrap.Registry.class);
        com.skyblockexp.ezcountdown.EzCountdownPlugin plugin = mock(com.skyblockexp.ezcountdown.EzCountdownPlugin.class);
        when(registry.plugin()).thenReturn(plugin);
        when(plugin.getLogger()).thenReturn(java.util.logging.Logger.getLogger("test"));
        when(plugin.getDataFolder()).thenReturn(new java.io.File("target"));
        when(registry.getHandler(CountdownType.DURATION)).thenReturn(new com.skyblockexp.ezcountdown.type.DurationHandler());
        MessageManager messages = mock(MessageManager.class);
        when(messages.formatWithPrefix(any(), any())).thenAnswer(inv -> inv.getArgument(0));
        CountdownManager mgr = new CountdownManager(registry, null, mock(CountdownStorage.class), displayManager, messages, mock(LocationManager.class));

        Countdown c = new Countdown("once", CountdownType.DURATION, EnumSet.noneOf(DisplayType.class), 1, null,
                "{formatted}", "s", "e", List.of("say done"), ZoneId.of("UTC"));
        c.setDurationSeconds(10);
        assertTrue(mgr.createCountdown(c));
        c.setRunning(true);
        // same epoch-second as "now", but 999 ms into it: remaining == 0 while the target is still ahead
        c.setTargetInstant(java.time.Instant.ofEpochSecond(java.time.Instant.now().getEpochSecond(), 999_000_000L));

        java.lang.reflect.Method tick = CountdownManager.class.getDeclaredMethod("tick");
        tick.setAccessible(true);
        tick.invoke(mgr);
        tick.invoke(mgr);
        Thread.sleep(1200); // longer than the 1 s debounce window
        tick.invoke(mgr);

        verify(bukkitServer, times(1)).dispatchCommand(console, "say done");
        assertFalse(c.isRunning(), "an expired countdown must stop instead of being kept alive");
    }
}
