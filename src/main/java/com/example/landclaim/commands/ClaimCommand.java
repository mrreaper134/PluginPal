package com.example.landclaim.commands;

import com.example.landclaim.ClaimPlugin;
import com.example.landclaim.claim.Claim;
import com.example.landclaim.claim.ClaimManager;
import com.example.landclaim.claim.TrustLevel;
import com.example.landclaim.config.ConfigManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.UUID;

/**
 * Simplified two-corner claim flow: right-click one corner, then the other, both with the
 * configurable claim tool (config.claims.tool-material), then /claim create.
 */
public class ClaimCommand implements CommandExecutor, TabCompleter {

    private final ClaimPlugin plugin;
    private final ClaimManager claimManager;
    private final ConfigManager config;
    private final Map<UUID, Location> firstCorner = new HashMap<>();

    public ClaimCommand(ClaimPlugin plugin) {
        this.plugin = plugin;
        this.claimManager = plugin.getClaimManager();
        this.config = plugin.getConfigManager();
    }

    public void handleToolUse(Player player, Location loc, boolean leftClick) {
        firstCorner.put(player.getUniqueId(), loc);
        player.sendMessage("§eCorner set. Use the claim tool on the other corner, then /claim create.");
    }

    public void setCorner(Player player, Location loc) {
        handleToolUse(player, loc, false);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage("Players only."); return true; }
        if (args.length == 0) { player.sendMessage("§7Usage: /claim <create|remove|trust|untrust|info>"); return true; }

        switch (args[0].toLowerCase()) {
            case "create" -> handleCreate(player);
            case "remove" -> handleRemove(player);
            case "trust" -> handleTrust(player, args, true);
            case "untrust" -> handleTrust(player, args, false);
            case "info" -> handleInfo(player);
            default -> player.sendMessage("§7Usage: /claim <create|remove|trust|untrust|info>");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return filterPrefix(Arrays.asList("create", "remove", "trust", "untrust", "info"), args[0]);
        }
        if (args.length == 3 && (args[0].equalsIgnoreCase("trust") || args[0].equalsIgnoreCase("untrust"))) {
            return filterPrefix(Arrays.asList("none", "access", "container", "build"), args[2]);
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("trust") || args[0].equalsIgnoreCase("untrust"))) {
            List<String> players = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) players.add(p.getName());
            return filterPrefix(players, args[1]);
        }
        return Collections.emptyList();
    }

    private void handleCreate(Player player) {
        Location first = firstCorner.remove(player.getUniqueId());
        if (first == null) {
            player.sendMessage("§cSet a first corner by right-clicking with the claim tool first.");
            return;
        }
        Location second = player.getLocation();
        int minX = Math.min(first.getBlockX(), second.getBlockX());
        int maxX = Math.max(first.getBlockX(), second.getBlockX());
        int minZ = Math.min(first.getBlockZ(), second.getBlockZ());
        int maxZ = Math.max(first.getBlockZ(), second.getBlockZ());

        int width = maxX - minX + 1, depth = maxZ - minZ + 1;
        long area = (long) width * depth;

        if (width < config.getMinClaimDimension() || depth < config.getMinClaimDimension()) {
            player.sendMessage("§cClaim is too narrow (min dimension " + config.getMinClaimDimension() + ").");
            return;
        }
        if (area < config.getMinClaimSize() || area > config.getMaxClaimSize()) {
            player.sendMessage("§cClaim area must be between " + config.getMinClaimSize() + " and " + config.getMaxClaimSize() + " blocks^2.");
            return;
        }
        if (claimManager.overlapsExisting(first.getWorld().getName(), minX, minZ, maxX, maxZ)) {
            player.sendMessage("§cThat area overlaps an existing claim.");
            return;
        }

        Claim claim = claimManager.createClaim(first.getWorld().getName(), minX, minZ, maxX, maxZ, player.getUniqueId(), null);
        player.sendMessage("§aClaim #" + claim.getId() + " created (" + area + " blocks^2).");
    }

    private void handleRemove(Player player) {
        Location loc = player.getLocation();
        Claim claim = claimManager.getClaimAt(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockZ());
        if (claim == null) { player.sendMessage("§cYou're not standing in a claim."); return; }
        if (!player.getUniqueId().equals(claim.getOwnerPlayer()) && !player.hasPermission("landclaim.admin.bypass")) {
            player.sendMessage("§cYou don't own this claim."); return;
        }
        claimManager.deleteClaim(claim);
        player.sendMessage("§aClaim removed.");
    }

    private void handleTrust(Player player, String[] args, boolean granting) {
        if (args.length < 3) { player.sendMessage("§cUsage: /claim " + args[0] + " <player> <none|access|container|build>"); return; }
        Location loc = player.getLocation();
        Claim claim = claimManager.getClaimAt(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockZ());
        if (claim == null) { player.sendMessage("§cYou're not standing in a claim."); return; }
        if (!player.getUniqueId().equals(claim.getOwnerPlayer())) { player.sendMessage("§cYou don't own this claim."); return; }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) { player.sendMessage("§cPlayer not found."); return; }

        TrustLevel level = granting ? parseLevel(args[2]) : TrustLevel.NONE;
        if (level == null) { player.sendMessage("§cLevel must be none, access, container, or build."); return; }

        claim.setTrust(target.getUniqueId(), level);
        claimManager.saveTrust(claim);
        player.sendMessage("§aSet " + target.getName() + "'s trust to " + level + ".");
    }

    private void handleInfo(Player player) {
        Location loc = player.getLocation();
        Claim claim = claimManager.getClaimAt(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockZ());
        if (claim == null) { player.sendMessage("§7Not standing in a claim."); return; }
        player.sendMessage("§7Claim #" + claim.getId() + " | Area: " + claim.area()
                + " | Owner: " + (claim.isTeamOwned() ? "Team " + claim.getOwnerTeam() : claim.getOwnerPlayer()));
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

    private TrustLevel parseLevel(String s) {
        try { return TrustLevel.valueOf(s.toUpperCase()); } catch (IllegalArgumentException e) { return null; }
    }
}
