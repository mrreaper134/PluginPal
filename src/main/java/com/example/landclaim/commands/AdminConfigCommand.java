package com.example.landclaim.commands;

import com.example.landclaim.ClaimPlugin;
import com.example.landclaim.config.ConfigManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Command-line mirror of every GUI button in WarEditorGUI. Both paths funnel through
 * ConfigManager#set, so the GUI and this command can never drift out of sync.
 *
 * Usage: /waradmin set <dotted.config.path> <value>
 *        /waradmin reload
 */
public class AdminConfigCommand implements CommandExecutor, TabCompleter {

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

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return filterPrefix(Arrays.asList("set", "reload"), args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("set")) {
            return filterPrefix(Arrays.asList(
                    "claims.tool-material",
                    "claims.blocks-per-hour",
                    "claims.starting-blocks",
                    "teams.max-size",
                    "teams.friendly-fire",
                    "war.declaration-cost-currency",
                    "war.declaration-cost-claimblocks",
                    "war.consent-timeout-seconds",
                    "war.prepare-duration-minutes",
                    "war.active-duration-minutes",
                    "war.behavior-mode",
                    "war.temp-trust-level",
                    "war.rollback-blocks-on-end",
                    "war.victory.attacker-kills-required",
                    "war.victory.defender-kills-required",
                    "war.victory.war-core-block",
                    "war.victory.defender-wins-on-timeout"
            ), args[1]);
        }
        return Collections.emptyList();
    }

    /** Best-effort type inference so admins don't have to specify a type flag. */
    private Object parseValue(String raw) {
        if (raw.equalsIgnoreCase("true") || raw.equalsIgnoreCase("false")) return Boolean.parseBoolean(raw);
        try { return Integer.parseInt(raw); } catch (NumberFormatException ignored) {}
        try { return Double.parseDouble(raw); } catch (NumberFormatException ignored) {}
        return raw;
    }

    private List<String> filterPrefix(List<String> values, String prefix) {
        if (prefix == null || prefix.isEmpty()) return new ArrayList<>(values);
        String lower = prefix.toLowerCase();
        List<String> out = new ArrayList<>();
        for (String v : values) {
            if (v.toLowerCase().startsWith(lower)) out.add(v);
        }
        return out;
    }
}
