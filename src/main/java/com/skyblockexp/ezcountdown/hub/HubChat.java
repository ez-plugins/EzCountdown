package com.skyblockexp.ezcountdown.hub;

import com.skyblockexp.ezcountdown.bootstrap.Registry;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.entity.Player;

/** The hub in chat, for servers without the dialog API. Each line that does something is clickable. */
final class HubChat implements HubView {

    private final HubService hub;

    HubChat(Registry registry, HubService hub) {
        this.hub = hub;
    }

    void openList(Player player) {
        show(player, hub.listScreen(player));
    }

    @Override
    public void show(Player player, HubScreen screen) {
        player.sendMessage(screen.title());
        screen.body().forEach(player::sendMessage);
        for (HubScreen.Button button : screen.buttons()) {
            if (button.command() == null) {
                player.sendMessage(button.label());
                continue;
            }
            // Refresh in chat would only repeat the list that is already on screen.
            if (button.command().startsWith("refresh")) continue;
            BaseComponent[] line = TextComponent.fromLegacyText("  " + button.label());
            ClickEvent click = new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/countdown events " + button.command());
            for (BaseComponent part : line) part.setClickEvent(click);
            send(player, line);
        }
    }

    private static void send(Player player, BaseComponent[] line) {
        try {
            player.spigot().sendMessage(line);
        } catch (UnsupportedOperationException ex) {
            player.sendMessage(TextComponent.toLegacyText(line)); // test servers without components
        }
    }
}
