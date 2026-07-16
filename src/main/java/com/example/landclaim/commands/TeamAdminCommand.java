package com.example.landclaim.commands;

import com.example.landclaim.ClaimPlugin;
import com.example.landclaim.config.ConfigManager;
import com.example.landclaim.team.Team;
import com.example.landclaim.team.TeamManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class TeamAdminCommand implements CommandExecutor {

    private final ConfigManager config;
    private final TeamManager teamManager;

    public TeamAdminCommand(ClaimPlugin plugin) {
        this.config = plugin.getConfigManager();
        this.teamManager = plugin.getTeamManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("landclaim.admin.team")) {
            sender.sendMessage("§cNo permission.");
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage("§7Usage: /teamadmin <maxsize|friendlyfire|rename>");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "maxsize" -> {
                if (args.length < 2) { sender.sendMessage("§cUsage: /teamadmin maxsize <value>"); return true; }
                try {
                    int val = Integer.parseInt(args[1]);
                    config.set("teams.max-size", val); // same call path the GUI uses - stays in sync
                    sender.sendMessage("§aTeam max size set to " + val + ".");
                } catch (NumberFormatException e) {
                    sender.sendMessage("§cNot a number.");
                }
            }
            case "friendlyfire" -> {
                if (args.length < 2) { sender.sendMessage("§cUsage: /teamadmin friendlyfire <true/false>"); return true; }
                boolean val = Boolean.parseBoolean(args[1]);
                config.set("teams.friendly-fire", val);
                sender.sendMessage("§aTeam friendly fire set to " + val + ".");
            }
            case "rename" -> {
                if (args.length < 3) { sender.sendMessage("§cUsage: /teamadmin rename <team> <newname>"); return true; }
                Team team = teamManager.getTeamByName(args[1]);
                if (team == null) { sender.sendMessage("§cNo such team."); return true; }
                teamManager.rename(team, args[2]);
                sender.sendMessage("§aRenamed to '" + args[2] + "'.");
            }
            default -> sender.sendMessage("§7Usage: /teamadmin <maxsize|friendlyfire|rename>");
        }
        return true;
    }
}
