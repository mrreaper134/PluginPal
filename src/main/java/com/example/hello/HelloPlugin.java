package com.example.hello;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class HelloPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        getLogger().info("HelloPlugin has been enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("HelloPlugin has been disabled!");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("hello")) {
            if (sender instanceof Player player) {
                sender.sendMessage("§aHello, " + player.getName() + "!");
            } else {
                sender.sendMessage("Hello, console!");
            }
            return true;
        }
        return false;
    }
}
