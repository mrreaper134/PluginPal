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

/**
 * The main browsing/trading GUI shown to players via /shop.
 * Left-click  = buy 1     Shift-left-click  = buy 10
 * Right-click = sell 1    Shift-right-click = sell 10
 */
public class ShopGUI implements InventoryHolder {

    public static final int SIZE = 54;

    private final ShopManager shopManager;
    private final Inventory inventory;
    private final List<String> slotToItemId = new ArrayList<>();

    public ShopGUI(ShopManager shopManager) {
        this.shopManager = shopManager;
        this.inventory = Bukkit.createInventory(this, SIZE, shopManager.getGuiTitle());
        build();
    }

    private void build() {
        inventory.clear();
        slotToItemId.clear();

        int slot = 0;
        for (ShopItem item : shopManager.getItems().values()) {
            if (slot >= SIZE - 9) break; // reserve bottom row for info/controls

            ItemStack display = new ItemStack(item.getMaterial());
            ItemMeta meta = display.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(item.getDisplayName());
                String currency = shopManager.getCurrencySymbol();
                List<String> lore = new ArrayList<>();
                lore.add(ChatColor.GRAY + "Buy:  " + ChatColor.GREEN + currency + item.getCurrentBuyPrice() + ChatColor.GRAY + " / unit");
                lore.add(ChatColor.GRAY + "Sell: " + ChatColor.GOLD + currency + item.getCurrentSellPrice() + ChatColor.GRAY + " / unit");
                lore.add(ChatColor.GRAY + "Stock: " + ChatColor.WHITE + item.getStock() + "/" + item.getMaxStock());
                lore.add("");
                lore.add(ChatColor.YELLOW + "Left-Click: " + ChatColor.WHITE + "Buy 1");
                lore.add(ChatColor.YELLOW + "Shift+Left: " + ChatColor.WHITE + "Buy 10");
                lore.add(ChatColor.YELLOW + "Right-Click: " + ChatColor.WHITE + "Sell 1");
                lore.add(ChatColor.YELLOW + "Shift+Right: " + ChatColor.WHITE + "Sell 10");
                meta.setLore(lore);
                display.setItemMeta(meta);
            }
            inventory.setItem(slot, display);
            slotToItemId.add(item.getId());
            slot++;
        }
        // pad remaining catalog slots
        while (slotToItemId.size() < slot) slotToItemId.add(null);

        // bottom-row controls
        ItemStack closeBtn = namedItem(Material.BARRIER, ChatColor.RED + "Close");
        inventory.setItem(49, closeBtn);
        ItemStack refreshBtn = namedItem(Material.CLOCK, ChatColor.AQUA + "Refresh Prices");
        inventory.setItem(45, refreshBtn);
    }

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
        if (slot < 0 || slot >= slotToItemId.size()) return null;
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
