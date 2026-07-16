package com.example.landwarclaim.managers;

import com.example.landwarclaim.LandWarClaim;
import com.example.landwarclaim.models.Claim;
import com.example.landwarclaim.models.WarSession;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class WarManager {
    private final LandWarClaim plugin;
    private final Map<UUID, WarSession> activeWars = new HashMap<>(); // Defender to Session
    private final Map<UUID, UUID> pendingDeclarations = new HashMap<>(); // Attacker -> Defender

    public WarManager(LandWarClaim plugin) {
        this.plugin = plugin;
    }

    public void declareWar(UUID attacker, UUID defender) {
        pendingDeclarations.put(attacker, defender);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (pendingDeclarations.containsKey(attacker)) {
                pendingDeclarations.remove(attacker);
                plugin.getLogger().info("War invitation from " + attacker + " expired.");
            }
        }, plugin.getConfigManager().getWarConsentTimeoutSeconds() * 20L);
    }

    public void acceptWar(UUID defender, UUID attacker, Claim contestedClaim) {
        if (!pendingDeclarations.containsKey(attacker)) return;
        pendingDeclarations.remove(attacker);

        WarSession session = new WarSession(attacker, defender, contestedClaim.isTeamOwned(), contestedClaim);
        session.setStateTimer(System.currentTimeMillis() + (plugin.getConfigManager().getWarPrepareDurationSeconds() * 1000L));
        activeWars.put(defender, session);
        activeWars.put(attacker, session);

        Bukkit.broadcastMessage(ChatColor.RED + "[WAR] Preparation phase begun between Contenders!");
    }

    public Map<UUID, WarSession> getActiveWars() { return activeWars; }
    public Map<UUID, UUID> getPendingDeclarations() { return pendingDeclarations; }

    public WarSession getSessionForLocation(Location loc) {
        Claim claim = plugin.getClaimManager().getClaimAt(loc);
        if (claim == null) return null;
        return activeWars.get(claim.getOwnerId());
    }
}