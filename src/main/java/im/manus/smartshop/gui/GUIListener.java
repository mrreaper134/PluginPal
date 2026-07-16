package im.manus.smartshop.gui;

import im.manus.smartshop.SmartShop;
import im.manus.smartshop.manager.TransactionManager;
import im.manus.smartshop.model.ShopCategory;
import im.manus.smartshop.model.ShopItem;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public class GUIListener implements Listener {

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = event.getView().getTitle();

        if (title.contains("SmartShop")) {
            ItemStack clicked = event.getCurrentItem();
            
            if (title.contains("Sell GUI")) {
                // Allow putting items in, but prevent taking/clicking the confirm buttons
                if (clicked != null && clicked.hasItemMeta()) {
                    String action = clicked.getItemMeta().getPersistentDataContainer().get(ShopGUI.ACTION_KEY, PersistentDataType.STRING);
                    if ("confirm_sellgui".equals(action)) {
                        event.setCancelled(true);
                        handleSellGUIConfirm(player, event.getInventory());
                        player.closeInventory();
                        return;
                    }
                }
                
                // Prevent clicking outside or in slots that are confirm buttons
                if (event.getRawSlot() >= 27 && event.getRawSlot() < 36) {
                    event.setCancelled(true);
                }
                return;
            }

            event.setCancelled(true);
            if (clicked == null || !clicked.hasItemMeta()) return;

            String action = clicked.getItemMeta().getPersistentDataContainer().get(ShopGUI.ACTION_KEY, PersistentDataType.STRING);
            if (action == null) return;

            String value = clicked.getItemMeta().getPersistentDataContainer().get(ShopGUI.VALUE_KEY, PersistentDataType.STRING);

            switch (action) {
                case "open_main":
                    ShopGUI.openMainMenu(player);
                    break;
                case "open_category":
                    if (value != null) {
                        ShopCategory cat = SmartShop.getInstance().getShopManager().getCategories().get(value);
                        if (cat != null) ShopGUI.openCategory(player, cat);
                    }
                    break;
                case "shop_item":
                    if (value != null) {
                        ShopItem item = SmartShop.getInstance().getShopManager().getItems().get(value);
                        if (item != null) handleTransaction(player, item, event);
                    }
                    break;
                case "admin_reload":
                    SmartShop.getInstance().reloadConfig();
                    SmartShop.getInstance().getShopManager().loadData();
                    player.sendMessage("§aSmartShop reloaded!");
                    player.closeInventory();
                    break;
            }
        }
    }

    private void handleTransaction(Player player, ShopItem item, InventoryClickEvent event) {
        if (event.isLeftClick()) {
            if (event.isShiftClick()) {
                TransactionManager.buyItem(player, item, 64);
            } else {
                TransactionManager.buyItem(player, item, 1);
            }
        } else if (event.isRightClick()) {
            if (event.isShiftClick()) {
                TransactionManager.sellItem(player, item, -1);
            } else {
                TransactionManager.sellItem(player, item, 1);
            }
        }
    }

    private void handleSellGUIConfirm(Player player, Inventory inv) {
        double totalEarned = 0;
        int itemsSold = 0;

        for (int i = 0; i < 27; i++) {
            ItemStack item = inv.getItem(i);
            if (item == null || item.getType() == Material.AIR) continue;

            ShopItem shopItem = null;
            // Direct lookup by material name is more reliable
            shopItem = SmartShop.getInstance().getShopManager().getItems().get(item.getType().name());

            if (shopItem != null && shopItem.isSellEnabled()) {
                double price = shopItem.getSellPrice() * item.getAmount();
                totalEarned += price;
                itemsSold += item.getAmount();
                inv.setItem(i, null);
            } else {
                // Return items that can't be sold
                player.getInventory().addItem(item).values().forEach(remaining -> 
                    player.getWorld().dropItemNaturally(player.getLocation(), remaining)
                );
                inv.setItem(i, null);
            }
        }

        if (totalEarned > 0) {
            SmartShop.getEcon().depositPlayer(player, totalEarned);
            player.sendMessage("§aYou sold " + itemsSold + " items for §e$" + String.format("%.2f", totalEarned));
        } else {
            player.sendMessage("§cNo sellable items found in the GUI.");
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getView().getTitle().contains("Sell GUI")) {
            Player player = (Player) event.getPlayer();
            Inventory inv = event.getInventory();
            // Return any items left in the Sell GUI to the player if they didn't click confirm
            for (int i = 0; i < 27; i++) {
                ItemStack item = inv.getItem(i);
                if (item != null && item.getType() != Material.AIR) {
                    player.getInventory().addItem(item).values().forEach(remaining -> 
                        player.getWorld().dropItemNaturally(player.getLocation(), remaining)
                    );
                }
            }
        }
    }
}
