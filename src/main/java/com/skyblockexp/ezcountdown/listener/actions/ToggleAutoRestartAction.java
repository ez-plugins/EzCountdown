package com.skyblockexp.ezcountdown.listener.actions;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.manager.CountdownManager;
import com.skyblockexp.ezcountdown.manager.MessageManager;
import com.skyblockexp.ezcountdown.gui.EditorMenu;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.Optional;

public class ToggleAutoRestartAction implements GuiAction {
    private final CountdownManager manager;
    private final MessageManager messageManager;
    private final EditorMenu editorMenu;

    public ToggleAutoRestartAction(CountdownManager manager, MessageManager messageManager, EditorMenu editorMenu) {
        this.manager = manager;
        this.messageManager = messageManager;
        this.editorMenu = editorMenu;
    }

    @Override
    public ActionResult handle(InventoryClickEvent event, Player player, String cdName, Optional<Countdown> countdownOpt) {
        if (countdownOpt.isEmpty()) return ActionResult.none();
        Countdown cd = countdownOpt.get();
        boolean newVal = !cd.isAutoRestart();
        com.skyblockexp.ezcountdown.api.model.Countdown newCd = com.skyblockexp.ezcountdown.util.CountdownCloner.rebuild(cd, cd.getDisplayTypes(), cd.getFormatMessage(), cd.getStartMessage(), cd.getEndMessage(), cd.getEndCommands(), newVal, cd.getStartCountdown());
        if (manager.updateCountdown(cdName, newCd)) { player.sendMessage(messageManager.message("gui.edit.saved", java.util.Map.of("name", cdName))); editorMenu.openEditor(player, newCd); return new ActionResult(true, true, false, Optional.empty()); }
        return ActionResult.handled();
    }
}
