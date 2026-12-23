package com.skyblockexp.ezcountdown.display;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.api.model.CountdownType;
import com.skyblockexp.ezcountdown.display.actionbar.ActionBarDisplay;
import org.junit.jupiter.api.Test;

import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class NoFlickerDisplayTest {

    private Countdown countdown(String name) {
        return new Countdown(name, CountdownType.DURATION, EnumSet.of(DisplayType.ACTION_BAR), 1, null,
                "{formatted}", "", "", List.of(), ZoneId.of("UTC"));
    }

    private org.bukkit.entity.Player player() {
        org.bukkit.entity.Player player = mock(org.bukkit.entity.Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        return player;
    }

    @Test
    public void linesStayInPlaceWhicheverCountdownWasUpdatedLast() {
        ActiveLines lines = new ActiveLines();
        Countdown a = countdown("a");
        Countdown b = countdown("b");
        lines.put(a, "A 10", 10);
        lines.put(b, "B 5", 5);
        lines.put(a, "A 9", 9);

        var viewer = player();
        assertEquals(List.of("A 9", "B 5"), lines.visibleTo(viewer));
        assertEquals(List.of("B 5", "A 9"), lines.visibleSoonestFirst(viewer));

        lines.remove(b);
        assertEquals(List.of("A 9"), lines.visibleTo(viewer));
    }

    @Test
    public void finishedCountdownIsDropped() {
        ActiveLines lines = new ActiveLines();
        Countdown a = countdown("a");
        lines.put(a, "A 1", 1);
        lines.put(a, "A 0", 0);
        assertEquals(List.of(), lines.visibleTo(player()));
    }
}
