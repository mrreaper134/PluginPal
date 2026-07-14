package com.aishop.plugin.gui;

import com.aishop.plugin.ShopManager;
import com.aishop.plugin.model.ShopItem;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The main browsing/trading GUI shown to players via /shop.
 * Left-click  = buy 1     Shift-left-click  = buy 10
 * Right-click = sell 1    Shift-right-click = sell 10
 */
public class ShopGUI implements InventoryHolder {

    public static final int MAX_ROWS = 5; // Max 5 rows for items
    public static final int ITEMS_PER_ROW = 9;
    public static final int BOTTOM_ROW_START = MAX_ROWS * ITEMS_PER_ROW;

    private final ShopManager shopManager;
    private final Inventory inventory;
    private final Map<Integer, String> slotToItemId = new LinkedHashMap<>();

    public ShopGUI(ShopManager shopManager) {
        this.shopManager = shopManager;
        int totalSlots = (MAX_ROWS + 1) * ITEMS_PER_ROW; // +1 for bottom row controls
        this.inventory = Bukkit.createInventory(this, totalSlots, shopManager.getGuiTitle());
        build();
    }

    private void build() {
        inventory.clear();
        slotToItemId.clear();

        int slot = 0;
        // Sort items alphabetically for consistent GUI layout
        List<ShopItem> sortedItems = new ArrayList<>(shopManager.getItems().values());
        sortedItems.sort((item1, item2) -> item1.getId().compareToIgnoreCase(item2.getId()));

        for (ShopItem item : sortedItems) {
            if (slot >= BOTTOM_ROW_START) break; // Stop if we fill the item rows

            ItemStack display = new ItemStack(item.getMaterial());
            ItemMeta meta = display.getItemMeta();

            if (meta != null) {
                meta.setDisplayName(item.getDisplayName());
                String currency = shopManager.getCurrencySymbol();
                List<String> lore = new ArrayList<>();

                // Display current buy and sell prices
                lore.add(ChatColor.GRAY + "Buy:  " + ChatColor.GREEN + currency + String.format("%.2f", item.getCurrentBuyPrice()) + ChatColor.GRAY + " / unit");
                lore.add(ChatColor.GRAY + "Sell: " + ChatColor.GOLD + currency + String.format("%.2f", item.getCurrentSellPrice()) + ChatColor.GRAY + " / unit");
                lore.add(""); // Spacer

                // Stock information
                int currentStock = item.getStock();
                int maxStock = item.getMaxStock();
                String stockString;
                if (currentStock <= maxStock * 0.1) {
                    stockString = ChatColor.RED.toString() + currentStock + "/" + maxStock;
                } else if (currentStock <= maxStock * 0.3) {
                    stockString = ChatColor.YELLOW.toString() + currentStock + "/" + maxStock;
                } else {
                    stockString = ChatColor.WHITE.toString() + currentStock + "/" + maxStock;
                }
                lore.add(ChatColor.GRAY + "Stock: " + stockString);
                lore.add(""); // Spacer

                // Action information - make it concise and clear
                lore.add(ChatColor.YELLOW.toString() + "Left-Click: " + ChatColor.WHITE + "Buy 1");
                lore.add(ChatColor.YELLOW.toString() + "Shift+Left: " + ChatColor.WHITE + "Buy 10");
                lore.add(ChatColor.YELLOW.toString() + "Right-Click: " + ChatColor.WHITE + "Sell 1");
                lore.add(ChatColor.YELLOW.toString() + "Shift+Right: " + ChatColor.WHITE + "Sell 10");

                meta.setLore(lore);
                display.setItemMeta(meta);
            }
            inventory.setItem(slot, display);
            slotToItemId.put(slot, item.getId());
            slot++;
        }

        // Pad remaining item slots with a neutral filler
        while (slot < BOTTOM_ROW_START) {
            inventory.setItem(slot, new ItemStack(Material.GRAY_STAINED_GLASS_PANE));
            slotToItemId.put(slot, null);
            slot++;
        }

        // Bottom row controls
        ItemStack closeBtn = namedItem(Material.BARRIER, ChatColor.RED + "Close");
        inventory.setItem(BOTTOM_ROW_START + 8, closeBtn); // Far right
        ItemStack refreshBtn = namedItem(Material.CLOCK, ChatColor.AQUA + "Refresh Prices");
        inventory.setItem(BOTTOM_ROW_START, refreshBtn); // Far left

        // Add filler to the rest of the bottom row
        for (int i = 1; i < 8; i++) {
            inventory.setItem(BOTTOM_ROW_START + i, new ItemStack(Material.GRAY_STAINED_GLASS_PANE));
        }
    }

    // Helper to create named item stacks
    private ItemStack namedItem(Material mat, String name) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    /** Returns the item id represented at the given slot, or null if it's a control/empty slot. */
    public String getItemIdAt(int slot) {
        return slotToItemId.get(slot);
    }

    public void refresh() {
        build();
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
