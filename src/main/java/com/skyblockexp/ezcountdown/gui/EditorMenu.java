package com.skyblockexp.ezcountdown.gui;

import com.skyblockexp.ezcountdown.api.model.Countdown;
import com.skyblockexp.ezcountdown.command.CountdownPermissions;
import com.skyblockexp.ezcountdown.manager.CountdownManager;
import com.skyblockexp.ezcountdown.manager.MessageManager;
import com.skyblockexp.ezcountdown.util.TimeFormat;
import com.skyblockexp.ezcountdown.util.DurationParser;
import com.skyblockexp.ezcountdown.listener.ChatInputListener;
import com.skyblockexp.ezcountdown.api.model.CountdownType;
import com.skyblockexp.ezcountdown.display.DisplayType;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import com.skyblockexp.ezcountdown.util.MaterialCompat;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.time.Instant;
import java.util.List;

public final class EditorMenu {
    private static final String PREFIX = ChatColor.DARK_AQUA + "Edit: ";

    private final CountdownManager manager;
    private final ChatInputListener chatInputListener;
    private final MessageManager messageManager;
    private final com.skyblockexp.ezcountdown.bootstrap.Registry registry;

    public EditorMenu(CountdownManager manager, ChatInputListener chatInputListener, MessageManager messageManager, com.skyblockexp.ezcountdown.bootstrap.Registry registry) {
        this.manager = manager;
        this.chatInputListener = chatInputListener;
        this.messageManager = messageManager;
        this.registry = registry;
    }

