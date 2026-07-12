package com.customboss.commands;

import com.customboss.CustomBossPlugin;
import com.customboss.boss.BossData;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class BossCommand implements CommandExecutor, TabCompleter {

    private final CustomBossPlugin plugin;

    public BossCommand(CustomBossPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("customboss.admin")) {
            sender.sendMessage(plugin.msg("&cYou don't have permission to do that."));
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("gui")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(plugin.msg("&cOnly players can open the GUI. Use subcommands instead."));
                return true;
            }
            plugin.getGuiManager().openMainMenu(player, 0);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "create" -> {
                if (args.length < 2) {
                    sender.sendMessage(plugin.msg("&cUsage: /customboss create <id>"));
                    return true;
                }
                String id = args[1];
                if (plugin.getBossManager().getBoss(id) != null) {
                    sender.sendMessage(plugin.msg("&cA boss with that ID already exists."));
                    return true;
                }
                plugin.getBossManager().createBoss(id);
                sender.sendMessage(plugin.msg("&aCreated boss '" + id + "'. Use /customboss gui to configure it."));
            }
            case "delete" -> {
                if (args.length < 2) {
                    sender.sendMessage(plugin.msg("&cUsage: /customboss delete <id>"));
                    return true;
                }
                boolean removed = plugin.getBossManager().deleteBoss(args[1]);
                sender.sendMessage(removed ? plugin.msg("&aDeleted boss '" + args[1] + "'.")
                        : plugin.msg("&cNo boss found with that ID."));
            }
            case "spawn" -> {
                if (args.length < 2) {
                    sender.sendMessage(plugin.msg("&cUsage: /customboss spawn <id>"));
                    return true;
                }
                BossData data = plugin.getBossManager().getBoss(args[1]);
                if (data == null) {
                    sender.sendMessage(plugin.msg("&cNo boss found with that ID."));
                    return true;
                }
                if (!data.hasSpawnLocation()) {
                    sender.sendMessage(plugin.msg("&cThis boss has no spawn location set. Use /customboss setloc " + args[1]));
                    return true;
                }
                LivingEntity spawned = plugin.getBossManager().spawnBoss(data);
                sender.sendMessage(spawned != null ? plugin.msg("&aBoss spawned.") : plugin.msg("&cFailed to spawn boss."));
            }
            case "setloc" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(plugin.msg("&cOnly players can use this command."));
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage(plugin.msg("&cUsage: /customboss setloc <id>"));
                    return true;
                }
                BossData data = plugin.getBossManager().getBoss(args[1]);
                if (data == null) {
                    sender.sendMessage(plugin.msg("&cNo boss found with that ID."));
                    return true;
                }
                data.setSpawnLocation(player.getLocation());
                plugin.getBossManager().saveAll();
                plugin.getBossManager().scheduleAutoSpawn(data);
                sender.sendMessage(plugin.msg("&aSpawn location set for '" + args[1] + "'."));
            }
            case "list" -> {
                if (plugin.getBossManager().getAllBosses().isEmpty()) {
                    sender.sendMessage(plugin.msg("&7No bosses configured yet."));
                    return true;
                }
                sender.sendMessage(plugin.msg("&6Configured bosses:"));
                for (String id : plugin.getBossManager().getAllBosses().keySet()) {
                    sender.sendMessage(ChatColor.GRAY + " - " + id);
                }
            }
            case "reload" -> {
                plugin.getBossManager().cancelAll();
                plugin.reloadConfig();
                plugin.getBossManager().load();
                plugin.getBossManager().scheduleAll();
                sender.sendMessage(plugin.msg("&aConfiguration reloaded."));
            }
            default -> sendHelp(sender);
        }
        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(plugin.msg("&6CustomBossPlugin commands:"));
        sender.sendMessage(ChatColor.GRAY + "/customboss gui &7- open the GUI manager");
        sender.sendMessage(ChatColor.GRAY + "/customboss create <id>");
        sender.sendMessage(ChatColor.GRAY + "/customboss delete <id>");
        sender.sendMessage(ChatColor.GRAY + "/customboss spawn <id>");
        sender.sendMessage(ChatColor.GRAY + "/customboss setloc <id>");
        sender.sendMessage(ChatColor.GRAY + "/customboss list");
        sender.sendMessage(ChatColor.GRAY + "/customboss reload");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.addAll(List.of("gui", "create", "delete", "spawn", "setloc", "list", "reload"));
            return filter(options, args[0]);
        }
        if (args.length == 2 && List.of("delete", "spawn", "setloc").contains(args[0].toLowerCase())) {
            return filter(new ArrayList<>(plugin.getBossManager().getAllBosses().keySet()), args[1]);
        }
        return options;
    }

    private List<String> filter(List<String> options, String prefix) {
        return options.stream().filter(o -> o.toLowerCase().startsWith(prefix.toLowerCase())).collect(Collectors.toList());
    }
}
