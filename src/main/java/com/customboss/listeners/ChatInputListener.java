package com.customboss.listeners;

import com.customboss.CustomBossPlugin;
import com.customboss.gui.MainMenuGUI;
import com.customboss.manager.BossManager;
import com.customboss.model.BossTemplate;
import com.customboss.util.InputManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public class ChatInputListener implements Listener {

    private final CustomBossPlugin plugin;
    private final InputManager inputManager;
    private final BossManager bossManager;

    public ChatInputListener(CustomBossPlugin plugin) {
        this.plugin = plugin;
        this.inputManager = plugin.getInputManager();
        this.bossManager = plugin.getBossManager();
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (!inputManager.isAwaiting(player.getUniqueId())) return;

        event.setCancelled(true);
        InputManager.PendingInput pending = inputManager.poll(player.getUniqueId());
        String message = event.getMessage().trim();

        Bukkit.getScheduler().runTask(plugin, () -> handle(player, pending, message));
    }

    private void handle(Player player, InputManager.PendingInput pending, String message) {
        if (message.equalsIgnoreCase("cancel")) {
            player.sendMessage(ChatColor.GRAY + "Cancelled.");
            return;
        }

        // Special case: creating a brand new boss via the "+" button in the list GUI
        if ("__NEW__".equals(pending.bossId) && pending.type == InputManager.InputType.NAME) {
            String id = message.replaceAll("\\s+", "_");
            if (bossManager.exists(id)) {
                player.sendMessage(ChatColor.RED + "A boss with that ID already exists.");
                return;
            }
            BossTemplate t = bossManager.create(id);
            player.sendMessage(ChatColor.GREEN + "Created boss '" + id + "'. Opening editor...");
            MainMenuGUI.open(player, t);
            return;
        }

        BossTemplate t = bossManager.get(pending.bossId);
        if (t == null) {
            player.sendMessage(ChatColor.RED + "That boss no longer exists.");
            return;
        }

        switch (pending.type) {
            case HEALTH: {
                Double val = parseDouble(message);
                if (val == null || val <= 0) {
                    player.sendMessage(ChatColor.RED + "Invalid number. Health must be a positive number.");
                    return;
                }
                t.setHealth(val);
                player.sendMessage(ChatColor.GREEN + "Health set to " + val);
                break;
            }
            case DAMAGE: {
                Double val = parseDouble(message);
                if (val == null || val < 0) {
                    player.sendMessage(ChatColor.RED + "Invalid number. Damage must be zero or positive.");
                    return;
                }
                t.setDamage(val);
                player.sendMessage(ChatColor.GREEN + "Damage set to " + val);
                break;
            }
            case SPEED: {
                Double val = parseDouble(message);
                if (val == null || val < 0 || val > 5) {
                    player.sendMessage(ChatColor.RED + "Invalid number. Speed should be between 0 and 5 (0.2-0.3 is normal).");
                    return;
                }
                t.setSpeed(val);
                player.sendMessage(ChatColor.GREEN + "Speed set to " + val);
                break;
            }
            case NAME: {
                if (message.length() > 64) {
                    player.sendMessage(ChatColor.RED + "Name too long (max 64 characters).");
                    return;
                }
                t.setDisplayName(message);
                player.sendMessage(ChatColor.GREEN + "Display name updated.");
                break;
            }
        }

        bossManager.saveAll();
        MainMenuGUI.open(player, t);
    }

    private Double parseDouble(String s) {
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
