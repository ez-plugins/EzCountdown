package com.skyblockexp.ezcountdown.listener.actions;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.bootstrap.Registry;
import com.skyblockexp.ezcountdown.listener.ChatInputListener;
import com.skyblockexp.ezcountdown.manager.CountdownManager;
import com.skyblockexp.ezcountdown.manager.MessageManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Editor action: restrict a countdown to players in the given worlds (or clear the restriction). */
public final class EditAudienceWorldsAction implements GuiAction {
    private final CountdownManager manager;
    private final MessageManager messageManager;
    private final ChatInputListener chatInputListener;
    private final Registry registry;

    public EditAudienceWorldsAction(CountdownManager manager, MessageManager messageManager, ChatInputListener chatInputListener, Registry registry) {
        this.manager = manager;
        this.messageManager = messageManager;
        this.chatInputListener = chatInputListener;
        this.registry = registry;
    }

    @Override
    public ActionResult handle(InventoryClickEvent event, Player player, String cdName, Optional<Countdown> countdownOpt) {
        if (countdownOpt.isEmpty()) return ActionResult.none();
        Countdown cd = countdownOpt.get();
        player.sendMessage(ChatColor.GRAY + "Enter world names separated by spaces, or 'none' to show the countdown in all worlds.");
        player.sendMessage(ChatColor.DARK_GRAY + "Loaded worlds: " + String.join(", ", loadedWorldNames()));
        chatInputListener.request(player, input -> {
            String value = input == null ? "" : input.trim();
            List<String> worlds = new ArrayList<>();
            if (!value.isEmpty() && !value.equalsIgnoreCase("none")) {
                for (String token : value.split("[\\s,]+")) {
                    World world = Bukkit.getWorld(token);
                    if (world == null) {
                        player.sendMessage(ChatColor.RED + "Unknown world: " + token);
                        return;
                    }
                    worlds.add(world.getName());
                }
            }
            cd.setAudienceWorlds(worlds);
            manager.save();
            player.sendMessage(messageManager.message("gui.edit.saved", Map.of("name", cdName)));
            registry.scheduler().runTask(() -> registry.gui().editorMenu().openEditor(player, cd));
        });
        return ActionResult.handled();
    }

    private static List<String> loadedWorldNames() {
        List<String> names = new ArrayList<>();
        for (World w : Bukkit.getWorlds()) names.add(w.getName());
        return names;
    }
}
