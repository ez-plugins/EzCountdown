package com.skyblockexp.ezcountdown.listener.actions;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.api.model.CountdownScope;
import com.skyblockexp.ezcountdown.gui.EditorMenu;
import com.skyblockexp.ezcountdown.manager.CountdownManager;
import com.skyblockexp.ezcountdown.manager.MessageManager;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.Map;
import java.util.Optional;

/** Editor action: switch a countdown between shared (GLOBAL) and per-player (PLAYER) scope. */
public final class ToggleScopeAction implements GuiAction {
    private final CountdownManager manager;
    private final MessageManager messageManager;
    private final EditorMenu editorMenu;

    public ToggleScopeAction(CountdownManager manager, MessageManager messageManager, EditorMenu editorMenu) {
        this.manager = manager;
        this.messageManager = messageManager;
        this.editorMenu = editorMenu;
    }

    @Override
    public ActionResult handle(InventoryClickEvent event, Player player, String cdName, Optional<Countdown> countdownOpt) {
        if (countdownOpt.isEmpty()) return ActionResult.none();
        Countdown cd = countdownOpt.get();
        CountdownScope target = cd.getScope() == CountdownScope.PLAYER ? CountdownScope.GLOBAL : CountdownScope.PLAYER;
        if (!manager.changeScope(cdName, target)) {
            player.sendMessage(ChatColor.RED + "Only duration and manual countdowns can be per-player.");
            return ActionResult.handled();
        }
        player.sendMessage(messageManager.message("gui.edit.saved", Map.of("name", cdName)));
        editorMenu.openEditor(player, cd);
        return ActionResult.handled();
    }
}
