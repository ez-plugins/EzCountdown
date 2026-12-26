package com.skyblockexp.ezcountdown.gui;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.listener.ChatInputListener;
import com.skyblockexp.ezcountdown.listener.actions.EventEditorActions;
import com.skyblockexp.ezcountdown.listener.actions.GuiActionRegistry;
import com.skyblockexp.ezcountdown.test.MockBukkitTestBase;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class GuiAdminAndEventTest extends MockBukkitTestBase {

    private PlayerMock admin() {
        return (PlayerMock) addWithPermission("admin", "ezcountdown.admin");
    }

    private Countdown dropParty() {
        admin().performCommand("countdown preset drop_party");
        return get();
    }

    private Countdown get() {
        return manager.getCountdown("drop_party").orElseThrow();
    }

    private static InventoryClickEvent click(int slot, ClickType type) {
        InventoryClickEvent event = mock(InventoryClickEvent.class);
        when(event.getRawSlot()).thenReturn(slot);
        when(event.getClick()).thenReturn(type);
        return event;
    }

    @Test
    public void onlyAdminsCanOpenTheGui() {
        PlayerMock plain = (PlayerMock) addPlayer("plain");
        plain.performCommand("countdown gui");
        assertNotEquals(MainGui.getTitle(), plain.getOpenInventory().getTitle());

        PlayerMock boss = (PlayerMock) addWithPermission("boss", "ezcountdown.admin");
        boss.performCommand("countdown gui");
        assertEquals(MainGui.getTitle(), boss.getOpenInventory().getTitle());
    }

    @Test
    public void clicksAreRefusedOnceAdminRightsAreGone() {
        dropParty();
        PlayerMock player = (PlayerMock) addPlayer("former");
        registry.gui().editorMenu().openEditor(player, get());

        player.simulateInventoryClick(0);

        assertTrue(get().isRunning(), "slot 0 would have stopped the countdown");
    }

    @Test
    public void editorChangesKeepStyleAndSounds() {
        dropParty();
        PlayerMock player = admin();
        GuiActionRegistry actions = new GuiActionRegistry(manager, registry.messages(), mock(ChatInputListener.class),
                registry, registry.gui().editorMenu(), mock(DisplayEditor.class), mock(CommandsEditor.class));

        // Slot 5 toggles auto restart; display slot 0 toggles the first display type.
        actions.forEditorSlot(5).orElseThrow().handle(click(5, ClickType.LEFT), player, "drop_party", Optional.of(get()));
        actions.forDisplaySlot(0).orElseThrow().handle(click(0, ClickType.LEFT), player, "drop_party", Optional.of(get()));

        assertTrue(get().isAutoRestart());
        assertEquals(BarColor.YELLOW, get().getBossBarColor());
        assertEquals(BarStyle.SOLID, get().getBossBarStyle());
        assertEquals("ENTITY_PLAYER_LEVELUP", get().getEndSound());
        assertEquals("<gold>Drop party</gold>", get().getConfiguredDisplayName());
    }

    @Test
    @SuppressWarnings("unchecked")
    public void eventSettingsAreEditedAndSaved() {
        dropParty();
        PlayerMock player = admin();
        ChatInputListener chat = mock(ChatInputListener.class);
        EventEditorActions actions = new EventEditorActions(manager, registry.messages(), chat, registry,
                registry.gui().editorMenu(), new EventEditor());
        ArgumentCaptor<Consumer<String>> input = ArgumentCaptor.forClass(Consumer.class);

        String[][] typed = {
                {"0", "<red>Loot night</red>"},
                {"1", "Free loot | Bring friends"},
                {"3", "10m"},
                {"4", "/give {player} diamond 3"},
                {"6", "minecraft:block.note_block.pling"},
        };
        for (String[] step : typed) {
            actions.handle(click(Integer.parseInt(step[0]), ClickType.LEFT), player, "drop_party", Optional.of(get()));
            verify(chat, atLeastOnce()).request(any(), input.capture());
            input.getValue().accept(step[1]);
        }
        actions.handle(click(EventEditor.HIDDEN, ClickType.LEFT), player, "drop_party", Optional.of(get()));
        actions.handle(click(EventEditor.LOCATION, ClickType.LEFT), player, "drop_party", Optional.of(get()));

        manager.load();
        assertEquals("<red>Loot night</red>", get().getConfiguredDisplayName());
        assertEquals(List.of("Free loot", "Bring friends"), get().getEventSettings().description());
        assertEquals(600L, get().getEventSettings().joinWindowSeconds());
        assertEquals(List.of("give {player} diamond 3"), get().getEventSettings().rewards());
        assertEquals("minecraft:block.note_block.pling", get().getEventSettings().reminderSound());
        assertTrue(get().getEventSettings().hidden());
        assertEquals("event_drop_party", get().getEventSettings().location());

        actions.handle(click(EventEditor.REWARDS, ClickType.RIGHT), player, "drop_party", Optional.of(get()));
        actions.handle(click(EventEditor.LOCATION, ClickType.RIGHT), player, "drop_party", Optional.of(get()));
        assertTrue(get().getEventSettings().rewards().isEmpty());
        assertNull(get().getEventSettings().location());
    }
}
