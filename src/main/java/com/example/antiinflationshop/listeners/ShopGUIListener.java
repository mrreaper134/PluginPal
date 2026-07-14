package com.example.antiinflationshop.listeners;

import com.example.antiinflationshop.AntiInflationShop;
import com.example.antiinflationshop.gui.AdminShopGUI;
import com.example.antiinflationshop.gui.ShopGUI;
import com.example.antiinflationshop.shop.ShopItem;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public class ShopGUIListener implements Listener {

    private final AntiInflationShop plugin;

    public ShopGUIListener(AntiInflationShop plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        Player player = (Player) event.getWhoClicked();
        ItemStack clickedItem = event.getCurrentItem();
        
        // Handle Player Shop GUI clicks
        if (event.getView().getInventory().getHolder() instanceof ShopGUI) {
            event.setCancelled(true);

            if (clickedItem == null || clickedItem.getType().isAir()) {
                return;
            }

            ItemMeta meta = clickedItem.getItemMeta();
            if (meta == null) return;

            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            if (!pdc.has(new org.bukkit.NamespacedKey(plugin, "item_key"), PersistentDataType.STRING)) {
                return; // Not a shop item
            }

            ClickType clickType = event.getClick();
            boolean isRightClick = clickType.isRightClick();
            boolean isShift = clickType.isShiftClick();

            if (isShift) {
                player.sendMessage(ChatColor.GRAY + "Shift-clicking is not supported here. Use Left or Right click.");
                return;
            }

            ShopGUI shopGUI = (ShopGUI) event.getView().getInventory().getHolder();
            
            if (clickType.isLeftClick()) {
                shopGUI.handleItemClick(player, event.getSlot(), clickedItem, false);
            } else if (isRightClick) {
                shopGUI.handleItemClick(player, event.getSlot(), clickedItem, false);
            }
            
            // Refresh the inventory after the action might have changed things
            // This is necessary to update prices and enable/disable buttons
            // We defer this update to the handleItemClick method to avoid issues during processing
            
        }
        // Handle Admin Shop GUI clicks
        else if (event.getView().getInventory().getHolder() instanceof AdminShopGUI) {
            event.setCancelled(true);

            if (clickedItem == null || clickedItem.getType().isAir()) {
                return;
            }
            
            ItemMeta meta = clickedItem.getItemMeta();
            if (meta == null) return;
            
            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            if (!pdc.has(new org.bukkit.NamespacedKey(plugin, "item_key"), PersistentDataType.STRING)) {
                return; // Not a shop item
            }

            ClickType clickType = event.getClick();
            boolean isShift = clickType.isShiftClick();
            boolean isRightClick = clickType.isRightClick();

            AdminShopGUI adminShopGUI = (AdminShopGUI) event.getView().getInventory().getHolder();

            // Check for Admin Shop Editor specific actions
            if (isShift && (clickType.isLeftClick() || isRightClick)) {
                // Placeholder for amount input - in a real GUI, you'd open another GUI or prompt the user for input.
                // For this example, we'll assume the player has interacted with the item in a way that implies an amount.
                // A common way is to use the clicked item's stack size, but it's not directly editable here.
                // For now, we'll just log a message and rely on manual interpretation or a future input system.
                player.sendMessage(ChatColor.YELLOW + "Shift-clicking is for editing. Type '/setprice <item> <price>' or '/setstock <item> <stock>' for now.");
                // Example for direct command use:
                // If player shift-clicks an item, they can then type:
                // /shop setprice DIAMOND 600.0
                // /shop setstock DIAMOND 30
                // This listener would need to capture the item and make it available to the command.
            }
        }
    }
    
    // Helper to check if the item has a persistent key indicating it's a shop item
    private boolean isPlayerShopItem(ItemStack stack) {
        if (stack == null || stack.getType().isAir()) return false;
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return false;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        return pdc.has(new org.bukkit.NamespacedKey(plugin, "item_key"), PersistentDataType.STRING);
    }
}
