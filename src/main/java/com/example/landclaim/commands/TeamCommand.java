package com.example.landclaim.commands;

import com.example.landclaim.ClaimPlugin;
import com.example.landclaim.team.Team;
import com.example.landclaim.team.TeamManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class TeamCommand implements CommandExecutor, TabCompleter {

    private final ClaimPlugin plugin;
    private final TeamManager teamManager;

    public TeamCommand(ClaimPlugin plugin) {
        this.plugin = plugin;
        this.teamManager = plugin.getTeamManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return true;
        }
        if (args.length == 0) {
            player.sendMessage("§7Usage: /team <create|invite|join|leave|kick>");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "create" -> {
                if (args.length < 2) { player.sendMessage("§cUsage: /team create <name>"); return true; }
                try {
                    Team team = teamManager.createTeam(args[1], player.getUniqueId());
                    player.sendMessage("§aTeam '" + team.getName() + "' created. You are the leader.");
                } catch (IllegalStateException e) {
                    player.sendMessage("§cYou're already in a team.");
                }
            }
            case "invite" -> {
                Team team = teamManager.getTeamOf(player.getUniqueId());
                if (team == null || !team.isLeader(player.getUniqueId())) { player.sendMessage("§cOnly the team leader can invite."); return true; }
                if (args.length < 2) { player.sendMessage("§cUsage: /team invite <player>"); return true; }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) { player.sendMessage("§cPlayer not found."); return true; }
                if (team.getMembers().size() >= teamManager.getMaxTeamSize()) {
                    player.sendMessage("§cTeam is at the max size (" + teamManager.getMaxTeamSize() + ")."); return true;
                }
                teamManager.invite(team, target.getUniqueId());
                target.sendMessage("§eYou've been invited to join team '" + team.getName() + "'. /team join " + team.getName());
                player.sendMessage("§aInvited " + target.getName() + ".");
            }
            case "join" -> {
                if (args.length < 2) { player.sendMessage("§cUsage: /team join <name>"); return true; }
                Team team = teamManager.getTeamByName(args[1]);
                if (team == null) { player.sendMessage("§cNo such team."); return true; }
                if (teamManager.join(team, player.getUniqueId())) {
                    player.sendMessage("§aJoined team '" + team.getName() + "'.");
                } else {
                    player.sendMessage("§cYou weren't invited, or the team is full.");
                }
            }
            case "leave" -> {
                Team team = teamManager.getTeamOf(player.getUniqueId());
                if (team == null) { player.sendMessage("§cYou're not in a team."); return true; }
                teamManager.leave(team, player.getUniqueId());
                player.sendMessage("§eYou left the team.");
            }
            case "kick" -> {
                Team team = teamManager.getTeamOf(player.getUniqueId());
                if (team == null || !team.isLeader(player.getUniqueId())) { player.sendMessage("§cOnly the team leader can kick."); return true; }
                if (args.length < 2) { player.sendMessage("§cUsage: /team kick <player>"); return true; }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) { player.sendMessage("§cPlayer not found."); return true; }
                teamManager.kick(team, target.getUniqueId());
                player.sendMessage("§aKicked " + target.getName() + ".");
            }
            default -> player.sendMessage("§7Usage: /team <create|invite|join|leave|kick>");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return filterPrefix(Arrays.asList("create", "invite", "join", "leave", "kick"), args[0]);
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("invite") || args[0].equalsIgnoreCase("kick"))) {
            List<String> players = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) players.add(p.getName());
            return filterPrefix(players, args[1]);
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
