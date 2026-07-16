package im.manus.smartshop.gui;

import im.manus.smartshop.SmartShop;
import im.manus.smartshop.economy.EconomyEngine;
import im.manus.smartshop.manager.ShopManager;
import im.manus.smartshop.manager.TransactionManager;
import im.manus.smartshop.model.ShopCategory;
import im.manus.smartshop.model.ShopItem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public class GUIListener implements Listener {
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String title = event.getView().getTitle();
        if (title == null || !title.contains("Shop")) {
            return;
        }

        if (title.contains("Sell GUI")) {
            int rawSlot = event.getRawSlot();
            boolean inConfirmRow = rawSlot >= 27 && rawSlot < 36;
            if (!inConfirmRow) {
                // Slots 0-26 are the deposit area - let players freely place/remove items there.
                return;
            }
            event.setCancelled(true);
        } else {
            event.setCancelled(true);
        }

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) {
            return;
        }
        ItemMeta meta = clicked.getItemMeta();
        if (!meta.getPersistentDataContainer().has(ShopGUI.ACTION_KEY, PersistentDataType.STRING)) {
            return;
        }
        String action = meta.getPersistentDataContainer().get(ShopGUI.ACTION_KEY, PersistentDataType.STRING);
        String value = meta.getPersistentDataContainer().has(ShopGUI.VALUE_KEY, PersistentDataType.STRING)
                ? meta.getPersistentDataContainer().get(ShopGUI.VALUE_KEY, PersistentDataType.STRING) : null;

        HumanEntity whoClicked = event.getWhoClicked();
        if (!(whoClicked instanceof Player)) {
            return;
        }
        Player player = (Player) whoClicked;
        ShopManager shopManager = SmartShop.getInstance().getShopManager();

        if (title.contains("Shop Editor")) {
            this.handleEditorClick(player, action, value, event.isShiftClick());
            return;
        }

        switch (action) {
            case "open_category": {
                ShopCategory category = shopManager.getCategories().get(value);
                if (category != null) {
                    ShopGUI.openCategory(player, category);
                }
                break;
            }
            case "open_main": {
                ShopGUI.openMainMenu(player);
                break;
            }
            case "shop_item": {
                ShopItem shopItem = shopManager.getItems().get(value);
                if (shopItem == null) break;
                if (event.isShiftClick() && event.isLeftClick()) {
                    TransactionManager.buyItem(player, shopItem, 64);
                } else if (event.isShiftClick() && event.isRightClick()) {
                    TransactionManager.sellItem(player, shopItem, -1);
                } else if (event.isLeftClick()) {
                    TransactionManager.buyItem(player, shopItem, 1);
                } else if (event.isRightClick()) {
                    TransactionManager.sellItem(player, shopItem, 1);
                }
                ShopCategory refreshed = shopManager.getCategories().get(shopItem.getCategory());
                if (refreshed != null) {
                    ShopGUI.openCategory(player, refreshed);
                }
                break;
            }
            case "confirm_sellgui": {
                this.handleSellGUIConfirm(player, event.getInventory());
                break;
            }
            case "admin_reload": {
                if (!player.hasPermission("smartshop.admin")) break;
                SmartShop.getInstance().reloadConfig();
                SmartShop.getInstance().getEconomyEngine().loadEconomyConfig();
                shopManager.loadData();
                player.sendMessage("\u00a7aShop reloaded successfully!");
                ShopGUI.openEditorCategories(player);
                break;
            }
        }
    }

    private void handleEditorClick(Player player, String action, String value, boolean shift) {
        ShopManager shopManager = SmartShop.getInstance().getShopManager();
        EconomyEngine economyEngine = SmartShop.getInstance().getEconomyEngine();
        double delta = shift ? 1.0 : 0.1;

        switch (action) {
            case "edit_open_category": {
                ShopCategory category = shopManager.getCategories().get(value);
                if (category != null) {
                    ShopGUI.openEditorCategory(player, category);
                }
                break;
            }
            case "edit_back_categories": {
                ShopGUI.openEditorCategories(player);
                break;
            }
            case "edit_back_category": {
                ShopCategory category = shopManager.getCategories().get(value);
                if (category != null) {
                    ShopGUI.openEditorCategory(player, category);
                }
                break;
            }
            case "edit_close": {
                player.closeInventory();
                break;
            }
            case "edit_open_item": {
                ShopItem item = shopManager.getItems().get(value);
                if (item != null) {
                    ShopGUI.openEditorItem(player, item);
                }
                break;
            }
            case "edit_buy_dec": {
                this.adjustPrice(player, value, -delta, true);
                break;
            }
            case "edit_buy_inc": {
                this.adjustPrice(player, value, delta, true);
                break;
            }
            case "edit_sell_dec": {
                this.adjustPrice(player, value, -delta, false);
                break;
            }
            case "edit_sell_inc": {
                this.adjustPrice(player, value, delta, false);
                break;
            }
            case "edit_toggle_buy": {
                ShopItem item = shopManager.getItems().get(value);
                if (item != null) {
                    item.setBuyEnabled(!item.isBuyEnabled());
                    shopManager.addOrUpdateItem(item);
                    ShopItem refreshed = shopManager.getItems().get(value);
                    ShopGUI.openEditorItem(player, refreshed != null ? refreshed : item);
                }
                break;
            }
            case "edit_toggle_sell": {
                ShopItem item = shopManager.getItems().get(value);
                if (item != null) {
                    item.setSellEnabled(!item.isSellEnabled());
                    shopManager.addOrUpdateItem(item);
                    ShopItem refreshed = shopManager.getItems().get(value);
                    ShopGUI.openEditorItem(player, refreshed != null ? refreshed : item);
                }
                break;
            }
            case "edit_delete_item": {
                ShopItem item = shopManager.getItems().get(value);
                if (item != null) {
                    String category = item.getCategory();
                    shopManager.removeItem(value);
                    player.sendMessage("\u00a7cRemoved " + value + " from the shop.");
                    ShopCategory refreshed = shopManager.getCategories().get(category);
                    if (refreshed != null) {
                        ShopGUI.openEditorCategory(player, refreshed);
                    } else {
                        ShopGUI.openEditorCategories(player);
                    }
                }
                break;
            }
            case "edit_add_held": {
                ItemStack held = player.getInventory().getItemInMainHand();
                if (held == null || held.getType() == org.bukkit.Material.AIR) {
                    player.sendMessage("\u00a7cYou need to hold an item to add it!");
                    break;
                }
                String id = held.getType().name();
                ShopItem existing = shopManager.getItems().get(id);
                if (existing != null) {
                    player.sendMessage("\u00a7eThat item is already in the shop \u2014 opening it for editing.");
                    ShopGUI.openEditorItem(player, existing);
                    break;
                }
                ShopItem newItem = new ShopItem(id, held.getType(), 1.0, 0.2, true, true, value, new ArrayList<String>(), 0);
                shopManager.addOrUpdateItem(newItem);
                player.sendMessage("\u00a7aAdded " + id + " to the shop with default prices. Adjust them now.");
                ShopItem refreshed = shopManager.getItems().get(id);
                ShopGUI.openEditorItem(player, refreshed != null ? refreshed : newItem);
                break;
            }
        }
    }

    private void adjustPrice(Player player, String itemId, double delta, boolean buy) {
        ShopManager shopManager = SmartShop.getInstance().getShopManager();
        ShopItem item = shopManager.getItems().get(itemId);
        if (item == null) {
            return;
        }
        if (buy) {
            item.setBuyPrice(Math.max(0.0, item.getBuyPrice() + delta));
        } else {
            item.setSellPrice(Math.max(0.0, item.getSellPrice() + delta));
        }
        shopManager.addOrUpdateItem(item);
        ShopItem refreshed = shopManager.getItems().get(itemId);
        ShopGUI.openEditorItem(player, refreshed != null ? refreshed : item);
    }

    private void handleSellGUIConfirm(Player player, Inventory inv) {
        EconomyEngine economyEngine = SmartShop.getInstance().getEconomyEngine();
        ShopManager shopManager = SmartShop.getInstance().getShopManager();
        Map<String, Integer> counts = new HashMap<String, Integer>();
        for (int i = 0; i < 27; ++i) {
            ItemStack stack = inv.getItem(i);
            if (stack == null || stack.getType() == org.bukkit.Material.AIR) continue;
            String id = stack.getType().name();
            ShopItem shopItem = shopManager.getItems().get(id);
            if (shopItem == null || !shopItem.isSellEnabled()) continue;
            counts.merge(id, stack.getAmount(), Integer::sum);
        }
        if (counts.isEmpty()) {
            player.sendMessage("\u00a7cThere's nothing sellable in the sell GUI!");
            return;
        }
        double total = 0.0;
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            total += economyEngine.calculateSellPrice(entry.getKey(), entry.getValue());
        }
        if (!economyEngine.canPlayerEarn(player.getUniqueId(), total)) {
            player.sendMessage("\u00a7cSelling this would exceed your hourly earnings limit! Remaining: \u00a7a$" + String.format("%.2f", economyEngine.remainingHourlyAllowance(player.getUniqueId())));
            return;
        }
        for (int i = 0; i < 27; ++i) {
            ItemStack stack = inv.getItem(i);
            if (stack == null || stack.getType() == org.bukkit.Material.AIR) continue;
            String id = stack.getType().name();
            ShopItem shopItem = shopManager.getItems().get(id);
            if (shopItem == null || !shopItem.isSellEnabled()) continue;
            inv.setItem(i, null);
        }
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            economyEngine.recordSale(entry.getKey(), entry.getValue());
        }
        net.milkbowl.vault.economy.EconomyResponse response = SmartShop.getEcon().depositPlayer((org.bukkit.OfflinePlayer) player, total);
        if (response.transactionSuccess()) {
            economyEngine.recordEarnings(player.getUniqueId(), total);
            player.sendMessage("\u00a7aSold items for a total of $" + String.format("%.2f", total));
        } else {
            player.sendMessage("\u00a7cTransaction failed: " + response.errorMessage);
        }
        player.closeInventory();
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        String title = event.getView().getTitle();
        if (title == null || !title.contains("Sell GUI")) {
            return;
        }
        if (!(event.getPlayer() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getPlayer();
        Inventory inv = event.getInventory();
        for (int i = 0; i < 27; ++i) {
            ItemStack stack = inv.getItem(i);
            if (stack == null || stack.getType() == org.bukkit.Material.AIR) continue;
            Map<Integer, ItemStack> leftover = player.getInventory().addItem(stack);
            for (ItemStack drop : leftover.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), drop);
            }
            inv.setItem(i, null);
        }
    }
}
