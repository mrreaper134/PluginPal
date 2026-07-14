package com.example.antiinflationshop.commands;

import com.example.antiinflationshop.AntiInflationShop;
import com.example.antiinflationshop.gui.ShopGUI;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ShopCommand implements CommandExecutor {

    private final AntiInflationShop plugin;

    public ShopCommand(AntiInflationShop plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be run by a player.");
            return true;
        }

        Player player = (Player) sender;

        // Check for permission
        if (!player.hasPermission("antiinflationshop.use")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return true;
        }

        // Open the shop GUI
        new ShopGUI(plugin).openInventory(player);

        return true;
    }
}
