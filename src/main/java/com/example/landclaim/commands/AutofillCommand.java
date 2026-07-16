package com.example.landclaim.commands;

import com.example.landclaim.ClaimPlugin;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Chat helper command that prints the plugin's command trees and common usage hints.
 * This complements normal tab-completion instead of replacing it.
 */
public class AutofillCommand implements CommandExecutor, TabCompleter {

    private final ClaimPlugin plugin;

    public AutofillCommand(ClaimPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        sender.sendMessage("§6LandClaim Autofill Helper");
        sender.sendMessage("§7Use tab-complete while typing commands for the best experience.");
        sender.sendMessage("§e/claim §7create | remove | trust | untrust | info | abandon");
        sender.sendMessage("§e/team §7create | invite | join | leave | kick");
        sender.sendMessage("§e/teamadmin §7maxsize | friendlyfire | rename");
        sender.sendMessage("§e/war §7declare | accept | decline | status | editor");
        sender.sendMessage("§e/waradmin §7set | reload");
        sender.sendMessage("§7Examples:");
        sender.sendMessage("§f/claim trust <player> build");
        sender.sendMessage("§f/war declare <player>");
        sender.sendMessage("§f/waradmin set war.prepare-duration-minutes 15");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length <= 1) {
            return filterPrefix(Arrays.asList("help", "claim", "team", "teamadmin", "war", "waradmin"), args.length == 0 ? "" : args[0]);
        }
        return Collections.emptyList();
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
