package im.manus.smartshop.manager;

import im.manus.smartshop.SmartShop;
import im.manus.smartshop.model.ShopItem;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

public class TransactionManager {

    public static void buyItem(Player player, ShopItem shopItem, int amount) {
        if (!shopItem.isBuyEnabled()) {
            player.sendMessage("§cThis item cannot be bought!");
            return;
        }

        double totalPrice = shopItem.getBuyPrice() * amount;
        if (!SmartShop.getEcon().has(player, totalPrice)) {
            player.sendMessage("§cYou don't have enough money! Required: §a$" + String.format("%.2f", totalPrice));
            return;
        }

        if (!hasSpace(player, shopItem.getMaterial(), amount)) {
            player.sendMessage("§cYour inventory is full!");
            return;
        }

        EconomyResponse response = SmartShop.getEcon().withdrawPlayer(player, totalPrice);
        if (response.transactionSuccess()) {
            player.getInventory().addItem(new ItemStack(shopItem.getMaterial(), amount));
            player.sendMessage("§aBought " + amount + "x " + shopItem.getId() + " for $" + String.format("%.2f", totalPrice));
        } else {
            player.sendMessage("§cTransaction failed: " + response.errorMessage);
        }
    }

    public static void sellItem(Player player, ShopItem shopItem, int amount) {
        if (!shopItem.isSellEnabled()) {
            player.sendMessage("§cThis item cannot be sold!");
            return;
        }

        int playerAmount = getAmount(player, shopItem.getMaterial());
        if (amount == -1) amount = playerAmount;

        if (playerAmount < amount || amount <= 0) {
            player.sendMessage("§cYou don't have enough items to sell!");
            return;
        }

        double totalPrice = shopItem.getSellPrice() * amount;

        removeItems(player, shopItem.getMaterial(), amount);

        EconomyResponse response = SmartShop.getEcon().depositPlayer(player, totalPrice);
        if (response.transactionSuccess()) {
            player.sendMessage("§aSold " + amount + "x " + shopItem.getId() + " for $" + String.format("%.2f", totalPrice));
            SmartShop.getInstance().getEconomyEngine().recordSale(shopItem.getId(), amount);
        } else {
            ItemStack leftover = new ItemStack(shopItem.getMaterial(), amount);
            Map<Integer, ItemStack> notPlaced = player.getInventory().addItem(leftover);
            for (ItemStack remaining : notPlaced.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), remaining);
            }
            player.sendMessage("§cTransaction failed: " + response.errorMessage);
        }
    }

    private static boolean hasSpace(Player player, Material material, int amount) {
        int space = 0;
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (stack == null || stack.getType() == Material.AIR) {
                space += material.getMaxStackSize();
            } else if (stack.getType() == material) {
                space += (material.getMaxStackSize() - stack.getAmount());
            }
        }
        return space >= amount;
    }

    private static int getAmount(Player player, Material material) {
        int amount = 0;
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (stack != null && stack.getType() == material) {
                amount += stack.getAmount();
            }
        }
        return amount;
    }

    private static void removeItems(Player player, Material material, int amount) {
        int remaining = amount;
        ItemStack[] contents = player.getInventory().getStorageContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack stack = contents[i];
            if (stack != null && stack.getType() == material) {
                if (stack.getAmount() <= remaining) {
                    remaining -= stack.getAmount();
                    contents[i] = null;
                } else {
                    stack.setAmount(stack.getAmount() - remaining);
                    remaining = 0;
                    break;
                }
            }
        }
        player.getInventory().setStorageContents(contents);
    }
}
