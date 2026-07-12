package com.customboss.commands;

import com.customboss.CustomBossPlugin;
import com.customboss.gui.BossListGUI;
import com.customboss.gui.MainMenuGUI;
import com.customboss.manager.ActiveBossManager;
import com.customboss.manager.BossManager;
import com.customboss.model.BossTemplate;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class BossCommand implements CommandExecutor, TabCompleter {

    private final CustomBossPlugin plugin;
    private final BossManager bossManager;
    private final ActiveBossManager activeBossManager;

    public BossCommand(CustomBossPlugin plugin) {
        this.plugin = plugin;
        this.bossManager = plugin.getBossManager();
        this.activeBossManager = plugin.getActiveBossManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("customboss.admin")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission to do that.");
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String sub = args[0].toLowerCase();

        switch (sub) {
            case "gui": {
                requirePlayer(sender, p -> BossListGUI.open(p, bossManager));
                return true;
            }
            case "create": {
                if (args.length < 2) { sender.sendMessage(ChatColor.RED + "Usage: /customboss create <id>"); return true; }
                String id = args[1];
                if (bossManager.exists(id)) { sender.sendMessage(ChatColor.RED + "A boss with that ID already exists."); return true; }
                BossTemplate t = bossManager.create(id);
                sender.sendMessage(ChatColor.GREEN + "Created boss '" + id + "'.");
                requirePlayer(sender, p -> MainMenuGUI.open(p, t));
                return true;
            }
            case "edit": {
                if (args.length < 2) { sender.sendMessage(ChatColor.RED + "Usage: /customboss edit <id>"); return true; }
                BossTemplate t = bossManager.get(args[1]);
                if (t == null) { sender.sendMessage(ChatColor.RED + "No boss with that ID."); return true; }
                requirePlayer(sender, p -> MainMenuGUI.open(p, t));
                return true;
            }
            case "list": {
                if (bossManager.getAll().isEmpty()) {
                    sender.sendMessage(ChatColor.YELLOW + "No custom bosses created yet.");
                    return true;
                }
                sender.sendMessage(ChatColor.GOLD + "Custom bosses (" + bossManager.getAll().size() + "):");
                for (String id : bossManager.getAll().keySet()) {
                    sender.sendMessage(ChatColor.GRAY + " - " + ChatColor.WHITE + id);
                }
                return true;
            }
            case "spawn": {
                if (args.length < 2) { sender.sendMessage(ChatColor.RED + "Usage: /customboss spawn <id> [player]"); return true; }
                BossTemplate t = bossManager.get(args[1]);
                if (t == null) { sender.sendMessage(ChatColor.RED + "No boss with that ID."); return true; }

                Player target;
                if (args.length >= 3) {
                    target = plugin.getServer().getPlayer(args[2]);
                    if (target == null) { sender.sendMessage(ChatColor.RED + "Player not found."); return true; }
                } else if (sender instanceof Player) {
                    target = (Player) sender;
                } else {
                    sender.sendMessage(ChatColor.RED + "Console must specify a player: /customboss spawn <id> <player>");
                    return true;
                }

                activeBossManager.spawn(t, target.getLocation());
                sender.sendMessage(ChatColor.GREEN + "Spawned boss '" + t.getId() + "' at " + target.getName() + "'s location.");
                return true;
            }
            case "delete": {
                if (args.length < 2) { sender.sendMessage(ChatColor.RED + "Usage: /customboss delete <id>"); return true; }
                if (!bossManager.exists(args[1])) { sender.sendMessage(ChatColor.RED + "No boss with that ID."); return true; }
                bossManager.delete(args[1]);
                sender.sendMessage(ChatColor.GREEN + "Deleted boss '" + args[1] + "'.");
                return true;
            }
            case "reload": {
                bossManager.loadAll();
                plugin.reloadConfig();
                sender.sendMessage(ChatColor.GREEN + "Reloaded CustomBossSystem configuration.");
                return true;
            }
            default:
                sendHelp(sender);
                return true;
        }
    }

    private void requirePlayer(CommandSender sender, java.util.function.Consumer<Player> action) {
        if (sender instanceof Player) {
            action.accept((Player) sender);
        } else {
            sender.sendMessage(ChatColor.RED + "This can only be used in-game.");
        }
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "CustomBossSystem Commands:");
        sender.sendMessage(ChatColor.YELLOW + "/customboss gui" + ChatColor.GRAY + " - open the boss manager GUI");
        sender.sendMessage(ChatColor.YELLOW + "/customboss create <id>" + ChatColor.GRAY + " - create a new boss");
        sender.sendMessage(ChatColor.YELLOW + "/customboss edit <id>" + ChatColor.GRAY + " - edit an existing boss");
        sender.sendMessage(ChatColor.YELLOW + "/customboss list" + ChatColor.GRAY + " - list all bosses");
        sender.sendMessage(ChatColor.YELLOW + "/customboss spawn <id> [player]" + ChatColor.GRAY + " - spawn a boss");
        sender.sendMessage(ChatColor.YELLOW + "/customboss delete <id>" + ChatColor.GRAY + " - delete a boss");
        sender.sendMessage(ChatColor.YELLOW + "/customboss reload" + ChatColor.GRAY + " - reload config/data from disk");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.addAll(Arrays.asList("gui", "create", "edit", "list", "spawn", "delete", "reload"));
            return filter(options, args[0]);
        }
        if (args.length == 2 && Arrays.asList("edit", "spawn", "delete").contains(args[0].toLowerCase())) {
            options.addAll(bossManager.getAll().keySet());
            return filter(options, args[1]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("spawn")) {
            return null; // default to online player names
        }
        return options;
    }

    private List<String> filter(List<String> options, String prefix) {
        return options.stream()
                .filter(s -> s.toLowerCase().startsWith(prefix.toLowerCase()))
                .collect(Collectors.toList());
    }
}
