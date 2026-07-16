package com.example.landwarclaim.commands;

import com.example.landwarclaim.LandWarClaim;
import com.example.landwarclaim.models.Claim;
import com.example.landwarclaim.models.Team;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

public class ClaimCommand implements CommandExecutor {

    private final LandWarClaim plugin;

    public ClaimCommand(LandWarClaim plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can interact.");
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("create")) {
            Location loc1 = player.getLocation().clone().add(-15, 0, -15);
            Location loc2 = player.getLocation().clone().add(15, 0, 15);
            String id = UUID.randomUUID().toString().substring(0, 8);

            Team team = plugin.getTeamManager().getPlayerTeam(player.getUniqueId());
            UUID owner = team != null ? UUID.nameUUIDFromBytes(team.getName().getBytes()) : player.getUniqueId();
            boolean isTeam = team != null;

            boolean success = plugin.getClaimManager().createClaim(id, loc1, loc2, owner, isTeam);
            if (success) {
                player.sendMessage(ChatColor.GREEN + "Claim created successfully around current location (30x30).");
                if (isTeam) {
                    player.sendMessage(ChatColor.YELLOW + "Claim ownership attributed to Team: " + team.getName());
                }
            } else {
                player.sendMessage(ChatColor.RED + "Failed to create claim! Space overlapping exists with another territory.");
            }
            return true;
        }

        Claim current = plugin.getClaimManager().getClaimAt(player.getLocation());
        if (current == null) {
            player.sendMessage(ChatColor.YELLOW + "You are not standing inside any claimed territory.");
        } else {
            player.sendMessage(ChatColor.GOLD + "Claim ID: " + current.getId() + " | Owner: " + current.getOwnerId() + " | Team Claim: " + current.isTeamOwned());
        }

        return true;
    }
}