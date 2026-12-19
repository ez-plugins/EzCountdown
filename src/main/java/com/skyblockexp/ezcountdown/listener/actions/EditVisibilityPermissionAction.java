package com.skyblockexp.ezcountdown.listener.actions;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.bootstrap.Registry;
import com.skyblockexp.ezcountdown.listener.ChatInputListener;
import com.skyblockexp.ezcountdown.manager.CountdownManager;
import com.skyblockexp.ezcountdown.manager.MessageManager;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.Map;
import java.util.Optional;

/** Editor action: set or clear the permission players need to see a countdown. */
public final class EditVisibilityPermissionAction implements GuiAction {
    private final CountdownManager manager;
    private final MessageManager messageManager;
    private final ChatInputListener chatInputListener;
    private final Registry registry;

    public EditVisibilityPermissionAction(CountdownManager manager, MessageManager messageManager, ChatInputListener chatInputListener, Registry registry) {
        this.manager = manager;
        this.messageManager = messageManager;
        this.chatInputListener = chatInputListener;
        this.registry = registry;
    }

    @Override
    public ActionResult handle(InventoryClickEvent event, Player player, String cdName, Optional<Countdown> countdownOpt) {
        if (countdownOpt.isEmpty()) return ActionResult.none();
        Countdown cd = countdownOpt.get();
        player.sendMessage(ChatColor.GRAY + "Enter the permission node players need to see this countdown, or 'none' for everyone.");
        chatInputListener.request(player, input -> {
            String value = input == null ? "" : input.trim();
            if (value.contains(" ")) {
                player.sendMessage(ChatColor.RED + "A permission node cannot contain spaces: " + value);
                return;
            }
            cd.setVisibilityPermission(value.equalsIgnoreCase("none") ? null : value);
            manager.save();
            player.sendMessage(messageManager.message("gui.edit.saved", Map.of("name", cdName)));
            registry.scheduler().runTask(() -> registry.gui().editorMenu().openEditor(player, cd));
        });
        return ActionResult.handled();
    }
}
