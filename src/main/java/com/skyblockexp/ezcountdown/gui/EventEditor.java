package com.skyblockexp.ezcountdown.gui;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.api.model.EventSettings;
import com.skyblockexp.ezcountdown.util.MaterialCompat;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/** Editor menu for a countdown's display name and {@code event} section. */
public final class EventEditor {
    public static final int DISPLAY_NAME = 0;
    public static final int DESCRIPTION = 1;
    public static final int LOCATION = 2;
    public static final int JOIN_WINDOW = 3;
    public static final int REWARDS = 4;
    public static final int HIDDEN = 5;
    public static final int REMINDER_SOUND = 6;
    public static final int BACK = 8;

    private static final String PREFIX = ChatColor.DARK_PURPLE + "Event: ";

    public void open(Player player, Countdown countdown) {
        EventSettings event = countdown.getEventSettings();
        Inventory inv = Bukkit.createInventory(null, 9, PREFIX + countdown.getName());

        inv.setItem(DISPLAY_NAME, button("NAME_TAG", "PAPER", "Display Name",
                List.of("Current: " + countdown.getDisplayName()),
                "Click to type a name, or 'none'"));
        inv.setItem(DESCRIPTION, button("BOOK", "PAPER", "Description",
                event.description().isEmpty() ? List.of("(none)") : event.description(),
                "Click to type it; use | for a new line", "Type 'none' to remove"));
        inv.setItem(LOCATION, button("COMPASS", "PAPER", "Join Location",
                List.of("Current: " + (event.location() == null ? "(none)" : event.location())),
                "Left-click: set to where you stand", "Right-click: remove"));
        inv.setItem(JOIN_WINDOW, button("CLOCK", "WATCH", "Join Window",
                List.of("Current: " + (event.joinWindowSeconds() == null ? "(default)" : event.joinWindowSeconds() + "s")),
                "Click to type a duration, or 'none'"));
        inv.setItem(REWARDS, button("CHEST", "CHEST", "Rewards",
                event.rewards().isEmpty() ? List.of("(none)") : event.rewards(),
                "Left-click: add a console command", "Right-click: remove all"));
        inv.setItem(HIDDEN, button("ENDER_PEARL", "ENDER_PEARL", "Hidden From Events List",
                List.of("Hidden: " + event.hidden()), "Click to toggle"));
        inv.setItem(REMINDER_SOUND, button("NOTE_BLOCK", "NOTE_BLOCK", "Reminder Sound",
                List.of("Current: " + (event.reminderSound() == null ? "(default)" : event.reminderSound())),
                "Click to type a sound, or 'none'"));
        inv.setItem(BACK, button("ARROW", "ARROW", "Back", List.of()));
        player.openInventory(inv);
    }

    private static ItemStack button(String material, String fallback, String name, List<String> values, String... hints) {
        ItemStack item = new ItemStack(MaterialCompat.resolve(material, fallback));
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.AQUA + name);
        List<String> lore = new ArrayList<>();
        for (String value : values) lore.add(ChatColor.GRAY + value);
        for (String hint : hints) lore.add(ChatColor.DARK_GRAY + hint);
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public static String getPrefix() { return PREFIX; }
}
