package com.skyblockexp.ezcountdown.display.dialog;

import com.skyblockexp.ezcountdown.bootstrap.Registry;
import io.papermc.paper.connection.PlayerGameConnection;
import io.papermc.paper.event.player.PlayerCustomClickEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;

import java.util.UUID;

/** Handles dialog clicks, and keeps ticking dialogs from coming back where they should not. */
public final class DialogListener implements Listener {

    private final Registry registry;

    public DialogListener(Registry registry) {
        this.registry = registry;
    }

    @EventHandler
    public void onClick(PlayerCustomClickEvent event) {
        if (!event.getIdentifier().namespace().equals(DialogDisplay.CLOSE_KEY.namespace())) return;
        if (!(event.getCommonConnection() instanceof PlayerGameConnection connection)) return;
        Player player = connection.getPlayer();
        if (event.getIdentifier().equals(DialogDisplay.CLOSE_KEY)) {
            registry.display().closeDialog(player);
            return;
        }
        String path = event.getIdentifier().value();
        registry.scheduler().runTask(() -> registry.hub().click(player, path));
    }

    // Another screen took over; the next tick must not paint over it.
    @EventHandler(ignoreCancelled = true)
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (event.getPlayer() instanceof Player player) release(player.getUniqueId());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        release(event.getEntity().getUniqueId());
    }

    private void release(UUID player) {
        registry.display().releaseDialog(player);
        registry.hub().release(player);
    }
}
