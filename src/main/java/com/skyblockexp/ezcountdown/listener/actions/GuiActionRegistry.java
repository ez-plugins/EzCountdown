package com.skyblockexp.ezcountdown.listener.actions;

import com.skyblockexp.ezcountdown.gui.CommandsEditor;
import com.skyblockexp.ezcountdown.gui.DisplayEditor;
import com.skyblockexp.ezcountdown.gui.EditorMenu;
import com.skyblockexp.ezcountdown.gui.EventEditor;
import com.skyblockexp.ezcountdown.manager.CountdownManager;
import com.skyblockexp.ezcountdown.manager.MessageManager;
import com.skyblockexp.ezcountdown.listener.ChatInputListener;
import com.skyblockexp.ezcountdown.bootstrap.Registry;
import org.bukkit.event.inventory.ClickType;

import java.util.Optional;

public class GuiActionRegistry {
    private final OpenEditorAction openEditorAction;
    private final PreviewCountdownAction previewAction;
    private final DeleteCountdownAction deleteAction;
    private final ToggleRunningAction toggleRunningAction;
    private final OpenDisplayEditorAction openDisplayEditorAction;
    private final EditDurationOrTargetAction editDurationOrTargetAction;
    private final OpenCommandsEditorAction openCommandsEditorAction;
    private final EditFormatMessageAction editFormatMessageAction;
    private final ToggleAutoRestartAction toggleAutoRestartAction;
    private final EditStartMessageAction editStartMessageAction;
    private final EditStartCountdownTargetAction editStartCountdownTargetAction;
    private final EditEndMessageAction editEndMessageAction;
    private final EditStartSoundAction editStartSoundAction;
    private final EditEndSoundAction editEndSoundAction;
    private final ToggleDisplayTypeAction toggleDisplayTypeAction;
    private final EditVisibilityPermissionAction editVisibilityPermissionAction;
    private final EditAudienceWorldsAction editAudienceWorldsAction;
    private final ToggleScopeAction toggleScopeAction;
    private final CommandsEditorActions commandsEditorActions;
    private final EventEditor eventEditor = new EventEditor();
    private final EventEditorActions eventEditorActions;

    public GuiActionRegistry(CountdownManager manager, MessageManager messageManager, ChatInputListener chatInputListener, Registry registry, EditorMenu editorMenu, DisplayEditor displayEditor, CommandsEditor commandsEditor) {
        this.openEditorAction = new OpenEditorAction(editorMenu);
        this.previewAction = new PreviewCountdownAction(messageManager, manager);
        this.deleteAction = new DeleteCountdownAction(manager, messageManager, registry);
        this.toggleRunningAction = new ToggleRunningAction(manager, messageManager);
        this.openDisplayEditorAction = new OpenDisplayEditorAction(displayEditor);
        this.editDurationOrTargetAction = new EditDurationOrTargetAction(manager, messageManager, chatInputListener, registry);
        this.openCommandsEditorAction = new OpenCommandsEditorAction(commandsEditor);
        this.editFormatMessageAction = new EditFormatMessageAction(manager, messageManager, chatInputListener, registry);
        this.toggleAutoRestartAction = new ToggleAutoRestartAction(manager, messageManager, editorMenu);
        this.editStartMessageAction = new EditStartMessageAction(manager, messageManager, chatInputListener, registry);
        this.editStartCountdownTargetAction = new EditStartCountdownTargetAction(manager, messageManager, chatInputListener, registry);
        this.editEndMessageAction = new EditEndMessageAction(manager, messageManager, chatInputListener, registry);
        this.editStartSoundAction = new EditStartSoundAction(manager, messageManager, chatInputListener, registry);
        this.editEndSoundAction = new EditEndSoundAction(manager, messageManager, chatInputListener, registry);
        this.toggleDisplayTypeAction = new ToggleDisplayTypeAction(manager, messageManager, displayEditor);
        this.editVisibilityPermissionAction = new EditVisibilityPermissionAction(manager, messageManager, chatInputListener, registry);
        this.editAudienceWorldsAction = new EditAudienceWorldsAction(manager, messageManager, chatInputListener, registry);
        this.toggleScopeAction = new ToggleScopeAction(manager, messageManager, editorMenu);
        this.commandsEditorActions = new CommandsEditorActions(manager, messageManager, chatInputListener, commandsEditor, registry);
        this.eventEditorActions = new EventEditorActions(manager, messageManager, chatInputListener, registry, editorMenu, eventEditor);
    }

    public Optional<GuiAction> forMainGuiClick(ClickType clickType) {
        return switch (clickType) {
            case LEFT -> Optional.of(openEditorAction);
            case RIGHT -> Optional.of(previewAction);
            case SHIFT_RIGHT -> Optional.of(deleteAction);
            default -> Optional.empty();
        };
    }

    public Optional<GuiAction> forEditorSlot(int slot) {
        return switch (slot) {
            case 0 -> Optional.of(toggleRunningAction);
            case 1 -> Optional.of(openDisplayEditorAction);
            case 2 -> Optional.of(editDurationOrTargetAction);
            case 3 -> Optional.of(openCommandsEditorAction);
            case 4 -> Optional.of(editFormatMessageAction);
            case 5 -> Optional.of(toggleAutoRestartAction);
            case 6 -> Optional.of(editStartMessageAction);
            case 7 -> Optional.of(editStartCountdownTargetAction);
            case 8 -> Optional.of(editEndMessageAction);
            case 9 -> Optional.of(editStartSoundAction);
            case 10 -> Optional.of(editEndSoundAction);
            case 11 -> Optional.of(editVisibilityPermissionAction);
            case 12 -> Optional.of(editAudienceWorldsAction);
            case 13 -> Optional.of(toggleScopeAction);
            case 14 -> Optional.of((event, player, cdName, countdown) -> {
                countdown.ifPresent(cd -> eventEditor.open(player, cd));
                return ActionResult.handled();
            });
            default -> Optional.empty();
        };
    }

    public Optional<GuiAction> forEventEditor() {
        return Optional.of(eventEditorActions);
    }

    public Optional<GuiAction> forDisplaySlot(int slot) {
        return Optional.of(toggleDisplayTypeAction);
    }

    public Optional<GuiAction> forCommands() {
        return Optional.of(commandsEditorActions);
    }
}
