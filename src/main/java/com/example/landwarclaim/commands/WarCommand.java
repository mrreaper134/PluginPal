package com.example.landwarclaim.commands;

import com.example.landwarclaim.LandWarClaim;
import com.example.landwarclaim.gui.WarEditorGUI;
import com.example.landwarclaim.models.Claim;
import com.example.landwarclaim.models.Team;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

public class WarCommand implements CommandExecutor {

    private final LandWarClaim plugin;
    private final WarEditorGUI editorGui;

    public WarCommand(LandWarClaim plugin) {
        this.plugin = plugin;
        this.editorGui = new WarEditorGUI(plugin);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Command executor must be a player.");
            return true;
        }

        if (command.getName().equalsIgnoreCase("waradmin")) {
            if (!player.hasPermission("landclaim.admin.commands")) {
                player.sendMessage(ChatColor.RED + "Insufficient permissions.");
                return true;
            }
            if (args.length >= 2 && args[0].equalsIgnoreCase("set")) {
                String key = args[1].toLowerCase();
                if (args.length >= 3) {
                    String val = args[2];
                    switch (key) {
                        case "kills":
                            plugin.getConfigManager().setKillsRequiredToWin(Integer.parseInt(val));
                            break;
                        case "cost":
                            plugin.getConfigManager().setWarDeclarationCost(Double.parseDouble(val));
                            break;
                        case "mode":
                            plugin.getConfigManager().setWarBehaviorMode(val.toUpperCase());
                            break;
                        default:
                            player.sendMessage(ChatColor.RED + "Key not natively mapped. Use GUI!");
                            return true;
                    }
                    player.sendMessage(ChatColor.GREEN + "Option " + key + " dynamically calibrated!");
                }
            }
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("editor")) {
            if (!player.hasPermission("landclaim.admin.editor")) {
                player.sendMessage(ChatColor.RED + "No permission to access live variables.");
                return true;
            }
            editorGui.open(player);
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("declare")) {
            Claim claim = plugin.getClaimManager().getClaimAt(player.getLocation());
            if (claim == null) {
                player.sendMessage(ChatColor.RED + "You must stand inside a claim to declare war on it!");
                return true;
            }
            UUID offender = claim.getOwnerId();
            if (offender.equals(player.getUniqueId())) {
                player.sendMessage(ChatColor.RED + "You cannot go to war against yourself.");
                return true;
            }
            plugin.getWarManager().declareWar(player.getUniqueId(), offender);
            player.sendMessage(ChatColor.GREEN + "War declared! Invitation dispatched. Waiting for defender approval...");
            
            Player defendingPlayer = Bukkit.getPlayer(offender);
            if (defendingPlayer != null) {
                defendingPlayer.sendMessage(ChatColor.GOLD + player.getName() + " declared WAR. Run `/war accept` to battle!");
            }
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("accept")) {
            Claim claim = plugin.getClaimManager().getClaimAt(player.getLocation());
            if (claim == null) {
                player.sendMessage(ChatColor.RED + "Stand in your claim to accept outstanding wars!");
                return true;
            }
            UUID inviter = null;
            for (UUID att : plugin.getWarManager().getPendingDeclarations().keySet()) {
                if (plugin.getWarManager().getPendingDeclarations().get(att).equals(claim.getOwnerId())) {
                    inviter = att;
                    break;
                }
            }
            if (inviter != null) {
                plugin.getWarManager().acceptWar(claim.getOwnerId(), inviter, claim);
                player.sendMessage(ChatColor.GREEN + "War accepted! Safe protection settings altered.");
            } else {
                player.sendMessage(ChatColor.RED + "No war proposals pending for this territory.");
            }
            return true;
        }

        player.sendMessage(ChatColor.YELLOW + "/war <declare|accept|decline|editor>");
        return true;
    }
}