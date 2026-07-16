package com.example.landclaim.commands;

import com.example.landclaim.ClaimPlugin;
import com.example.landclaim.config.ConfigManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

/**
 * Command-line mirror of every GUI button in WarEditorGUI. Both paths funnel through
 * ConfigManager#set, so the GUI and this command can never drift out of sync.
 *
 * Usage: /waradmin set <dotted.config.path> <value>
 *        /waradmin reload
 */
public class AdminConfigCommand implements CommandExecutor {

    private final ConfigManager config;

    public AdminConfigCommand(ClaimPlugin plugin) {
        this.config = plugin.getConfigManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("landclaim.admin.editor")) { sender.sendMessage("§cNo permission."); return true; }
        if (args.length == 0) { sender.sendMessage("§7Usage: /waradmin <set|reload>"); return true; }

        if (args[0].equalsIgnoreCase("reload")) {
            config.reload();
            sender.sendMessage("§aConfig reloaded from disk.");
            return true;
        }

        if (args[0].equalsIgnoreCase("set")) {
            if (args.length < 3) { sender.sendMessage("§cUsage: /waradmin set <key> <value>"); return true; }
            String path = args[1];
            String rawValue = args[2];
            Object parsed = parseValue(rawValue);
            config.set(path, parsed);
            sender.sendMessage("§aSet §f" + path + " §a= §f" + parsed);
            return true;
        }

        sender.sendMessage("§7Usage: /waradmin <set|reload>");
        return true;
    }

    /** Best-effort type inference so admins don't have to specify a type flag. */
    private Object parseValue(String raw) {
        if (raw.equalsIgnoreCase("true") || raw.equalsIgnoreCase("false")) return Boolean.parseBoolean(raw);
        try { return Integer.parseInt(raw); } catch (NumberFormatException ignored) {}
        try { return Double.parseDouble(raw); } catch (NumberFormatException ignored) {}
        return raw;
    }
}
