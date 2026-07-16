package com.example.landclaim.claim;

import com.example.landclaim.ClaimPlugin;
import com.example.landclaim.war.WarBehaviorMode;
import com.example.landclaim.war.WarManager;
import com.example.landclaim.war.WarSession;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.Action;

public class ProtectionListener implements Listener {

    private final ClaimPlugin plugin;
    private final ClaimManager claimManager;
    private final WarManager warManager;

    public ProtectionListener(ClaimPlugin plugin) {
        this.plugin = plugin;
        this.claimManager = plugin.getClaimManager();
        this.warManager = plugin.getWarManager();
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        var loc = event.getBlock().getLocation();
        Claim claim = claimManager.getClaimAt(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockZ());
        if (claim == null) return; // wilderness - no protection

        WarSession session = warManager.getSessionForClaim(claim.getId());
        if (session != null && session.getState().name().equals("ACTIVE")) {
            if (session.getBehaviorMode() == WarBehaviorMode.DISABLE_PROTECTION) {
                // war core check happens regardless of mode
                logForRollback(session, event.getBlock());
                if (event.getBlock().getType().name().equals(session.getWarCoreBlockType())) {
                    warManager.onWarCoreBroken(session);
                }
                return; // allowed
            }
            // TEMPORARY_TRUST mode: BUILD-level trust required to break
            if (claim.getTrust(player.getUniqueId()) == TrustLevel.BUILD) {
                logForRollback(session, event.getBlock());
                if (event.getBlock().getType().name().equals(session.getWarCoreBlockType())) {
                    warManager.onWarCoreBroken(session);
                }
                return;
            }
        }

        if (!hasAccess(claim, player, TrustLevel.BUILD)) {
            event.setCancelled(true);
            player.sendMessage("§cYou don't have build trust in this claim.");
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        var loc = event.getBlock().getLocation();
        Claim claim = claimManager.getClaimAt(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockZ());
        if (claim == null) return;

        WarSession session = warManager.getSessionForClaim(claim.getId());
        if (session != null && session.getState().name().equals("ACTIVE")) {
            if (session.getBehaviorMode() == WarBehaviorMode.DISABLE_PROTECTION) return;
            if (claim.getTrust(player.getUniqueId()) == TrustLevel.BUILD) return;
        }

        if (!hasAccess(claim, player, TrustLevel.BUILD)) {
            event.setCancelled(true);
            player.sendMessage("§cYou don't have build trust in this claim.");
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) return;
        Player player = event.getPlayer();
        var loc = event.getClickedBlock().getLocation();
        Claim claim = claimManager.getClaimAt(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockZ());
        if (claim == null) return;

        TrustLevel required = isContainer(event.getClickedBlock().getType().name()) ? TrustLevel.CONTAINER : TrustLevel.ACCESS;

        WarSession session = warManager.getSessionForClaim(claim.getId());
        if (session != null && session.getState().name().equals("ACTIVE")) {
            if (session.getBehaviorMode() == WarBehaviorMode.DISABLE_PROTECTION) return;
            if (claim.getTrust(player.getUniqueId()).ordinal() >= required.ordinal()) return;
        }

        if (!hasAccess(claim, player, required)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        Player killer = victim.getKiller();
        if (killer == null) return;

        for (WarSession session : warManager.getAllSessions().values()) {
            if (session.getState().name().equals("ACTIVE")) {
                warManager.onPlayerKilled(session, victim, killer);
            }
        }
    }

    private void logForRollback(WarSession session, org.bukkit.block.Block block) {
        String key = block.getWorld().getName() + "," + block.getX() + "," + block.getY() + "," + block.getZ();
        session.logBlockChange(key, block.getType().name());
    }

    private boolean isContainer(String materialName) {
        return materialName.contains("CHEST") || materialName.contains("BARREL")
                || materialName.contains("FURNACE") || materialName.contains("SHULKER")
                || materialName.contains("HOPPER") || materialName.contains("DISPENSER")
                || materialName.contains("DROPPER");
    }

    private boolean hasAccess(Claim claim, Player player, TrustLevel required) {
        if (player.hasPermission("landclaim.admin.bypass")) return true;
        if (player.getUniqueId().equals(claim.getOwnerPlayer())) return true;
        if (claim.isTeamOwned()) {
            var team = plugin.getTeamManager().getTeamById(claim.getOwnerTeam());
            if (team != null && team.isMember(player.getUniqueId())) return true;
        }
        return claim.getTrust(player.getUniqueId()).ordinal() >= required.ordinal();
    }
}