    public void openEditor(Player player, Countdown countdown) {
        String title = PREFIX + countdown.getName();
        Inventory inv = Bukkit.createInventory(null, 18, title);
        ItemStack run = new ItemStack(countdown.isRunning() ? MaterialCompat.resolve("LIME_CONCRETE", "LIME_WOOL", "WOOL") : MaterialCompat.resolve("RED_CONCRETE", "RED_WOOL", "WOOL"));
        ItemMeta rm = run.getItemMeta();
        rm.setDisplayName((countdown.isRunning() ? ChatColor.GREEN : ChatColor.RED) + "Toggle Running");
        rm.setLore(List.of(ChatColor.GRAY + "Currently: " + (countdown.isRunning() ? "Running" : "Stopped")));
        run.setItemMeta(rm);
        inv.setItem(0, run);

        ItemStack displays = new ItemStack(Material.ARMOR_STAND);
        ItemMeta dm2 = displays.getItemMeta();
        dm2.setDisplayName(ChatColor.AQUA + "Edit Display Types");
        dm2.setLore(List.of(ChatColor.GRAY + countdown.getDisplayTypes().toString()));
        displays.setItemMeta(dm2);
        inv.setItem(1, displays);

        ItemStack duration = new ItemStack(Material.CLOCK);
        ItemMeta dm = duration.getItemMeta();
        dm.setDisplayName(ChatColor.GOLD + "Edit Duration/Target");
        dm.setLore(List.of(ChatColor.GRAY + "Type: " + countdown.getType().name()));
        duration.setItemMeta(dm);
        inv.setItem(2, duration);

        ItemStack cmds = new ItemStack(Material.WRITABLE_BOOK);
        ItemMeta cm = cmds.getItemMeta();
        cm.setDisplayName(ChatColor.YELLOW + "Edit End Commands");
        cm.setLore(List.of(ChatColor.GRAY + "Commands: " + countdown.getEndCommands().size()));
        cmds.setItemMeta(cm);
        inv.setItem(3, cmds);

        ItemStack format = new ItemStack(Material.PAPER);
        ItemMeta fm = format.getItemMeta();
        fm.setDisplayName(ChatColor.YELLOW + "Edit Format Message");
        String resolvedFormat = messageManager.formatWithPrefix(countdown.getFormatMessage(), java.util.Map.of("name", countdown.getDisplayName()));
        fm.setLore(List.of(resolvedFormat == null ? "" : resolvedFormat));
        format.setItemMeta(fm);
        inv.setItem(4, format);

        ItemStack start = new ItemStack(MaterialCompat.resolve("FIREWORK_ROCKET", "FIREWORK"));
        ItemMeta sm = start.getItemMeta();
        sm.setDisplayName(ChatColor.AQUA + "Edit Start Message");
        String resolvedStart = messageManager.formatWithPrefix(countdown.getStartMessage(), java.util.Map.of("name", countdown.getDisplayName()));
        sm.setLore(List.of(resolvedStart == null ? "" : resolvedStart));
        start.setItemMeta(sm);
        inv.setItem(6, start);

        ItemStack auto = new ItemStack(Material.LEVER);
        ItemMeta am = auto.getItemMeta();
        boolean enabled = countdown.isAutoRestart();
        am.setDisplayName((enabled ? ChatColor.GREEN : ChatColor.RED) + "Auto Restart");
        am.setLore(List.of(ChatColor.GRAY + "Enabled: " + (enabled ? "true" : "false"), ChatColor.GRAY + "Toggle to restart on end"));
        auto.setItemMeta(am);
        inv.setItem(5, auto);

        ItemStack startTarget = new ItemStack(Material.NAME_TAG);
        ItemMeta stm = startTarget.getItemMeta();
        stm.setDisplayName(ChatColor.AQUA + "Start Countdown On End");
        String target = countdown.getStartCountdown() == null ? "(none)" : countdown.getStartCountdown();
        stm.setLore(List.of(ChatColor.GRAY + "Target: " + target, ChatColor.GRAY + "Click to set or clear"));
        startTarget.setItemMeta(stm);
        inv.setItem(7, startTarget);

        ItemStack end = new ItemStack(MaterialCompat.resolve("BELL", "PAPER"));
        ItemMeta em = end.getItemMeta();
        em.setDisplayName(ChatColor.RED + "Edit End Message");
        String resolvedEnd = messageManager.formatWithPrefix(countdown.getEndMessage(), java.util.Map.of("name", countdown.getDisplayName()));
        em.setLore(List.of(resolvedEnd == null ? "" : resolvedEnd));
        end.setItemMeta(em);
        inv.setItem(8, end);

        ItemStack startSound = new ItemStack(Material.NOTE_BLOCK);
        ItemMeta ssm = startSound.getItemMeta();
        ssm.setDisplayName(ChatColor.AQUA + "Edit Start Sound");
        String startSoundName = countdown.getStartSound() == null ? "(none)" : countdown.getStartSound();
        ssm.setLore(List.of(
            ChatColor.GRAY + "Current: " + startSoundName,
            ChatColor.DARK_GRAY + "Type a Bukkit Sound enum name",
            ChatColor.DARK_GRAY + "Type 'none' to disable"
        ));
        startSound.setItemMeta(ssm);
        inv.setItem(9, startSound);

        ItemStack endSound = new ItemStack(MaterialCompat.resolve("JUKEBOX", "NOTE_BLOCK"));
        ItemMeta esm = endSound.getItemMeta();
        esm.setDisplayName(ChatColor.RED + "Edit End Sound");
        String endSoundName = countdown.getEndSound() == null ? "(none)" : countdown.getEndSound();
        esm.setLore(List.of(
            ChatColor.GRAY + "Current: " + endSoundName,
            ChatColor.DARK_GRAY + "Type a Bukkit Sound enum name",
            ChatColor.DARK_GRAY + "Type 'none' to disable"
        ));
        endSound.setItemMeta(esm);
        inv.setItem(10, endSound);

        ItemStack perm = new ItemStack(MaterialCompat.resolve("TRIPWIRE_HOOK", "LEVER"));
        ItemMeta pm = perm.getItemMeta();
        pm.setDisplayName(ChatColor.LIGHT_PURPLE + "Edit Visibility Permission");
        String permValue = countdown.getVisibilityPermission() == null ? "(everyone)" : countdown.getVisibilityPermission();
        pm.setLore(List.of(
            ChatColor.GRAY + "Current: " + permValue,
            ChatColor.DARK_GRAY + "Type a permission node",
            ChatColor.DARK_GRAY + "Type 'none' to show to everyone"
        ));
        perm.setItemMeta(pm);
        inv.setItem(11, perm);

        ItemStack worlds = new ItemStack(MaterialCompat.resolve("GRASS_BLOCK", "GRASS"));
        ItemMeta wm = worlds.getItemMeta();
        wm.setDisplayName(ChatColor.GREEN + "Edit Audience Worlds");
        String worldValue = countdown.getAudienceWorlds().isEmpty() ? "(all worlds)" : String.join(", ", new java.util.TreeSet<>(countdown.getAudienceWorlds()));
        wm.setLore(List.of(
            ChatColor.GRAY + "Current: " + worldValue,
            ChatColor.DARK_GRAY + "Type world names separated by spaces",
            ChatColor.DARK_GRAY + "Type 'none' for all worlds"
        ));
        worlds.setItemMeta(wm);
        inv.setItem(12, worlds);

        boolean perPlayer = countdown.getScope() == com.skyblockexp.ezcountdown.api.model.CountdownScope.PLAYER;
        ItemStack scope = new ItemStack(MaterialCompat.resolve("PLAYER_HEAD", "SKULL_ITEM"));
        ItemMeta scm = scope.getItemMeta();
        scm.setDisplayName(ChatColor.GOLD + "Toggle Per-Player Scope");
        scm.setLore(List.of(
            ChatColor.GRAY + "Scope: " + (perPlayer ? "PLAYER (each player runs their own)" : "GLOBAL (shared)"),
            ChatColor.DARK_GRAY + "Only duration/manual countdowns can be per-player"
        ));
        scope.setItemMeta(scm);
        inv.setItem(13, scope);

        ItemStack event = new ItemStack(MaterialCompat.resolve("CHEST", "CHEST"));
        ItemMeta evm = event.getItemMeta();
        evm.setDisplayName(ChatColor.LIGHT_PURPLE + "Event Settings");
        evm.setLore(List.of(ChatColor.GRAY + "Name, description, location, rewards"));
        event.setItemMeta(evm);
        inv.setItem(14, event);

        player.openInventory(inv);
    }

    public static String getPrefix() { return PREFIX; }
}
