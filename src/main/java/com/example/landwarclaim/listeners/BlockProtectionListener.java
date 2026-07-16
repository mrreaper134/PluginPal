package com.example.landwarclaim.listeners;

import com.example.landwarclaim.LandWarClaim;
import com.example.landwarclaim.models.Claim;
import com.example.landwarclaim.models.Team;
import com.example.landwarclaim.models.WarSession;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;

import java.util.UUID;

public class BlockProtectionListener implements Listener {

    private final LandWarClaim plugin;

    public BlockProtectionListener(LandWarClaim plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Location loc = event.getBlock().getLocation();
        Claim claim = plugin.getClaimManager().getClaimAt(loc);
        if (claim == null) return; 

        // Active session bypass evaluation
        WarSession session = plugin.getWarManager().getSessionForLocation(loc);
        if (session != null) {
            if (event.getBlock().getType() == plugin.getConfigManager().getWarCoreBlockType()) {
                // Attacker wins via objective break check
                UUID playerID = player.getUniqueId();
                Team team = plugin.getTeamManager().getPlayerTeam(playerID);
                UUID computedAttacker = (team != null) ? UUID.nameUUIDFromBytes(team.getName().getBytes()) : playerID;
                
                if (computedAttacker.equals(session.getAttackerId())) {
                    plugin.getServer().broadcastMessage(ChatColor.RED + "[WAR] ATTACKERS CRUSHED THE ENEMY CORE BLOCK! Attackers are victorious!");
                    plugin.getWarManager().getActiveWars().remove(session.getDefenderId());
                    plugin.getWarManager().getActiveWars().remove(session.getAttackerId());
                    event.setCancelled(false);
                    return;
                }
            }

            if (plugin.getConfigManager().getWarBehaviorMode().equalsIgnoreCase("DISABLE_PROTECTION")) {
                return;
            }
            
            if (plugin.getConfigManager().getWarBehaviorMode().equalsIgnoreCase("TEMPORARY_TRUST") && 
                plugin.getConfigManager().getTemporaryTrustLevel().equalsIgnoreCase("BUILD")) {
                return;
            }
        }

        // Default claiming protection evaluation
        UUID playerID = player.getUniqueId();
        Team team = plugin.getTeamManager().getPlayerTeam(playerID);
        UUID parsedOwner = team != null ? UUID.nameUUIDFromBytes(team.getName().getBytes()) : playerID;

        if (!claim.getOwnerId().equals(parsedOwner)) {
            event.setCancelled(true);
            player.sendMessage(ChatColor.RED + "Territory belongs to another clan or individual. Interaction forbidden.");
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        Location loc = event.getBlock().getLocation();
        Claim claim = plugin.getClaimManager().getClaimAt(loc);
        if (claim == null) return;

        WarSession session = plugin.getWarManager().getSessionForLocation(loc);
        if (session != null) {
            if (plugin.getConfigManager().getWarBehaviorMode().equalsIgnoreCase("DISABLE_PROTECTION")) {
                return;
            }
        }

        UUID playerID = player.getUniqueId();
        Team team = plugin.getTeamManager().getPlayerTeam(playerID);
        UUID parsedOwner = team != null ? UUID.nameUUIDFromBytes(team.getName().getBytes()) : playerID;

        if (!claim.getOwnerId().equals(parsedOwner)) {
            event.setCancelled(true);
            player.sendMessage(ChatColor.RED + "Protected land limits. Building blocked.");
        }
    }
}