package com.lootdrops.listener;

import com.lootdrops.LootDropsPlugin;
import com.lootdrops.util.InputManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public class ChatInputListener implements Listener {

    private final LootDropsPlugin plugin;

    public ChatInputListener(LootDropsPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        InputManager inputManager = plugin.getGuiManager().getInputManager();
        if (!inputManager.hasPending(player)) return;

        event.setCancelled(true);
        String message = event.getMessage().trim();
        InputManager.PendingInput pending = inputManager.get(player);
        inputManager.clear(player);

        Bukkit.getScheduler().runTask(plugin, () -> {
            if (message.equalsIgnoreCase("cancel")) {
                player.sendMessage(ChatColor.RED + "Cancelled.");
                if (pending.onCancel != null) pending.onCancel.run();
                return;
            }
            try {
                pending.onComplete.accept(message);
            } catch (Exception ex) {
                player.sendMessage(ChatColor.RED + "Invalid input: " + ex.getMessage());
            }
        });
    }
}
