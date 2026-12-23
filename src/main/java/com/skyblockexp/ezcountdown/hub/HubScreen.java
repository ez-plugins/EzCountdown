package com.skyblockexp.ezcountdown.hub;

import java.util.List;

/** One screen of the hub, independent of whether it is drawn as a dialog or in chat. */
public record HubScreen(String title, List<String> body, List<Button> buttons) {

    /** @param command what {@link HubService#perform} runs when pressed; null for a group header */
    public record Button(String label, String command) {}
}
