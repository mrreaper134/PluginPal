package com.example.antiinflationshop.commands;

import com.example.antiinflationshop.AntiInflationShop;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class ShopReloadCommand implements CommandExecutor {

    private final AntiInflationShop plugin;

    public ShopReloadCommand(AntiInflationShop plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("antiinflationshop.admin")) {
            sender.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return true;
        }

        plugin.getConfigManager().reloadShopData();
        sender.sendMessage(ChatColor.GREEN + "AntiInflationShop data reloaded successfully.");

        return true;
    }
}
