package com.example.antiinflationshop.gui;

import com.example.antiinflationshop.AntiInflationShop;
import com.example.antiinflationshop.shop.ShopItem;
import com.example.antiinflationshop.utils.ItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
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

public class AdminShopGUI implements InventoryHolder {

    private final AntiInflationShop plugin;
    private final Inventory inventory;
    private static final int INVENTORY_SIZE = 54;
    private static final int SHOP_ITEM_START_SLOT = 0;
    private static final int SHOP_ITEM_END_SLOT = 44;
    private static final int ITEMS_PER_ROW = 9;

    private final DecimalFormat formatter = new DecimalFormat("#0.00");

    public AdminShopGUI(AntiInflationShop plugin) {
        this.plugin = plugin;
        this.inventory = Bukkit.createInventory(this, INVENTORY_SIZE, ChatColor.DARK_PURPLE + "Admin Shop Editor");
        setupInventory();
    }

    private void setupInventory() {
        inventory.clear();

        int slot = SHOP_ITEM_START_SLOT;
        for (Map.Entry<String, ShopItem> entry : plugin.getConfigManager().getShopItems().entrySet()) {
            if (slot >= SHOP_ITEM_END_SLOT) break;

            ShopItem shopItem = entry.getValue();
            ItemStack itemStack = new ItemBuilder(shopItem.getMaterial())
                    .setDisplayName(ChatColor.AQUA + shopItem.getMaterial().name())
                    .addLore("")
                    .addLore(ChatColor.GRAY + "Base Price: " + formatter.format(shopItem.getBasePrice()) + "$")
                    .addLore(ChatColor.GRAY + "Stock Limit: " + shopItem.getStockLimit())
                    .addLore(ChatColor.GRAY + "Current Modifier: " + formatter.format(shopItem.getCurrentModifier()) + "x")
                    .addLore("")
                    .addLore(ChatColor.YELLOW + "Shift + Left Click to change Base Price")
                    .addLore(ChatColor.RED + "Shift + Right Click to change Stock Limit")
                    .build();

            ItemMeta meta = itemStack.getItemMeta();
            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            pdc.set(new org.bukkit.NamespacedKey(plugin, "item_key"), PersistentDataType.STRING, entry.getKey());
            itemStack.setItemMeta(meta);

            inventory.setItem(slot++, itemStack);
        }
    }

    public void openInventory(Player player) {
        setupInventory();
        player.openInventory(inventory);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void handleItemClick(Player player, int slot, ItemStack clickedStack, boolean isShift) {
        if (slot < SHOP_ITEM_START_SLOT || slot > SHOP_ITEM_END_SLOT) {
            return;
        }

        ItemStack itemInSlot = inventory.getItem(slot);
        if(itemInSlot == null || itemInSlot.getType() == Material.AIR) return;
        if (!itemInSlot.equals(clickedStack)) return; // Ensure it's the item we expect

        ItemMeta meta = clickedStack.getItemMeta();
        if (meta == null) return;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        String itemKey = pdc.get(new org.bukkit.NamespacedKey(plugin, "item_key"), PersistentDataType.STRING);

        if (itemKey == null) return;

        ShopItem shopItem = plugin.getConfigManager().getShopItems().get(itemKey);
        if (shopItem == null) return;

        if (isShift) {
            if (clickedStack.getType().isShiftCorrectModifier()) { // Use a placeholder for actual detection
                int amount = clickedStack.getAmount(); // Assume amount represents what player wants to set
                if (amount > 0) {
                    if (clickedStack.getType().isShiftCorrectModifier()) { // Placeholder for shift-right-click action
                        // Change Stock Limit
                        plugin.getConfigManager().getShopItems().get(itemKey).setStockLimit(amount);
                        player.sendMessage(ChatColor.GREEN + "Stock limit for " + itemKey + " set to " + amount);
                    } else if (clickedStack.getType().isShiftCorrectPrice()) { // Placeholder for shift-left-click action
                        // Change Base Price
                        plugin.getConfigManager().getShopItems().get(itemKey).setBasePrice(amount);
                        player.sendMessage(ChatColor.GREEN + "Base price for " + itemKey + " set to " + amount + "$");
                    }
                    
                    plugin.getConfigManager().saveShopData(); // Save changes
                    setupInventory();
                    player.updateInventory();
                }
            }
        }
    }
}
