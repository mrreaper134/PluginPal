package com.example.antiinflationshop.shop;

import com.example.antiinflationshop.AntiInflationShop;
import com.example.antiinflationshop.config.ConfigManager;
import com.example.antiinflationshop.gui.AdminShopGUI;
import com.example.antiinflationshop.gui.ShopGUI;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class ShopManager {

    private final AntiInflationShop plugin;
    private final ConfigManager configManager;

    public ShopManager(AntiInflationShop plugin, ConfigManager configManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    public void openShopGUI(Player player) {
        new ShopGUI(plugin).openInventory(player);
    }

    public void openAdminShopGUI(Player player) {
        if (player.hasPermission("antiinflationshop.admin")) {
            new AdminShopGUI(plugin).openInventory(player);
        } else {
            player.sendMessage(org.bukkit.ChatColor.RED + "You do not have permission to open the admin shop.");
        }
    }

    // This method could handle more complex shop logic if needed, like
    // managing NPC interactions or different shop types.
    // For now, it's mostly a placeholder.
    public void processPlayerShopInteraction(Player player, ItemStack itemStack, boolean isBuying) {
        // Logic for buying/selling is handled within ShopGUI and ConfigManager
        // This method might be used for future expansion.
    }
}
