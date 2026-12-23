package com.skyblockexp.ezcountdown.hub;

import com.skyblockexp.ezcountdown.bootstrap.Registry;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The hub as Paper dialogs (1.21.7+).
 *
 * <p>Every screen uses {@code after_action: none}, so the client keeps it up until the next one
 * arrives. With the default ({@code close}) the game would show through for a moment between
 * screens. Clicks carry a key that maps back to a hub command, so a ticking screen can be re-sent
 * every second without piling up callbacks.
 */
@SuppressWarnings("UnstableApiUsage")
final class HubDialog implements HubView {

    private static final int WIDTH = 260;

    private final ClickKeys keys;

    HubDialog(Registry registry, ClickKeys keys) {
        this.keys = keys;
    }

    @Override
    public void show(Player player, HubScreen screen) {
        List<ActionButton> buttons = new ArrayList<>();
        for (HubScreen.Button button : screen.buttons()) {
            // Group headers are narrower, so they do not read as something to press.
            buttons.add(button.command() == null ? button(button.label(), "noop", 140)
                    : button(button.label(), button.command(), WIDTH));
        }
        List<DialogBody> body = new ArrayList<>();
        if (!screen.body().isEmpty()) {
            body.add(DialogBody.plainMessage(component(String.join("\n", screen.body())), WIDTH));
        }
        ActionButton close = button(keys.closeLabel(), "close", 150);
        Dialog dialog = Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(component(screen.title()))
                        .body(body)
                        .canCloseWithEscape(true)
                        .pause(false)
                        .afterAction(DialogBase.DialogAfterAction.NONE)
                        .build())
                .type(DialogType.multiAction(buttons).columns(1).exitAction(close).build()));
        player.showDialog(dialog);
    }

    @Override
    public void close(Player player) {
        player.closeDialog();
    }

    private ActionButton button(String label, String command, int width) {
        Key key = Key.key(ClickKeys.NAMESPACE, keys.path(command));
        return ActionButton.create(component(label), null, width, DialogAction.customClick(key, null));
    }

    private static Component component(String legacy) {
        return LegacyComponentSerializer.legacySection().deserialize(legacy);
    }
}
