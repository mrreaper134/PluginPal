package com.example.antiinflationshop.gui;

import com.example.antiinflationshop.AntiInflationShop;
import com.example.antiinflationshop.shop.ShopItem;
import com.example.antiinflationshop.utils.ItemBuilder;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ShopGUI implements InventoryHolder {

    private final AntiInflationShop plugin;
    private final Inventory inventory;
    private static final int INVENTORY_SIZE = 54;
    private static final int SHOP_ITEM_START_SLOT = 0;
    private static final int SHOP_ITEM_END_SLOT = 44;
    private static final int ITEMS_PER_ROW = 9;

    private final DecimalFormat formatter = new DecimalFormat("#0.00");

    public ShopGUI(AntiInflationShop plugin) {
        this.plugin = plugin;
        this.inventory = Bukkit.createInventory(this, INVENTORY_SIZE, ChatColor.DARK_BLUE + "Shop");
        setupInventory();
    }

    private void setupInventory() {
        // Clear existing items (if any)
        inventory.clear();

        // Add shop items from ConfigManager
        int slot = SHOP_ITEM_START_SLOT;
        for (Map.Entry<String, ShopItem> entry : plugin.getConfigManager().getShopItems().entrySet()) {
            if (slot >= SHOP_ITEM_END_SLOT) break; // Prevent overflow

            ShopItem shopItem = entry.getValue();
            ItemStack itemStack = new ItemBuilder(shopItem.getMaterial())
                    .setDisplayName(ChatColor.AQUA + shopItem.getMaterial().name())
                    .addLore("")
                    .addLore(ChatColor.GRAY + "Base Price: " + formatter.format(shopItem.getBasePrice()) + "$")
                    .addLore(ChatColor.GRAY + "Current Price: " + formatter.format(shopItem.getDynamicPrice()) + "$")
                    .addLore(ChatColor.GRAY + "Stock Limit: " + shopItem.getStockLimit())
                    .addLore("")
                    .addLore(ChatColor.YELLOW + "Left Click to Buy")
                    .addLore(ChatColor.RED + "Right Click to Sell")
                    .build();

            // Store item details for later retrieval
            ItemMeta meta = itemStack.getItemMeta();
            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            pdc.set(new org.bukkit.NamespacedKey(plugin, "item_key"), PersistentDataType.STRING, entry.getKey());
            itemStack.setItemMeta(meta);

            inventory.setItem(slot++, itemStack);
        }
    }

    public void openInventory(Player player) {
        setupInventory(); // Ensure inventory is up-to-date before opening
        player.openInventory(inventory);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    // Method to handle buying an item
    public void buyItem(Player player, ItemStack clickedItem) {
        ItemMeta meta = clickedItem.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        String itemKey = pdc.get(new org.bukkit.NamespacedKey(plugin, "item_key"), PersistentDataType.STRING);

        if (itemKey == null) return;

        ShopItem shopItem = plugin.getConfigManager().getShopItems().get(itemKey);
        if (shopItem == null) return;

        double price = shopItem.getDynamicPrice();
        EconomyResponse r = plugin.getEconomy().withdrawPlayer(player, price);

        if (r.transactionSuccess()) {
            player.getInventory().addItem(new ItemStack(shopItem.getMaterial(), 1));
            plugin.getConfigManager().updateItemModifier(shopItem, 1); // Simulate one item sold
            player.sendMessage(ChatColor.GREEN + "You bought 1 " + itemKey.toLowerCase() + " for " + formatter.format(price) + "$");
            // Update inventory display after transaction
            setupInventory();
            player.updateInventory();
        } else {
            player.sendMessage(ChatColor.RED + "You don't have enough money. You need " + formatter.format(price - r.amount) + " more.");
        }
    }

    // Method to handle selling an item
    public void sellItem(Player player, ItemStack clickedItem) {
        ItemMeta meta = clickedItem.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        String itemKey = pdc.get(new org.bukkit.NamespacedKey(plugin, "item_key"), PersistentDataType.STRING);

        if (itemKey == null) return;

        ShopItem shopItem = plugin.getConfigManager().getShopItems().get(itemKey);
        if (shopItem == null) return;

        // Ensure the player has the item to sell
        if (player.getInventory().contains(shopItem.getMaterial(), 1)) {
            double price = shopItem.getDynamicPrice() * 0.8; // Sell price is slightly less than buy price
            EconomyResponse r = plugin.getEconomy().depositPlayer(player, price);

            if (r.transactionSuccess()) {
                player.getInventory().removeItem(new ItemStack(shopItem.getMaterial(), 1));
                plugin.getConfigManager().updateItemModifier(shopItem, -1); // Simulate one item bought
                player.sendMessage(ChatColor.GREEN + "You sold 1 " + itemKey.toLowerCase() + " for " + formatter.format(price) + "$");
                // Update inventory display after transaction
                setupInventory();
                player.updateInventory();
            } else {
                // This case should theoretically not happen with deposit unless there's a plugin conflict
                player.sendMessage(ChatColor.RED + "An error occurred while selling your item.");
            }
        } else {
            player.sendMessage(ChatColor.RED + "You don't have any " + itemKey.toLowerCase() + " to sell.");
        }
    }

    // This method is called when the player clicks an item in the shop GUI
    public void handleItemClick(Player player, int slot, boolean isRightClick) {
        if (slot < SHOP_ITEM_START_SLOT || slot > SHOP_ITEM_END_SLOT) {
            return; // Clicked outside the shop item area
        }

        ItemStack clickedItem = inventory.getItem(slot);
        if (clickedItem == null || clickedItem.getType() == Material.AIR) {
            return;
        }

        ItemMeta meta = clickedItem.getItemMeta();
        if (meta == null) return;

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        if (!pdc.has(new org.bukkit.NamespacedKey(plugin, "item_key"), PersistentDataType.STRING)) {
            return; // Not a shop item
        }

        if (isRightClick) {
            sellItem(player, clickedItem);
        } else {
            buyItem(player, clickedItem);
        }
        
        // Update the GUI after the action
        setupInventory(); // Re-setup to refresh prices
        player.updateInventory();
    }
}
