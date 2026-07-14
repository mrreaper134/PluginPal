package com.example.antiinflationshop.commands;

import com.example.antiinflationshop.AntiInflationShop;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class ShopSetPriceCommand implements CommandExecutor {

    private final AntiInflationShop plugin;

    public ShopSetPriceCommand(AntiInflationShop plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("antiinflationshop.admin")) {
            sender.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return true;
        }

        if (args.length != 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /shop setprice <item> <price>");
            return true;
        }

        String materialName = args[0].toUpperCase();
        Material material;
        try {
            material = Material.valueOf(materialName);
        } catch (IllegalArgumentException e) {
            sender.sendMessage(ChatColor.RED + "Invalid item material: " + materialName);
            return true;
        }

        double price;
        try {
            price = Double.parseDouble(args[1]);
            if (price < 0) {
                sender.sendMessage(ChatColor.RED + "Price cannot be negative.");
                return true;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "Invalid price format: " + args[1]);
            return true;
        }

        plugin.getConfigManager().setBasePrice(material, price);
        sender.sendMessage(ChatColor.GREEN + "Base price for " + materialName + " set to " + price);

        // Optionally save immediately or let onDisable handle it
        // plugin.getConfigManager().saveShopData(); // Uncomment if immediate save is desired

        return true;
    }
}
