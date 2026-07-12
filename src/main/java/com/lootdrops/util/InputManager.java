package com.lootdrops.util;

import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Lets GUIs request a line of free-text chat input from a player (e.g. to rename a crate,
 * or set a numeric value) without needing a full anvil-GUI dependency.
 */
public class InputManager {

    public static class PendingInput {
        public final String prompt;
        public final Consumer<String> onComplete;
        public final Runnable onCancel;

        public PendingInput(String prompt, Consumer<String> onComplete, Runnable onCancel) {
            this.prompt = prompt;
            this.onComplete = onComplete;
            this.onCancel = onCancel;
        }
    }

    private final Map<UUID, PendingInput> pending = new ConcurrentHashMap<>();

    public void request(Player player, String prompt, Consumer<String> onComplete) {
        request(player, prompt, onComplete, null);
    }

    public void request(Player player, String prompt, Consumer<String> onComplete, Runnable onCancel) {
        pending.put(player.getUniqueId(), new PendingInput(prompt, onComplete, onCancel));
        player.sendMessage(org.bukkit.ChatColor.GOLD + "" + org.bukkit.ChatColor.BOLD + "LootDrops " + org.bukkit.ChatColor.RESET
                + org.bukkit.ChatColor.YELLOW + prompt);
        player.sendMessage(org.bukkit.ChatColor.GRAY + "Type " + org.bukkit.ChatColor.RED + "cancel" + org.bukkit.ChatColor.GRAY + " to abort.");
    }

    public boolean hasPending(Player player) {
        return pending.containsKey(player.getUniqueId());
    }

    public PendingInput get(Player player) {
        return pending.get(player.getUniqueId());
    }

    public void clear(Player player) {
        pending.remove(player.getUniqueId());
    }
}
