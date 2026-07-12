package com.customboss.listeners;

import com.customboss.CustomBossPlugin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public class ChatInputListener implements Listener {

    private final CustomBossPlugin plugin;

    public ChatInputListener(CustomBossPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onChat(AsyncPlayerChatEvent e) {
        Player player = e.getPlayer();
        if (!plugin.getChatInputManager().isPending(player.getUniqueId())) return;

        e.setCancelled(true);
        String message = e.getMessage();
        plugin.getServer().getScheduler().runTask(plugin, () -> plugin.getChatInputManager().handle(player, message));
    }
}
