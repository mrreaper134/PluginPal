package com.customboss.gui;

import org.bukkit.entity.Player;
import org.bukkit.ChatColor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Since plain GUIs can't easily take free text, numeric/string fields (health,
 * damage, name, prices, chances...) are entered via chat. The player is prompted,
 * their next chat message is captured and cancelled from public chat, and the
 * provided callback is invoked with the raw text.
 */
public class ChatInputManager {

    private final Map<UUID, Consumer<String>> pending = new HashMap<>();

    public void request(Player player, String prompt, Consumer<String> callback) {
        pending.put(player.getUniqueId(), callback);
        player.closeInventory();
        player.sendMessage(ChatColor.GOLD + prompt);
        player.sendMessage(ChatColor.GRAY + "Type your value in chat, or 'cancel' to abort.");
    }

    public boolean isPending(UUID uuid) {
        return pending.containsKey(uuid);
    }

    public void handle(Player player, String message) {
        Consumer<String> callback = pending.remove(player.getUniqueId());
        if (callback == null) return;
        if (message.equalsIgnoreCase("cancel")) {
            player.sendMessage(ChatColor.RED + "Cancelled.");
            return;
        }
        callback.accept(message);
    }
}
