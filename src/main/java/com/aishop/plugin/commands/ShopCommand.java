package com.aishop.plugin.commands;

import com.aishop.plugin.ShopManager;
import com.aishop.plugin.gui.AdminGUI;
import com.aishop.plugin.gui.ShopGUI;
import com.aishop.plugin.model.ShopItem;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ShopCommand implements CommandExecutor, TabCompleter {

    private final ShopManager shopManager;

    public ShopCommand(ShopManager shopManager) {
        this.shopManager = shopManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            return openShop(sender);
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "reload" -> {
                if (!requireAdmin(sender)) return true;
                shopManager.reload();
                sender.sendMessage(ChatColor.GREEN + "Anti-Inflation Shop config reloaded.");
                return true;
            }
            case "setprice" -> {
                if (!requireAdmin(sender)) return true;
                if (args.length < 3) {
                    sender.sendMessage(ChatColor.RED + "Usage: /shop setprice <item> <price>");
                    return true;
                }
                return setPrice(sender, args[1], args[2]);
            }
            case "setstock" -> {
                if (!requireAdmin(sender)) return true;
                if (args.length < 3) {
                    sender.sendMessage(ChatColor.RED + "Usage: /shop setstock <item> <amount>");
                    return true;
                }
                return setStock(sender, args[1], args[2]);
            }
            case "setmaxstock" -> {
                if (!requireAdmin(sender)) return true;
                if (args.length < 3) {
                    sender.sendMessage(ChatColor.RED + "Usage: /shop setmaxstock <item> <amount>");
                    return true;
                }
                return setMaxStock(sender, args[1], args[2]);
            }
            case "admin" -> {
                if (!requireAdmin(sender)) return true;
                return openAdmin(sender);
            }
            case "info" -> {
                if (args.length < 2) {
                    sender.sendMessage(ChatColor.RED + "Usage: /shop info <item>");
                    return true;
                }
                return info(sender, args[1]);
            }
            default -> {
                sender.sendMessage(ChatColor.RED + "Unknown subcommand. Try /shop, /shop reload, /shop setprice, /shop setstock, /shop setmaxstock, /shop admin, /shop info");
                return true;
            }
        }
    }

    private boolean requireAdmin(CommandSender sender) {
        if (!sender.hasPermission("aishop.admin")) {
            sender.sendMessage(ChatColor.RED + "You do not have permission to do that.");
            return false;
        }
        return true;
    }

    private boolean openShop(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can open the shop.");
            return true;
        }
        if (!player.hasPermission("aishop.use")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use the shop.");
            return true;
        }
        player.openInventory(new ShopGUI(shopManager).getInventory());
        return true;
    }

    private boolean openAdmin(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can open the admin GUI.");
            return true;
        }
        player.openInventory(new AdminGUI(shopManager).getInventory());
        return true;
    }

    private boolean setPrice(CommandSender sender, String itemId, String priceStr) {
        try {
            double price = Double.parseDouble(priceStr);
            if (shopManager.setBasePrice(itemId, price)) {
                sender.sendMessage(ChatColor.GREEN + "Set base price of '" + itemId + "' to " +
                        shopManager.getCurrencySymbol() + price);
            } else {
                sender.sendMessage(ChatColor.RED + "Unknown item or invalid price: " + itemId);
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "Price must be a number.");
        }
        return true;
    }

    private boolean setStock(CommandSender sender, String itemId, String stockStr) {
        try {
            int stock = Integer.parseInt(stockStr);
            if (shopManager.setStock(itemId, stock)) {
                sender.sendMessage(ChatColor.GREEN + "Set stock of '" + itemId + "' to " + stock);
            } else {
                sender.sendMessage(ChatColor.RED + "Unknown item or invalid stock: " + itemId);
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "Stock must be a whole number.");
        }
        return true;
    }

    private boolean setMaxStock(CommandSender sender, String itemId, String stockStr) {
        try {
            int stock = Integer.parseInt(stockStr);
            if (shopManager.setMaxStock(itemId, stock)) {
                sender.sendMessage(ChatColor.GREEN + "Set max stock of '" + itemId + "' to " + stock);
            } else {
                sender.sendMessage(ChatColor.RED + "Unknown item or invalid stock: " + itemId);
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "Max stock must be a whole number.");
        }
        return true;
    }

    private boolean info(CommandSender sender, String itemId) {
        ShopItem item = shopManager.getItem(itemId);
        if (item == null) {
            sender.sendMessage(ChatColor.RED + "Unknown item: " + itemId);
            return true;
        }
        String c = shopManager.getCurrencySymbol();
        sender.sendMessage(ChatColor.GOLD + "=== " + item.getId() + " ===");
        sender.sendMessage(ChatColor.GRAY + "Base Price: " + ChatColor.WHITE + c + item.getBasePrice());
        sender.sendMessage(ChatColor.GRAY + "Modifier: " + ChatColor.WHITE + String.format("%.3f", item.getPriceModifier()));
        sender.sendMessage(ChatColor.GRAY + "Buy Price: " + ChatColor.GREEN + c + item.getCurrentBuyPrice());
        sender.sendMessage(ChatColor.GRAY + "Sell Price: " + ChatColor.GOLD + c + item.getCurrentSellPrice());
        sender.sendMessage(ChatColor.GRAY + "Stock: " + ChatColor.WHITE + item.getStock() + "/" + item.getMaxStock());
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.addAll(List.of("reload", "setprice", "setstock", "setmaxstock", "admin", "info"));
            return filter(options, args[0]);
        }
        if (args.length == 2 && List.of("setprice", "setstock", "setmaxstock", "info").contains(args[0].toLowerCase())) {
            return filter(new ArrayList<>(shopManager.getItems().keySet()), args[1]);
        }
        return options;
    }

    private List<String> filter(List<String> options, String prefix) {
        return options.stream()
                .filter(o -> o.toLowerCase().startsWith(prefix.toLowerCase()))
                .collect(Collectors.toList());
    }
}
