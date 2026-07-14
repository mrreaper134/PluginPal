package com.aishop.plugin.listeners;

import com.aishop.plugin.ShopManager;
import com.aishop.plugin.economy.VaultEconomy;
import com.aishop.plugin.gui.AdminGUI;
import com.aishop.plugin.gui.ShopGUI;
import com.aishop.plugin.model.ShopItem;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryHolder;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public class GUIListener implements Listener {

    private final ShopManager shopManager;
    private final VaultEconomy economy;

    public GUIListener(ShopManager shopManager, VaultEconomy economy) {
        this.shopManager = shopManager;
        this.economy = economy;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (!(holder instanceof ShopGUI) && !(holder instanceof AdminGUI)) return;

        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= event.getInventory().getSize()) return;

        if (holder instanceof ShopGUI shopGUI) {
            handleShopClick(player, shopGUI, event);
        } else {
            handleAdminClick(player, (AdminGUI) holder, event);
        }
    }

    private void handleShopClick(Player player, ShopGUI gui, InventoryClickEvent event) {
        int slot = event.getRawSlot();

        if (slot == 49) { // close
            player.closeInventory();
            return;
        }
        if (slot == 45) { // refresh
            gui.refresh();
            player.sendMessage(ChatColor.AQUA + "Prices refreshed.");
            return;
        }

        String itemId = gui.getItemIdAt(slot);
        if (itemId == null) return;
        ShopItem item = shopManager.getItem(itemId);
        if (item == null) return;

        boolean shift = event.isShiftClick();
        ClickType click = event.getClick();
        int amount = shift ? 10 : 1;

        ShopManager.TxResult result;
        boolean isBuy = click == ClickType.LEFT || click == ClickType.SHIFT_LEFT;
        boolean isSell = click == ClickType.RIGHT || click == ClickType.SHIFT_RIGHT;

        if (isBuy) {
            result = shopManager.buy(player, itemId, amount);
            reportTx(player, item, result, true, amount);
        } else if (isSell) {
            result = shopManager.sell(player, itemId, amount);
            reportTx(player, item, result, false, amount);
        } else {
            return;
        }
        gui.refresh();
    }

    private void reportTx(Player player, ShopItem item, ShopManager.TxResult result, boolean buy, int amount) {
        String currency = shopManager.getCurrencySymbol();
        switch (result) {
            case SUCCESS -> {
                if (buy) {
                    player.sendMessage(ChatColor.GREEN + "Bought " + amount + "x " +
                            ChatColor.stripColor(item.getDisplayName()) + ChatColor.GREEN +
                            ". New price: " + currency + item.getCurrentBuyPrice());
                } else {
                    player.sendMessage(ChatColor.GOLD + "Sold " + amount + "x " +
                            ChatColor.stripColor(item.getDisplayName()) + ChatColor.GOLD +
                            ". New price: " + currency + item.getCurrentBuyPrice());
                }
            }
            case INSUFFICIENT_FUNDS -> player.sendMessage(ChatColor.RED + "You don't have enough money for that.");
            case INSUFFICIENT_STOCK -> player.sendMessage(ChatColor.RED +
                    (buy ? "The shop doesn't have enough stock." : "You don't have enough of that item, or the shop is at max stock."));
            case ECONOMY_UNAVAILABLE -> player.sendMessage(ChatColor.RED + "Economy plugin is unavailable. Contact an admin.");
            case UNKNOWN_ITEM -> player.sendMessage(ChatColor.RED + "That item no longer exists.");
            case INVALID_AMOUNT -> player.sendMessage(ChatColor.RED + "Invalid amount.");
        }
    }

    private void handleAdminClick(Player player, AdminGUI gui, InventoryClickEvent event) {
        if (!player.hasPermission("aishop.admin")) {
            player.sendMessage(ChatColor.RED + "You do not have permission.");
            player.closeInventory();
            return;
        }
        int slot = event.getRawSlot();

        if (slot == 49) { player.closeInventory(); return; }
        if (slot == 45) {
            shopManager.reload();
            gui.refresh();
            player.sendMessage(ChatColor.AQUA + "Shop config reloaded.");
            return;
        }
        if (slot == 53) {
            shopManager.save();
            player.sendMessage(ChatColor.GREEN + "Shop config saved.");
            return;
        }

        String itemId = gui.getItemIdAt(slot);
        if (itemId == null) return;

        ClickType click = event.getClick();
        ShopManager.PendingAction action;
        String prompt;

        switch (click) {
            case LEFT -> {
                action = ShopManager.PendingAction.SET_PRICE;
                prompt = "Type the new BASE PRICE for '" + itemId + "' in chat (or 'cancel'):";
            }
            case RIGHT -> {
                action = ShopManager.PendingAction.SET_STOCK;
                prompt = "Type the new CURRENT STOCK for '" + itemId + "' in chat (or 'cancel'):";
            }
            case SHIFT_RIGHT -> {
                action = ShopManager.PendingAction.SET_MAX_STOCK;
                prompt = "Type the new MAX STOCK for '" + itemId + "' in chat (or 'cancel'):";
            }
            case SHIFT_LEFT -> {
                action = ShopManager.PendingAction.SET_FLUCTUATION;
                prompt = "Type the new FLUCTUATION RATE (0.0 - 1.0) for '" + itemId + "' in chat (or 'cancel'):";
            }
            default -> { return; }
        }

        shopManager.setPendingEdit(player, action, itemId);
        player.closeInventory();
        player.sendMessage(ChatColor.YELLOW + prompt);
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (!shopManager.hasPendingEdit(player)) return;

        event.setCancelled(true);
        String message = event.getMessage().trim();
        ShopManager.PendingEdit edit = shopManager.consumePendingEdit(player);
        if (edit == null) return;

        if (message.equalsIgnoreCase("cancel")) {
            player.sendMessage(ChatColor.GRAY + "Edit cancelled.");
            return;
        }

        // Run back on the main thread since chat events fire async.
        player.getServer().getScheduler().runTask(
                player.getServer().getPluginManager().getPlugin("AntiInflationShop"),
                () -> applyEdit(player, edit, message)
        );
    }

    private void applyEdit(Player player, ShopManager.PendingEdit edit, String message) {
        try {
            switch (edit.action) {
                case SET_PRICE -> {
                    double price = Double.parseDouble(message);
                    if (shopManager.setBasePrice(edit.itemId, price)) {
                        player.sendMessage(ChatColor.GREEN + "Base price for '" + edit.itemId + "' set to " +
                                shopManager.getCurrencySymbol() + price);
                    } else {
                        player.sendMessage(ChatColor.RED + "Failed to set price.");
                    }
                }
                case SET_STOCK -> {
                    int stock = Integer.parseInt(message);
                    if (shopManager.setStock(edit.itemId, stock)) {
                        player.sendMessage(ChatColor.GREEN + "Stock for '" + edit.itemId + "' set to " + stock);
                    } else {
                        player.sendMessage(ChatColor.RED + "Failed to set stock.");
                    }
                }
                case SET_MAX_STOCK -> {
                    int maxStock = Integer.parseInt(message);
                    if (shopManager.setMaxStock(edit.itemId, maxStock)) {
                        player.sendMessage(ChatColor.GREEN + "Max stock for '" + edit.itemId + "' set to " + maxStock);
                    } else {
                        player.sendMessage(ChatColor.RED + "Failed to set max stock.");
                    }
                }
                case SET_FLUCTUATION -> {
                    double rate = Double.parseDouble(message);
                    if (shopManager.setFluctuationRate(edit.itemId, rate)) {
                        player.sendMessage(ChatColor.GREEN + "Fluctuation rate for '" + edit.itemId + "' set to " + rate);
                    } else {
                        player.sendMessage(ChatColor.RED + "Failed to set fluctuation rate (must be 0.0-1.0).");
                    }
                }
            }
        } catch (NumberFormatException e) {
            player.sendMessage(ChatColor.RED + "That wasn't a valid number. Edit cancelled.");
        }
    }
}
