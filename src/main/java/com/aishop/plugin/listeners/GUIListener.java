package com.aishop.plugin.listeners;

import com.aishop.plugin.ShopManager;
import com.aishop.plugin.economy.VaultEconomy;
import com.aishop.plugin.gui.AdminGUI;
import com.aishop.plugin.gui.ShopGUI;
import com.aishop.plugin.model.ShopItem;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.Locale;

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
        // Ignore clicks from inventories that are not our ShopGUI or AdminGUI
        if (!(holder instanceof ShopGUI) && !(holder instanceof AdminGUI)) return;

        event.setCancelled(true); // Always cancel inventory events for our GUIs
        if (!(event.getWhoClicked() instanceof Player player)) return;

        int slot = event.getRawSlot();

        // Handle clicks on the main inventory (where player items are) - should not happen if cancelling
        if (slot < 0 || slot >= event.getInventory().getSize()) {
            // If the click was outside the GUI bounds, let it potentially affect player inventory (e.g. dropping items)
            // However, most GUI interactions should be within the bounds.
            // For simplicity, we'll just return if outside, as we've cancelled the event.
            return;
        }

        if (holder instanceof ShopGUI shopGUI) {
            handleShopClick(player, shopGUI, event);
        } else if (holder instanceof AdminGUI adminGUI) {
            handleAdminClick(player, adminGUI, event);
        }
    }

    private void handleShopClick(Player player, ShopGUI gui, InventoryClickEvent event) {
        int slot = event.getRawSlot();

        // Check for control buttons first
        // Using Inventory size and specific slots for buttons
        int inventorySize = event.getInventory().getSize();
        int closeButtonSlot = inventorySize - 1; // Assuming close button is the last item
        int refreshButtonSlot = inventorySize > 9 ? inventorySize - 9 : 0; // Assuming refresh button is first item of bottom row

        if (slot == closeButtonSlot) { // Close button
            player.closeInventory();
            return;
        }
        if (slot == refreshButtonSlot) { // Refresh button
            gui.refresh();
            player.sendMessage(ChatColor.AQUA + "Prices refreshed.");
            return;
        }

        // Handle item clicks
        String itemId = gui.getItemIdAt(slot);
        if (itemId == null) return; // Clicked on a filler slot

        ShopItem item = shopManager.getItem(itemId);
        if (item == null) {
            player.sendMessage(ChatColor.RED + "Error: Item not found!");
            return;
        }

        boolean shiftClicked = event.isShiftClick();
        ClickType clickType = event.getClick();
        int amount = shiftClicked ? 10 : 1;

        ShopManager.TxResult result;
        boolean isBuyAction = clickType == ClickType.LEFT || clickType == ClickType.SHIFT_LEFT;
        boolean isSellAction = clickType == ClickType.RIGHT || clickType == ClickType.SHIFT_RIGHT;

        if (isBuyAction) {
            result = shopManager.buy(player, itemId, amount);
            reportTx(player, item, result, true, amount);
        } else if (isSellAction) {
            result = shopManager.sell(player, itemId, amount);
            reportTx(player, item, result, false, amount);
        } else {
            // Unhandled click type
            return;
        }

        // Refresh the GUI after a transaction attempt
        gui.refresh();
    }

    private void reportTx(Player player, ShopItem item, ShopManager.TxResult result, boolean isBuy, int amount) {
        String currency = shopManager.getCurrencySymbol();
        String itemName = ChatColor.stripColor(item.getDisplayName()); // Use the item's display name

        switch (result) {
            case SUCCESS -> {
                if (isBuy) {
                    player.sendMessage(ChatColor.GREEN + "Bought " + amount + "x " + itemName + ". " +
                                       (amount > 1 ? "Total cost: " + currency + String.format("%.2f", item.quoteBuyTotal(amount)) : "Total cost: " + currency + String.format("%.2f", item.getCurrentBuyPrice())) +
                                       ". New price: " + currency + String.format("%.2f", item.getCurrentBuyPrice()));
                } else {
                    player.sendMessage(ChatColor.GOLD + "Sold " + amount + "x " + itemName + ". " +
                                       (amount > 1 ? "Total payout: " + currency + String.format("%.2f", item.quoteSellTotal(amount)) : "Total payout: " + currency + String.format("%.2f", item.getCurrentSellPrice())) +
                                       ". New price: " + currency + String.format("%.2f", item.getCurrentBuyPrice()));
                }
            }
            case INSUFFICIENT_FUNDS -> player.sendMessage(ChatColor.RED + "You don't have enough money.");
            case INSUFFICIENT_STOCK -> player.sendMessage(ChatColor.RED +
                    (isBuy ? "The shop doesn't have enough stock for that." : "You don't have enough of that item to sell."));
            case ECONOMY_UNAVAILABLE -> player.sendMessage(ChatColor.RED + "Economy service is unavailable. Please contact an admin.");
            case UNKNOWN_ITEM -> player.sendMessage(ChatColor.RED + "This item is no longer available in the shop.");
            case INVALID_AMOUNT -> player.sendMessage(ChatColor.RED + "Invalid quantity specified.");
        }
    }

    private void handleAdminClick(Player player, AdminGUI gui, InventoryClickEvent event) {
        if (!player.hasPermission("aishop.admin")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use shop admin commands.");
            player.closeInventory();
            return;
        }

        int slot = event.getRawSlot();
        int inventorySize = event.getInventory().getSize();
        int closeButtonSlot = inventorySize - 1;
        int reloadButtonSlot = inventorySize - 9;
        int saveButtonSlot = inventorySize - 5;

        if (slot == closeButtonSlot) { // Close button
            player.closeInventory();
            return;
        }
        if (slot == reloadButtonSlot) { // Reload config button
            shopManager.reload();
            gui.refresh(); // Refresh the GUI to show reloaded items
            player.sendMessage(ChatColor.AQUA + "Shop configuration reloaded.");
            return;
        }
        if (slot == saveButtonSlot) { // Save config button
            shopManager.save();
            player.sendMessage(ChatColor.GREEN + "Shop configuration saved.");
            return;
        }

        String itemId = gui.getItemIdAt(slot);
        if (itemId == null) return; // Clicked on a filler slot

        ShopItem item = shopManager.getItem(itemId);
        if (item == null) {
            player.sendMessage(ChatColor.RED + "Error: Item not found!");
            return;
        }

        ClickType click = event.getClick();
        ShopManager.PendingAction action = null;
        String prompt = "";

        // Determine the action and prompt based on the click type
        if (click == ClickType.LEFT) {
            action = ShopManager.PendingAction.SET_BASE_PRICE;
            prompt = "Enter the new BASE PRICE for '" + item.getDisplayName() + "' (or 'cancel') in chat:";
        } else if (click == ClickType.SHIFT_LEFT) {
            action = ShopManager.PendingAction.SET_PRICE_MODIFIER;
            prompt = "Enter the new PRICE MODIFIER (must be between " + shopManager.getMinModifier() + " and " + shopManager.getMaxModifier() + ") for '" + item.getDisplayName() + "' (or 'cancel') in chat:";
        } else if (click == ClickType.RIGHT) {
            action = ShopManager.PendingAction.SET_STOCK;
            prompt = "Enter the new CURRENT STOCK for '" + item.getDisplayName() + "' (or 'cancel') in chat:";
        } else if (click == ClickType.SHIFT_RIGHT) {
            action = ShopManager.PendingAction.SET_MAX_STOCK;
            prompt = "Enter the new MAX STOCK for '" + item.getDisplayName() + "' (or 'cancel') in chat:";
        } else if (event.isCtrlDown() && click == ClickType.LEFT) {
            action = ShopManager.PendingAction.SET_FLUCTUATION_RATE;
            prompt = "Enter the new FLUCTUATION RATE (0.0 to 1.0) for '" + item.getDisplayName() + "' (or 'cancel') in chat:";
        } else if (event.isCtrlDown() && click == ClickType.RIGHT) {
            action = ShopManager.PendingAction.SET_SALE_MARGIN;
            prompt = "Enter the new SELL MARGIN (e.g., 0.7 for 70%) for '" + item.getDisplayName() + "' (or 'cancel') in chat:";
        } else if (event.isCtrlDown() && event.isShiftClick() && click == ClickType.LEFT) {
            action = ShopManager.PendingAction.SET_DISPLAY_NAME;
            prompt = "Enter the new DISPLAY NAME for '" + item.getDisplayName() + "' (or 'cancel') in chat:";
        } else if (event.isCtrlDown() && event.isShiftClick() && click == ClickType.RIGHT) {
            action = ShopManager.PendingAction.SET_MATERIAL;
            prompt = "Enter the new MATERIAL name for '" + item.getDisplayName() + "' (e.g., STONE, DIAMOND_SWORD) (or 'cancel') in chat:";
        }

        if (action != null) {
            shopManager.setPendingEdit(player, action, itemId);
            player.closeInventory(); // Close the GUI to prevent further interaction while typing
            player.sendMessage(ChatColor.YELLOW + prompt);
        }
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        // Check if the player has a pending edit action registered
        if (!shopManager.hasPendingEdit(player)) {
            return; // Not in a pending edit state, let chat proceed normally
        }

        event.setCancelled(true); // Cancel the chat event to process it ourselves
        String message = event.getMessage().trim();

        // Retrieve and consume the pending edit
        ShopManager.PendingEdit edit = shopManager.consumePendingEdit(player);
        if (edit == null) return; // Should not happen if hasPendingEdit was true, but good practice to check

        // Handle cancellation
        if (message.equalsIgnoreCase("cancel")) {
            player.sendMessage(ChatColor.GRAY + "Edit cancelled.");
            return;
        }

        // Process the edit on the main server thread because chat is async
        Bukkit.getScheduler().runTask(shopManager.plugin, () -> {
            applyEdit(player, edit, message);
        });
    }

    private void applyEdit(Player player, ShopManager.PendingEdit edit, String message) {
        boolean success = false;
        String feedback = "";
        String currency = shopManager.getCurrencySymbol();

        try {
            switch (edit.action) {
                case SET_BASE_PRICE -> {
                    double price = Double.parseDouble(message);
                    success = shopManager.setBasePriceDirect(edit.itemId, price);
                    feedback = "Base price for '" + edit.itemId + "' set to " + currency + String.format("%.2f", price);
                }
                case SET_STOCK -> {
                    int stock = Integer.parseInt(message);
                    success = shopManager.setStock(edit.itemId, stock);
                    feedback = "Current stock for '" + edit.itemId + "' set to " + stock;
                }
                case SET_MAX_STOCK -> {
                    int maxStock = Integer.parseInt(message);
                    success = shopManager.setMaxStock(edit.itemId, maxStock);
                    feedback = "Max stock for '" + edit.itemId + "' set to " + maxStock;
                }
                case SET_FLUCTUATION_RATE -> {
                    double rate = Double.parseDouble(message);
                    if (rate >= 0.0 && rate <= 1.0) {
                        success = shopManager.setFluctuationRate(edit.itemId, rate);
                        feedback = "Fluctuation rate for '" + edit.itemId + "' set to " + String.format("%.3f", rate);
                    } else {
                        feedback = "Fluctuation rate must be between 0.0 and 1.0.";
                    }
                }
                case SET_PRICE_MODIFIER -> {
                    double modifier = Double.parseDouble(message);
                    if (modifier >= shopManager.getMinModifier() && modifier <= shopManager.getMaxModifier()) {
                        success = shopManager.setPriceModifier(edit.itemId, modifier);
                        feedback = "Price modifier for '" + edit.itemId + "' set to " + String.format("%.3f", modifier);
                    } else {
                        feedback = "Price modifier must be between " + shopManager.getMinModifier() + " and " + shopManager.getMaxModifier() + ".";
                    }
                }
                case SET_SALE_MARGIN -> {
                    double margin = Double.parseDouble(message);
                    if (margin > 0.0 && margin < 1.0) {
                        success = shopManager.setSellMargin(edit.itemId, margin);
                        feedback = "Sell margin for '" + edit.itemId + "' set to " + String.format("%.2f", margin);
                    } else {
                        feedback = "Sell margin must be between 0.0 and 1.0 (exclusive).";
                    }
                }
                case SET_DISPLAY_NAME -> {
                    success = shopManager.setDisplayName(edit.itemId, message);
                    feedback = "Display name for '" + edit.itemId + "' set to '" + message + "'";
                }
                case SET_MATERIAL -> {
                    Material material = Material.matchMaterial(message);
                    if (material != null && material.isItem()) {
                        success = shopManager.setMaterial(edit.itemId, material);
                        feedback = "Material for '" + edit.itemId + "' set to " + material.name();
                    } else {
                        feedback = "Invalid material name. Please use a valid Minecraft material name.";
                    }
                }
            }
        } catch (NumberFormatException e) {
            feedback = "Invalid number format. Please enter a valid number.";
        }

        if (success) {
            player.sendMessage(ChatColor.GREEN + feedback);
            // Refresh the GUI to reflect changes, especially for display name/material changes
            // Re-open the GUI for the player
            Bukkit.getScheduler().runTask(shopManager.plugin, () -> {
                player.closeInventory();
                player.openInventory(new AdminGUI(shopManager).getInventory());
            });
        } else {
            player.sendMessage(ChatColor.RED + "Failed to update '" + edit.itemId + "'. " + feedback);
        }
    }
}
