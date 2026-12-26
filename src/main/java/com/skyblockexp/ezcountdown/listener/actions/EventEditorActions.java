package com.skyblockexp.ezcountdown.listener.actions;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.api.model.EventSettings;
import com.skyblockexp.ezcountdown.bootstrap.Registry;
import com.skyblockexp.ezcountdown.gui.EditorMenu;
import com.skyblockexp.ezcountdown.gui.EventEditor;
import com.skyblockexp.ezcountdown.listener.ChatInputListener;
import com.skyblockexp.ezcountdown.manager.CountdownManager;
import com.skyblockexp.ezcountdown.manager.MessageManager;
import com.skyblockexp.ezcountdown.util.DurationParser;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;

/** Clicks in the {@link EventEditor} menu. Every change is saved right away. */
public final class EventEditorActions implements GuiAction {
    private final CountdownManager manager;
    private final MessageManager messageManager;
    private final ChatInputListener chatInput;
    private final Registry registry;
    private final EditorMenu editorMenu;
    private final EventEditor eventEditor;

    public EventEditorActions(CountdownManager manager, MessageManager messageManager, ChatInputListener chatInput,
                              Registry registry, EditorMenu editorMenu, EventEditor eventEditor) {
        this.manager = manager;
        this.messageManager = messageManager;
        this.chatInput = chatInput;
        this.registry = registry;
        this.editorMenu = editorMenu;
        this.eventEditor = eventEditor;
    }

    @Override
    public ActionResult handle(InventoryClickEvent event, Player player, String cdName, Optional<Countdown> countdownOpt) {
        if (countdownOpt.isEmpty()) return ActionResult.none();
        Countdown countdown = countdownOpt.get();
        switch (event.getRawSlot()) {
            case EventEditor.DISPLAY_NAME -> ask(player, cdName, (cd, input) -> cd.setDisplayName(isNone(input) ? null : input));
            case EventEditor.DESCRIPTION -> ask(player, cdName, (cd, input) -> {
                EventSettings s = cd.getEventSettings();
                List<String> lines = isNone(input) ? List.of() : Arrays.stream(input.split("\\|")).map(String::strip).toList();
                cd.setEventSettings(new EventSettings(lines, s.location(), s.joinWindowSeconds(), s.rewards(), s.hidden(), s.reminderSound()));
            });
            case EventEditor.LOCATION -> {
                if (!registry.hub().mayAdminister(player)) {
                    player.sendMessage(messageManager.message("hub.no-permission"));
                    break;
                }
                player.sendMessage(event.getClick().isRightClick()
                        ? registry.hub().clearLocation(cdName)
                        : registry.hub().setLocation(cdName, player.getLocation()));
                eventEditor.open(player, countdown);
            }
            case EventEditor.JOIN_WINDOW -> ask(player, cdName, (cd, input) -> {
                EventSettings s = cd.getEventSettings();
                Long seconds = isNone(input) ? null : DurationParser.parseToSeconds(input);
                cd.setEventSettings(new EventSettings(s.description(), s.location(), seconds, s.rewards(), s.hidden(), s.reminderSound()));
            });
            case EventEditor.REWARDS -> {
                if (event.getClick().isRightClick()) {
                    setRewards(countdown, List.of());
                    saved(player, countdown);
                } else {
                    ask(player, cdName, (cd, input) -> {
                        List<String> rewards = new ArrayList<>(cd.getEventSettings().rewards());
                        rewards.add(input.startsWith("/") ? input.substring(1) : input);
                        setRewards(cd, rewards);
                    });
                }
            }
            case EventEditor.HIDDEN -> {
                EventSettings s = countdown.getEventSettings();
                countdown.setEventSettings(new EventSettings(s.description(), s.location(), s.joinWindowSeconds(), s.rewards(), !s.hidden(), s.reminderSound()));
                saved(player, countdown);
            }
            case EventEditor.REMINDER_SOUND -> ask(player, cdName, (cd, input) -> {
                EventSettings s = cd.getEventSettings();
                cd.setEventSettings(new EventSettings(s.description(), s.location(), s.joinWindowSeconds(), s.rewards(), s.hidden(), isNone(input) ? null : input));
            });
            case EventEditor.BACK -> editorMenu.openEditor(player, countdown);
            default -> {
                return ActionResult.none();
            }
        }
        return ActionResult.handled();
    }

    private static boolean isNone(String input) {
        return input.equalsIgnoreCase("none");
    }

    private static void setRewards(Countdown countdown, List<String> rewards) {
        EventSettings s = countdown.getEventSettings();
        countdown.setEventSettings(new EventSettings(s.description(), s.location(), s.joinWindowSeconds(), rewards, s.hidden(), s.reminderSound()));
    }

    /** Wait for a chat line, then apply it to the countdown as it is at that moment. */
    private void ask(Player player, String cdName, BiConsumer<Countdown, String> change) {
        player.closeInventory();
        chatInput.request(player, input -> {
            Countdown countdown = manager.getCountdown(cdName).orElse(null);
            if (countdown == null) {
                player.sendMessage(messageManager.message("commands.info.missing", Map.of("name", cdName)));
                return;
            }
            try {
                change.accept(countdown, input.strip());
            } catch (IllegalArgumentException ex) {
                player.sendMessage(messageManager.message("gui.edit.invalid-duration", Map.of("reason", ex.getMessage())));
                return;
            }
            saved(player, countdown);
        });
    }

    private void saved(Player player, Countdown countdown) {
        manager.save();
        player.sendMessage(messageManager.message("gui.edit.saved", Map.of("name", countdown.getName())));
        registry.scheduler().runTask(() -> eventEditor.open(player, countdown));
    }
}
