package com.example.landwarclaim.listeners;

import com.example.landwarclaim.LandWarClaim;
import com.example.landwarclaim.models.Team;
import com.example.landwarclaim.models.WarSession;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.util.UUID;

public class PlayerControlListener implements Listener {

    private final LandWarClaim plugin;

    public PlayerControlListener(LandWarClaim plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onFriendlyFire(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player attacker && event.getEntity() instanceof Player defender) {
            Team attackerTeam = plugin.getTeamManager().getPlayerTeam(attacker.getUniqueId());
            Team defenderTeam = plugin.getTeamManager().getPlayerTeam(defender.getUniqueId());

            if (attackerTeam != null && defenderTeam != null && attackerTeam.getName().equals(defenderTeam.getName())) {
                if (!plugin.getConfigManager().isTeamFriendlyFire()) {
                    event.setCancelled(true);
                    attacker.sendMessage(ChatColor.RED + "Friendly Fire is active on your host team! Safe Mode prevents internal injury.");
                }
            }
        }
    }

    @EventHandler
    public void onCombatDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null) return;

        // Evaluates both killers in team maps of active wars
        WarSession killerSession = plugin.getWarManager().getActiveWars().get(killer.getUniqueId());
        WarSession victimSession = plugin.getWarManager().getActiveWars().get(victim.getUniqueId());

        if (killerSession != null && victimSession != null && killerSession.equals(victimSession)) {
            UUID killerId = killer.getUniqueId();
            Team killerTeam = plugin.getTeamManager().getPlayerTeam(killerId);
            UUID computedKiller = (killerTeam != null) ? UUID.nameUUIDFromBytes(killerTeam.getName().getBytes()) : killerId;

            if (computedKiller.equals(killerSession.getAttackerId())) {
                killerSession.incrementAttackerKills();
                plugin.getServer().broadcastMessage(ChatColor.DARK_RED + "[WAR] Attacking forces scored a kill! ( " + killerSession.getAttackerKills() + " / " + plugin.getConfigManager().getKillsRequiredToWin() + " ) ");
                if (killerSession.getAttackerKills() >= plugin.getConfigManager().getKillsRequiredToWin()) {
                    plugin.getServer().broadcastMessage(ChatColor.GOLD + "[WAR] ATTACKERS REACHED KILLS TARGET AND WON THE CONFLICT!");
                    plugin.getWarManager().getActiveWars().remove(killerSession.getDefenderId());
                    plugin.getWarManager().getActiveWars().remove(killerSession.getAttackerId());
                }
            } else {
                killerSession.incrementDefenderKills();
                plugin.getServer().broadcastMessage(ChatColor.BLUE + "[WAR] Defending lines scored a kill! ( " + killerSession.getDefenderKills() + " / " + plugin.getConfigManager().getKillsRequiredToWin() + " ) ");
                if (killerSession.getDefenderKills() >= plugin.getConfigManager().getKillsRequiredToWin()) {
                    plugin.getServer().broadcastMessage(ChatColor.GREEN + "[WAR] DEFENDERS SECURED VICTORY VIA THRESHOLD EXTREME!");
                    plugin.getWarManager().getActiveWars().remove(killerSession.getDefenderId());
                    plugin.getWarManager().getActiveWars().remove(killerSession.getAttackerId());
                }
            }
        }
    }
}