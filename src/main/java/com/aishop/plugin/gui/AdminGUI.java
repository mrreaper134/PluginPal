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
 * Admin configuration GUI (permission: aishop.admin).
 * Left-click   an item -> prompts in chat for a new BASE PRICE
 * Right-click  an item -> prompts in chat for a new STOCK amount
 * Shift+Right  an item -> prompts in chat for a new MAX STOCK
 * Shift+Left   an item -> prompts in chat for a new FLUCTUATION RATE
 */
public class AdminGUI implements InventoryHolder {

    public static final int SIZE = 54;

    private final ShopManager shopManager;
    private final Inventory inventory;
    private final List<String> slotToItemId = new ArrayList<>();

    public AdminGUI(ShopManager shopManager) {
        this.shopManager = shopManager;
        this.inventory = Bukkit.createInventory(this, SIZE, shopManager.getAdminGuiTitle());
        build();
    }

    private void build() {
        inventory.clear();
        slotToItemId.clear();

        int slot = 0;
        for (ShopItem item : shopManager.getItems().values()) {
            if (slot >= SIZE - 9) break;

            ItemStack display = new ItemStack(item.getMaterial());
            ItemMeta meta = display.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ChatColor.YELLOW + item.getId());
                String currency = shopManager.getCurrencySymbol();
                List<String> lore = new ArrayList<>();
                lore.add(ChatColor.GRAY + "Base Price: " + ChatColor.WHITE + currency + item.getBasePrice());
                lore.add(ChatColor.GRAY + "Modifier: " + ChatColor.WHITE + String.format("%.3f", item.getPriceModifier()));
                lore.add(ChatColor.GRAY + "Current Buy: " + ChatColor.GREEN + currency + item.getCurrentBuyPrice());
                lore.add(ChatColor.GRAY + "Stock: " + ChatColor.WHITE + item.getStock() + "/" + item.getMaxStock());
                lore.add(ChatColor.GRAY + "Fluctuation Rate: " + ChatColor.WHITE + item.getFluctuationRate());
                lore.add("");
                lore.add(ChatColor.AQUA + "Left-Click: " + ChatColor.WHITE + "Set base price");
                lore.add(ChatColor.AQUA + "Right-Click: " + ChatColor.WHITE + "Set current stock");
                lore.add(ChatColor.AQUA + "Shift+Right: " + ChatColor.WHITE + "Set max stock");
                lore.add(ChatColor.AQUA + "Shift+Left: " + ChatColor.WHITE + "Set fluctuation rate");
                meta.setLore(lore);
                display.setItemMeta(meta);
            }
            inventory.setItem(slot, display);
            slotToItemId.add(item.getId());
            slot++;
        }
        while (slotToItemId.size() < slot) slotToItemId.add(null);

        ItemStack closeBtn = namedItem(Material.BARRIER, ChatColor.RED + "Close");
        inventory.setItem(49, closeBtn);
        ItemStack reloadBtn = namedItem(Material.CLOCK, ChatColor.AQUA + "Reload Config");
        inventory.setItem(45, reloadBtn);
        ItemStack saveBtn = namedItem(Material.EMERALD_BLOCK, ChatColor.GREEN + "Save Config");
        inventory.setItem(53, saveBtn);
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
