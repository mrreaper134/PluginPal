package com.example.landclaim.commands;

import com.example.landclaim.ClaimPlugin;
import com.example.landclaim.claim.Claim;
import com.example.landclaim.claim.ClaimManager;
import com.example.landclaim.claim.TrustLevel;
import com.example.landclaim.config.ConfigManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * GriefPrevention-style two-corner claim flow:
 * - left click with the claim tool sets corner 1
 * - right click with the claim tool sets corner 2
 * - visualize the selection with glowstone/gold markers
 * - /claim create finalizes the claim
 */
public class ClaimCommand implements CommandExecutor, TabCompleter {

    private final ClaimPlugin plugin;
    private final ClaimManager claimManager;
    private final ConfigManager config;

    private final Map<UUID, Location> firstCorner = new HashMap<>();
    private final Map<UUID, Location> secondCorner = new HashMap<>();

    private final Map<UUID, PreviewState> previewStates = new HashMap<>();

    private record PreviewChange(Location location, Material originalType) {}

    private static class PreviewState {
        private final Set<PreviewChange> changes = new HashSet<>();
    }

    public ClaimCommand(ClaimPlugin plugin) {
        this.plugin = plugin;
        this.claimManager = plugin.getClaimManager();
        this.config = plugin.getConfigManager();
    }

    public void handleToolUse(Player player, Location clicked, boolean leftClick) {
        UUID uuid = player.getUniqueId();

        if (leftClick) {
            firstCorner.put(uuid, clicked.clone());
            player.sendMessage("§eCorner 1 set at §f" + format(clicked) + "§e.");
        } else {
            secondCorner.put(uuid, clicked.clone());
            player.sendMessage("§eCorner 2 set at §f" + format(clicked) + "§e.");
        }

        updatePreview(player);
    }

    public void setCorner(Player player, Location loc) {
        handleToolUse(player, loc, true);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage("Players only."); return true; }
        if (args.length == 0) { player.sendMessage("§7Usage: /claim <create|remove|trust|untrust|info|abandon|autofill>"); return true; }

        switch (args[0].toLowerCase()) {
            case "create" -> handleCreate(player);
            case "remove" -> handleRemove(player);
            case "trust" -> handleTrust(player, args, true);
            case "untrust" -> handleTrust(player, args, false);
            case "info" -> handleInfo(player);
            case "abandon" -> clearSelection(player.getUniqueId());
            case "autofill" -> handleAutofill(player);
            default -> player.sendMessage("§7Usage: /claim <create|remove|trust|untrust|info|abandon|autofill>");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return filterPrefix(List.of("create", "remove", "trust", "untrust", "info", "abandon", "autofill"), args[0]);
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("trust") || args[0].equalsIgnoreCase("untrust"))) {
            List<String> names = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) names.add(p.getName());
            return filterPrefix(names, args[1]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("trust")) {
            return filterPrefix(List.of("none", "access", "container", "build"), args[2]);
        }
        return Collections.emptyList();
    }

    private void handleAutofill(Player player) {
        player.sendMessage("§6LandClaim Autofill Helper");
        player.sendMessage("§e/claim create §7- finalize the current selection");
        player.sendMessage("§e/claim remove §7- remove the claim you're standing in");
        player.sendMessage("§e/claim trust <player> <none|access|container|build>");
        player.sendMessage("§e/claim untrust <player> <none|access|container|build>");
        player.sendMessage("§e/claim info §7- show claim info");
        player.sendMessage("§e/claim abandon §7- clear the current selection");
    }

    private void handleCreate(Player player) {
        UUID uuid = player.getUniqueId();
        Location first = firstCorner.get(uuid);
        Location second = secondCorner.get(uuid);

        if (first == null || second == null) {
            player.sendMessage("§cYou must set both corners first: left click for corner 1, right click for corner 2.");
            return;
        }
        if (!sameWorld(first, second)) {
            player.sendMessage("§cBoth corners must be in the same world.");
            return;
        }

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
        clearSelection(uuid);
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

    private void updatePreview(Player player) {
        UUID uuid = player.getUniqueId();
        Location first = firstCorner.get(uuid);
        Location second = secondCorner.get(uuid);
        if (first == null || second == null) return;
        if (!sameWorld(first, second)) return;

        showPreview(player, first, second);
    }

    private void showPreview(Player player, Location first, Location second) {
        clearPreview(player.getUniqueId());

        int minX = Math.min(first.getBlockX(), second.getBlockX());
        int maxX = Math.max(first.getBlockX(), second.getBlockX());
        int minZ = Math.min(first.getBlockZ(), second.getBlockZ());
        int maxZ = Math.max(first.getBlockZ(), second.getBlockZ());
        World world = first.getWorld();

        PreviewState state = new PreviewState();
        int y = first.getBlockY();

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                boolean border = x == minX || x == maxX || z == minZ || z == maxZ;
                if (!border && !(x == minX + 1 && z == minZ + 1)) continue;

                Location loc = new Location(world, x, y, z);
                Material original = loc.getBlock().getType();
                state.changes.add(new PreviewChange(loc, original));
                loc.getBlock().setType(border ? Material.GLOWSTONE : Material.GOLD_BLOCK, false);
            }
        }

        previewStates.put(player.getUniqueId(), state);
    }

    public void clearSelection(UUID uuid) {
        firstCorner.remove(uuid);
        secondCorner.remove(uuid);
        clearPreview(uuid);
    }

    private void clearPreview(UUID uuid) {
        PreviewState state = previewStates.remove(uuid);
        if (state == null) return;
        for (PreviewChange change : state.changes) {
            if (change.location().getWorld() == null) continue;
            change.location().getBlock().setType(change.originalType(), false);
        }
    }

    private boolean sameWorld(Location a, Location b) {
        return a != null && b != null && a.getWorld() != null && b.getWorld() != null && a.getWorld().equals(b.getWorld());
    }

    private String format(Location loc) {
        return loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ();
    }

    private TrustLevel parseLevel(String s) {
        try { return TrustLevel.valueOf(s.toUpperCase()); } catch (IllegalArgumentException e) { return null; }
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
