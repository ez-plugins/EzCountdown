package com.skyblockexp.ezcountdown.storage;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.api.model.CountdownType;
import com.skyblockexp.ezcountdown.display.DisplayType;
import org.junit.jupiter.api.Test;

import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CountdownDisplayNameTest {

    private static Countdown countdown(String id) {
        return new Countdown(id, CountdownType.MANUAL, EnumSet.noneOf(DisplayType.class), 1, null,
                "{name}", "", "", List.of(), ZoneId.of("UTC"));
    }

    @Test
    void idIsMadeReadableWithoutADisplayName() {
        assertEquals("Kit cooldown", countdown("kit_cooldown").getDisplayName());
        assertEquals("New year", countdown("new-year").getDisplayName());
        assertNull(countdown("kit_cooldown").getConfiguredDisplayName());
    }

    @Test
    void configuredNameWinsAndReachesPlayerSessions() {
        Countdown template = countdown("kit_cooldown");
        template.setDisplayName("<aqua>Free kit</aqua>");

        Countdown session = template.createPlayerSession("kit_cooldown#x", UUID.randomUUID());

        assertEquals("<aqua>Free kit</aqua>", session.getDisplayName());
        assertEquals("kit_cooldown", session.getTemplateName());
    }

    @Test
    void sessionWithoutANameUsesTheTemplateId() {
        Countdown session = countdown("kit_cooldown").createPlayerSession("kit_cooldown#x", UUID.randomUUID());

        assertEquals("Kit cooldown", session.getDisplayName());
    }
}
