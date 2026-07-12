package com.customboss.listeners;

import com.customboss.CustomBossPlugin;
import com.customboss.boss.BossData;
import com.customboss.boss.LootEntry;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.Map;
import java.util.Random;
import java.util.UUID;

public class BossCombatListener implements Listener {

    private final CustomBossPlugin plugin;
    private final Random random = new Random();

    public BossCombatListener(CustomBossPlugin plugin) {
        this.plugin = plugin;
    }

    /** Tags projectiles fired by boss entities so we can force their damage too. */
    @EventHandler
    public void onProjectileLaunch(ProjectileLaunchEvent e) {
        if (!(e.getEntity().getShooter() instanceof LivingEntity shooter)) return;
        if (!plugin.getActiveBossTracker().isTrackedBoss(shooter.getUniqueId())) return;
        e.getEntity().getPersistentDataContainer().set(
                plugin.getBossManager().bossIdKey, PersistentDataType.STRING, shooter.getUniqueId().toString());
    }

    /** Forces boss-dealt damage (melee or projectile) to use the configured damage value. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onBossDeals(EntityDamageByEntityEvent e) {
        Entity damager = e.getDamager();
        UUID shooterUUID = null;

        if (damager instanceof LivingEntity && plugin.getActiveBossTracker().isTrackedBoss(damager.getUniqueId())) {
            shooterUUID = damager.getUniqueId();
        } else if (damager instanceof Projectile proj) {
            String tag = proj.getPersistentDataContainer().get(plugin.getBossManager().bossIdKey, PersistentDataType.STRING);
            if (tag != null) {
                try {
                    UUID possible = UUID.fromString(tag);
                    if (plugin.getActiveBossTracker().isTrackedBoss(possible)) shooterUUID = possible;
                } catch (IllegalArgumentException ignored) { }
            }
        }

        if (shooterUUID == null) return;
        String bossId = plugin.getActiveBossTracker().getBossId(shooterUUID);
        BossData data = plugin.getBossManager().getBoss(bossId);
        if (data != null) {
            e.setDamage(data.getDamage());
        }
    }

    /** Records how much damage each player deals to a tracked boss. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onBossTakesDamage(EntityDamageByEntityEvent e) {
        if (e.isCancelled()) return;
        if (!plugin.getActiveBossTracker().isTrackedBoss(e.getEntity().getUniqueId())) return;

        Player attacker = resolvePlayer(e.getDamager());
        if (attacker == null) return;

        plugin.getActiveBossTracker().addDamage(e.getEntity().getUniqueId(), attacker.getUniqueId(), e.getFinalDamage());
        
        if (e.getEntity() instanceof LivingEntity livingEntity) {
            plugin.getBossBarManager().updateBossBar(
                livingEntity.getUniqueId(), 
                livingEntity.getHealth() - e.getFinalDamage(), 
                livingEntity.getMaxHealth()
            );
        }
    }

    private Player resolvePlayer(Entity damager) {
        if (damager instanceof Player p) return p;
        if (damager instanceof Projectile proj && proj.getShooter() instanceof Player p) return p;
        return null;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBossDeath(EntityDeathEvent e) {
        UUID entityUUID = e.getEntity().getUniqueId();
        if (!plugin.getActiveBossTracker().isTrackedBoss(entityUUID)) return;

        String bossId = plugin.getActiveBossTracker().getBossId(entityUUID);
        BossData data = plugin.getBossManager().getBoss(bossId);
        if (data == null) {
            plugin.getActiveBossTracker().unregister(entityUUID);
            return;
        }

        Map<UUID, Double> damageMap = plugin.getActiveBossTracker().getDamageMap(entityUUID);
        double totalDamage = damageMap.values().stream().mapToDouble(Double::doubleValue).sum();

        // Economy payout proportional to damage contribution
        if (plugin.getConfig().getBoolean("economy.enabled", true)
                && plugin.getEconomyHook().isEnabled()
                && data.getEconomyReward() > 0
                && totalDamage > 0) {
            for (Map.Entry<UUID, Double> entry : damageMap.entrySet()) {
                double share = entry.getValue() / totalDamage;
                double reward = data.getEconomyReward() * share;
                OfflinePlayer op = Bukkit.getOfflinePlayer(entry.getKey());
                if (plugin.getEconomyHook().deposit(op, reward)) {
                    Player online = Bukkit.getPlayer(entry.getKey());
                    if (online != null) {
                        online.sendMessage(plugin.msg("&aYou earned &6" + plugin.getEconomyHook().format(reward)
                                + " &afor dealing " + String.format("%.1f", share * 100) + "% damage to "
                                + ChatColor.translateAlternateColorCodes('&', data.getDisplayName()) + "&a!"));
                    }
                }
            }
        }

        // Custom loot table
        e.getDrops().clear();
        e.setDroppedExp(0);
        for (LootEntry entry : data.getLootTable()) {
            if (random.nextDouble() * 100.0 <= entry.getChance()) {
                e.getDrops().add(entry.getItem().clone());
            }
        }

        if (plugin.getConfig().getBoolean("broadcast.on-death", true)) {
            String killerName = damageMap.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(en -> {
                        OfflinePlayer op = Bukkit.getOfflinePlayer(en.getKey());
                        return op.getName() != null ? op.getName() : "someone";
                    }).orElse("someone");
            Bukkit.broadcastMessage(plugin.msg("&c" + ChatColor.translateAlternateColorCodes('&', data.getDisplayName())
                    + " &6has been slain, with &e" + killerName + " &6dealing the most damage!"));
        }

        plugin.getActiveBossTracker().unregister(entityUUID);
        data.setActiveEntityUUID(null);
        plugin.getBossBarManager().removeBossBar(entityUUID);
    }
}
