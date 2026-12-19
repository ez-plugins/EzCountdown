package com.skyblockexp.ezcountdown.api.model;

import com.skyblockexp.ezcountdown.display.DisplayType;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class CountdownAudienceTest {

    private Countdown countdown(String permission) {
        return new Countdown("c", CountdownType.DURATION, EnumSet.noneOf(DisplayType.class), 1, permission,
                "{formatted}", "s", "e", List.of(), ZoneId.of("UTC"));
    }

    private Player player(String world, boolean hasPerm) {
        Player p = mock(Player.class);
        when(p.getUniqueId()).thenReturn(UUID.randomUUID());
        World w = mock(World.class);
        when(w.getName()).thenReturn(world);
        when(p.getWorld()).thenReturn(w);
        when(p.hasPermission(anyString())).thenReturn(hasPerm);
        return p;
    }

    @Test
    public void unrestrictedIsVisibleEverywhere() {
        Countdown c = countdown(null);
        assertFalse(c.hasAudienceRestriction());
        assertTrue(c.isVisibleTo(player("anything", false)));
    }

    @Test
    public void worldListFiltersCaseInsensitively() {
        Countdown c = countdown(null);
        c.setAudienceWorlds(List.of("World_Nether", " "));
        assertTrue(c.hasAudienceRestriction());
        assertEquals(java.util.Set.of("world_nether"), c.getAudienceWorlds());
        assertTrue(c.isVisibleTo(player("world_NETHER", false)));
        assertFalse(c.isVisibleTo(player("world", false)));
    }

    @Test
    public void worldAndPermissionMustBothMatch() {
        Countdown c = countdown("events.nether");
        c.setAudienceWorlds(List.of("world_nether"));
        assertTrue(c.isVisibleTo(player("world_nether", true)));
        assertFalse(c.isVisibleTo(player("world_nether", false)));
        assertFalse(c.isVisibleTo(player("world", true)));
    }

    @Test
    public void clearingWorldsRemovesRestriction() {
        Countdown c = countdown(null);
        c.setAudienceWorlds(List.of("a"));
        c.setAudienceWorlds(null);
        assertFalse(c.hasAudienceRestriction());
    }

    @Test
    public void playerSessionIsVisibleOnlyToOwner() {
        Countdown t = countdown(null);
        t.setDurationSeconds(5);
        t.setScope(CountdownScope.PLAYER);
        Player owner = player("w", false);
        Player other = player("w", false);
        Countdown s = t.createPlayerSession("c@x", owner.getUniqueId());
        assertTrue(t.isPlayerScoped());
        assertFalse(s.isPlayerScoped(), "a session is not a template");
        assertTrue(s.isVisibleTo(owner));
        assertFalse(s.isVisibleTo(other));
        assertEquals(5, s.getDurationSeconds());
    }
}
