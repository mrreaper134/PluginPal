package com.example.landwarclaim.commands;

import com.example.landwarclaim.LandWarClaim;
import com.example.landwarclaim.models.Team;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TeamCommand implements CommandExecutor {

    private final LandWarClaim plugin;

    public TeamCommand(LandWarClaim plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can run team commands.");
            return true;
        }

        if (command.getName().equalsIgnoreCase("teamadmin")) {
            if (args.length >= 2 && args[0].equalsIgnoreCase("maxsize")) {
                int value = Integer.parseInt(args[1]);
                plugin.getConfigManager().setTeamMaxSize(value);
                player.sendMessage(ChatColor.GREEN + "Dynamic Team max capacity scaled to: " + value);
                return true;
            }
            if (args.length >= 2 && args[0].equalsIgnoreCase("friendlyfire")) {
                boolean value = Boolean.parseBoolean(args[1]);
                plugin.getConfigManager().setTeamFriendlyFire(value);
                player.sendMessage(ChatColor.GREEN + "Friendly fire setting modified dynamically.");
                return true;
            }
            return false;
        }

        if (args.length < 1) {
            player.sendMessage(ChatColor.RED + "Usage: /team <create|invite|join|leave|kick>");
            return true;
        }

        String sub = args[0].toLowerCase();

        switch (sub) {
            case "create":
                if (args.length < 2) {
                    player.sendMessage(ChatColor.RED + "/team create <name>");
                    return true;
                }
                Team created = plugin.getTeamManager().createTeam(args[1], player.getUniqueId());
                if (created != null) {
                    player.sendMessage(ChatColor.GREEN + "Team " + created.getName() + " successfully deployed!");
                } else {
                    player.sendMessage(ChatColor.RED + "Error: Unique constraint violated or you have a team.");
                }
                break;
            case "invite":
                if (args.length < 2) {
                    player.sendMessage(ChatColor.RED + "/team invite <player>");
                    return true;
                }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    player.sendMessage(ChatColor.RED + "Player not online.");
                    return true;
                }
                Team team = plugin.getTeamManager().getPlayerTeam(player.getUniqueId());
                if (team == null || !team.getLeader().equals(player.getUniqueId())) {
                    player.sendMessage(ChatColor.RED + "Only team leaders can invite!");
                    return true;
                }
                plugin.getTeamManager().invitePlayer(target.getUniqueId(), team.getName());
                player.sendMessage(ChatColor.GREEN + "Invitation sent!");
                target.sendMessage(ChatColor.GOLD + "You've been invited to join team: " + team.getName() + ". Use `/team join " + team.getName() + "` to accept!");
                break;
            case "join":
                if (args.length < 2) {
                    player.sendMessage(ChatColor.RED + "/team join <name>");
                    return true;
                }
                String inv = plugin.getTeamManager().getPendingInvite(player.getUniqueId());
                if (inv == null || !inv.equalsIgnoreCase(args[1])) {
                    player.sendMessage(ChatColor.RED + "No pending invites for this team.");
                    return true;
                }
                if (plugin.getTeamManager().joinTeam(player.getUniqueId(), args[1])) {
                    player.sendMessage(ChatColor.GREEN + "Welcome to team " + args[1] + "!");
                } else {
                    player.sendMessage(ChatColor.RED + "Could not join (Team full or does not exist).");
                }
                break;
            case "leave":
                plugin.getTeamManager().leaveTeam(player.getUniqueId());
                player.sendMessage(ChatColor.RED + "Left/Disbanded team.");
                break;
            default:
                player.sendMessage(ChatColor.RED + "Invalid subcommand.");
        }
        return true;
    }
}