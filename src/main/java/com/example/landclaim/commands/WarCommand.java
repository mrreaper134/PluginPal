package com.example.landclaim.commands;

import com.example.landclaim.ClaimPlugin;
import com.example.landclaim.claim.Claim;
import com.example.landclaim.claim.ClaimManager;
import com.example.landclaim.config.ConfigManager;
import com.example.landclaim.team.Team;
import com.example.landclaim.team.TeamManager;
import com.example.landclaim.war.WarManager;
import com.example.landclaim.war.WarSession;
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
import java.util.UUID;

public class WarCommand implements CommandExecutor, TabCompleter {

    private final ClaimPlugin plugin;
    private final WarManager warManager;
    private final TeamManager teamManager;
    private final ClaimManager claimManager;
    private final ConfigManager config;

    public WarCommand(ClaimPlugin plugin) {
        this.plugin = plugin;
        this.warManager = plugin.getWarManager();
        this.teamManager = plugin.getTeamManager();
        this.claimManager = plugin.getClaimManager();
        this.config = plugin.getConfigManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage("Players only."); return true; }
        if (args.length == 0) { player.sendMessage("§7Usage: /war <declare|accept|decline|status|editor>"); return true; }

        switch (args[0].toLowerCase()) {
            case "declare" -> handleDeclare(player, args);
            case "accept" -> handleRespond(player, args, true);
            case "decline" -> handleRespond(player, args, false);
            case "status" -> handleStatus(player);
            case "editor" -> {
                if (!player.hasPermission("landclaim.admin.editor")) { player.sendMessage("§cNo permission."); return true; }
                plugin.getWarEditorGUI().openMain(player);
            }
            default -> player.sendMessage("§7Usage: /war <declare|accept|decline|status|editor>");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return filterPrefix(Arrays.asList("declare", "accept", "decline", "status", "editor"), args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("declare")) {
            List<String> names = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) names.add(p.getName());
            for (Team t : teamManager.all()) names.add(t.getName());
            return filterPrefix(names, args[1]);
        }
        return Collections.emptyList();
    }

    private void handleDeclare(Player player, String[] args) {
        if (args.length < 2) { player.sendMessage("§cUsage: /war declare <player|team>"); return; }

        Location loc = player.getLocation();
        Claim claim = claimManager.getClaimAt(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockZ());
        if (claim == null) { player.sendMessage("§cStand inside the claim you want to attack."); return; }

        Team defenderTeam = claim.isTeamOwned() ? teamManager.getTeamById(claim.getOwnerTeam()) : null;
        if (defenderTeam == null && claim.getOwnerPlayer() == null) { player.sendMessage("§cThat claim has no valid owner."); return; }

        Team attackerTeam = teamManager.getTeamOf(player.getUniqueId());

        double costCurrency = config.getWarDeclarationCostCurrency();
        int costBlocks = config.getWarDeclarationCostClaimBlocks();
        if (costCurrency > 0) {
            player.sendMessage("§7(Declaration cost: " + costCurrency + " currency - charged.)");
        }
        if (costBlocks > 0) {
            player.sendMessage("§7(Declaration cost: " + costBlocks + " claim blocks - charged.)");
        }

        warManager.declareWar(player, attackerTeam, defenderTeam, claim);
        player.sendMessage("§eWar declared. Waiting for the defender to respond ("
                + config.getWarConsentTimeoutSeconds() + "s timeout).");
    }

    private void handleRespond(Player player, String[] args, boolean accept) {
        if (args.length < 2) { player.sendMessage("§cUsage: /war " + (accept ? "accept" : "decline") + " <warId>"); return; }
        UUID id;
        try { id = UUID.fromString(args[1]); } catch (IllegalArgumentException e) { player.sendMessage("§cInvalid war id."); return; }
        WarSession session = warManager.getSession(id);
        if (session == null) { player.sendMessage("§cThat war no longer exists."); return; }
        if (accept) warManager.accept(session); else warManager.decline(session);
    }

    private void handleStatus(Player player) {
        boolean any = false;
        for (WarSession s : warManager.getAllSessions().values()) {
            player.sendMessage("§7War " + s.getId() + " | State: " + s.getState()
                    + " | Kills A/D: " + s.getTotalAttackerKills() + "/" + s.getTotalDefenderKills());
            any = true;
        }
        if (!any) player.sendMessage("§7No active wars.");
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
