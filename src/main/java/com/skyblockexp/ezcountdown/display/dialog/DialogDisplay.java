package com.skyblockexp.ezcountdown.display.dialog;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.display.DisplayHandler;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.UnaryOperator;

/**
 * Displays countdown information as a Paper {@link Dialog}.
 *
 * <p><strong>Opened once per run.</strong> Each player gets the dialog once per run of a
 * countdown (a run is identified by its target instant), so closing it is final for that run.
 *
 * <p>By default it shows the time at that moment. With {@code display.dialog.live} it ticks: the
 * text cannot be edited in place, so a replacement dialog is sent while it is still on screen.
 * Those use {@code after_action: none} so the game never shows through, and every way of closing
 * goes through the server ({@link #close}), which stops the updates.
 *
 * <p>This class is intentionally scoped to Paper 1.21.7+ servers; the plugin's
 * {@link DialogDisplayValidator} ensures it is never instantiated on runtimes
 * that lack the API.
 */
@SuppressWarnings("UnstableApiUsage")
public class DialogDisplay implements DisplayHandler {

    /** Per player: countdown name to the target instant of the run already shown. */
    private final Map<UUID, Map<String, Instant>> shown = new HashMap<>();

    /** Per player: the countdown whose dialog may still be on screen. */
    private final Map<UUID, String> onScreen = new HashMap<>();

    /** Click id of the Close button; one fixed id, so ticking does not pile up callbacks. */
    static final Key CLOSE_KEY = Key.key("ezcountdown", "dialog_close");

    /** Per player: the text currently in their dialog, to skip updates that change nothing. */
    private final Map<UUID, String> sent = new HashMap<>();

    private final boolean live;

    /** Applies the colour codes of a display name, as in messages. */
    private final UnaryOperator<String> formatter;

    /** Told when a countdown dialog takes over a player's screen. */
    private java.util.function.Consumer<UUID> onShow = player -> {};

    public void setOnShow(java.util.function.Consumer<UUID> onShow) {
        this.onShow = onShow;
    }

    public DialogDisplay(boolean live) {
        this(live, UnaryOperator.identity());
    }

    public DialogDisplay(boolean live, UnaryOperator<String> formatter) {
        this.live = live;
        this.formatter = formatter;
    }

    /** The player pressed Close or Escape. */
    public void close(Player player) {
        onScreen.remove(player.getUniqueId());
        closeDialogSafely(player);
    }

    @Override
    public void display(Countdown countdown, String message, long remainingSeconds) {
        if (remainingSeconds <= 0L) {
            clear(countdown);
            return;
        }
        prune();

        String name = countdown.getName();
        Instant run = countdown.getTargetInstant();

        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID uid = player.getUniqueId();
            if (!countdown.isVisibleTo(player)) {
                if (name.equals(onScreen.get(uid))) {
                    onScreen.remove(uid);
                    closeDialogSafely(player);
                }
                continue;
            }
            Map<String, Instant> runs = shown.computeIfAbsent(uid, k -> new HashMap<>());
            boolean sameRun = runs.containsKey(name) && Objects.equals(runs.get(name), run);
            // Already shown: only a ticking dialog that is still on screen gets new text.
            if (sameRun && !(live && name.equals(onScreen.get(uid)) && !message.equals(sent.get(uid)))) continue;
            runs.put(name, run);
            onScreen.put(uid, name);
            sent.put(uid, message);
            onShow.accept(uid);
            showDialogToPlayer(player, countdown, message);
        }
    }

    /**
     * Forget that a countdown dialog is on this player's screen, because they closed it or another
     * dialog replaced it. Ending the countdown will then not close whatever they are looking at.
     */
    public void release(UUID player) {
        onScreen.remove(player);
    }

    @Override
    public void clear(Countdown countdown) {
        String name = countdown.getName();
        for (Map.Entry<UUID, Map<String, Instant>> entry : shown.entrySet()) {
            if (entry.getValue().remove(name) == null && !name.equals(onScreen.get(entry.getKey()))) continue;
            if (name.equals(onScreen.get(entry.getKey()))) {
                onScreen.remove(entry.getKey());
                Player player = Bukkit.getPlayer(entry.getKey());
                if (player != null) closeDialogSafely(player);
            }
        }
    }

    @Override
    public void clearAll() {
        for (UUID uid : onScreen.keySet()) {
            Player player = Bukkit.getPlayer(uid);
            if (player != null) closeDialogSafely(player);
        }
        onScreen.clear();
        shown.clear();
    }

    void showDialogToPlayer(Player player, Countdown countdown, String message) {
        try {
            ActionButton close = ActionButton.create(
                    Component.text("Close", NamedTextColor.GRAY),
                    Component.text("Dismiss this dialog"),
                    200,
                    DialogAction.customClick(CLOSE_KEY, null));
            Dialog dialog = Dialog.create(builder -> builder.empty()
                    .base(DialogBase.builder(
                                    LegacyComponentSerializer.legacySection()
                                            .deserialize(formatter.apply(countdown.getDisplayName()))
                                            .colorIfAbsent(NamedTextColor.GOLD))
                            .body(List.of(DialogBody.plainMessage(
                                    LegacyComponentSerializer.legacySection().deserialize(message))))
                            .canCloseWithEscape(true)
                            .pause(false)
                            .afterAction(live ? DialogBase.DialogAfterAction.NONE
                                    : DialogBase.DialogAfterAction.CLOSE)
                            .build())
                    .type(DialogType.notice(close)));
            player.showDialog(dialog);
        } catch (Exception e) {
            // Defensive: API may behave unexpectedly on edge-case server builds
            Bukkit.getLogger().fine("EzCountdown: failed to show dialog to " + player.getName() + ": " + e.getMessage());
        }
    }

    private void closeDialogSafely(Player player) {
        try {
            player.closeDialog();
        } catch (Exception ignored) {}
    }

    /** Forget players who left, so they see running dialogs again when they rejoin. */
    private void prune() {
        shown.keySet().removeIf(uid -> Bukkit.getPlayer(uid) == null);
        onScreen.keySet().removeIf(uid -> Bukkit.getPlayer(uid) == null);
        sent.keySet().removeIf(uid -> Bukkit.getPlayer(uid) == null);
    }
}
