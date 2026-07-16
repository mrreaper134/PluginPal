package im.manus.smartshop.manager;

import im.manus.smartshop.SmartShop;
import im.manus.smartshop.economy.EconomyEngine;
import im.manus.smartshop.model.ShopItem;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class TransactionManager {
    public static void buyItem(Player player, ShopItem shopItem, int amount) {
        if (!shopItem.isBuyEnabled()) {
            player.sendMessage("\u00a7cThis item cannot be bought!");
            return;
        }
        EconomyEngine engine = SmartShop.getInstance().getEconomyEngine();
        double totalPrice = engine.calculateBuyPrice(shopItem.getId(), amount);
        if (!SmartShop.getEcon().has((OfflinePlayer) player, totalPrice)) {
            player.sendMessage("\u00a7cYou don't have enough money! Required: \u00a7a$" + String.format("%.2f", totalPrice));
            return;
        }
        if (!TransactionManager.hasSpace(player, shopItem.getMaterial(), amount)) {
            player.sendMessage("\u00a7cYour inventory is full!");
            return;
        }
        EconomyResponse response = SmartShop.getEcon().withdrawPlayer((OfflinePlayer) player, totalPrice);
        if (response.transactionSuccess()) {
            player.getInventory().addItem(new ItemStack(shopItem.getMaterial(), amount));
            player.sendMessage("\u00a7aBought " + amount + "x " + shopItem.getId() + " for $" + String.format("%.2f", totalPrice));
        } else {
            player.sendMessage("\u00a7cTransaction failed: " + response.errorMessage);
        }
    }

    public static void sellItem(Player player, ShopItem shopItem, int amount) {
        if (!shopItem.isSellEnabled()) {
            player.sendMessage("\u00a7cThis item cannot be sold!");
            return;
        }
        int playerAmount = TransactionManager.getAmount(player, shopItem.getMaterial());
        if (amount == -1) {
            amount = playerAmount;
        }
        if (playerAmount < amount || amount <= 0) {
            player.sendMessage("\u00a7cYou don't have enough items to sell!");
            return;
        }
        EconomyEngine engine = SmartShop.getInstance().getEconomyEngine();
        double totalPrice = engine.calculateSellPrice(shopItem.getId(), amount);
        if (!engine.canPlayerEarn(player.getUniqueId(), totalPrice)) {
            player.sendMessage("\u00a7cYou've reached your hourly shop earnings limit! Remaining: \u00a7a$" + String.format("%.2f", engine.remainingHourlyAllowance(player.getUniqueId())));
            return;
        }
        TransactionManager.removeItems(player, shopItem.getMaterial(), amount);
        EconomyResponse response = SmartShop.getEcon().depositPlayer((OfflinePlayer) player, totalPrice);
        if (response.transactionSuccess()) {
            player.sendMessage("\u00a7aSold " + amount + "x " + shopItem.getId() + " for $" + String.format("%.2f", totalPrice));
            engine.recordSale(shopItem.getId(), amount);
            engine.recordEarnings(player.getUniqueId(), totalPrice);
        } else {
            player.getInventory().addItem(new ItemStack(shopItem.getMaterial(), amount));
            player.sendMessage("\u00a7cTransaction failed: " + response.errorMessage);
        }
    }

    private static boolean hasSpace(Player player, Material material, int amount) {
        int space = 0;
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (stack == null || stack.getType() == Material.AIR) {
                space += material.getMaxStackSize();
                continue;
            }
            if (stack.getType() != material) continue;
            space += material.getMaxStackSize() - stack.getAmount();
        }
        return space >= amount;
    }

    private static int getAmount(Player player, Material material) {
        int amount = 0;
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (stack == null || stack.getType() != material) continue;
            amount += stack.getAmount();
        }
        return amount;
    }

    private static void removeItems(Player player, Material material, int amount) {
        int remaining = amount;
        ItemStack[] contents = player.getInventory().getStorageContents();
        for (int i = 0; i < contents.length; ++i) {
            ItemStack stack = contents[i];
            if (stack == null || stack.getType() != material) continue;
            if (stack.getAmount() <= remaining) {
                remaining -= stack.getAmount();
                contents[i] = null;
                continue;
            }
            stack.setAmount(stack.getAmount() - remaining);
            remaining = 0;
            break;
        }
        player.getInventory().setStorageContents(contents);
    }
}
