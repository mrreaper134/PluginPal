package com.customboss.listeners;

import com.customboss.CustomBossPlugin;
import com.customboss.manager.ActiveBossManager;
import com.customboss.model.ActiveBoss;
import org.bukkit.ChatColor;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

public class BossCombatListener implements Listener {

    private final CustomBossPlugin plugin;
    private final ActiveBossManager activeBossManager;

    public BossCombatListener(CustomBossPlugin plugin) {
        this.plugin = plugin;
        this.activeBossManager = plugin.getActiveBossManager();
    }

    /** Overrides melee damage dealt BY a custom boss so it always matches the configured value. */
    @EventHandler
    public void onBossDealsDamage(EntityDamageByEntityEvent event) {
        Entity damager = event.getDamager();
        Entity finalDamager = resolveProjectileShooter(damager);

        if (finalDamager instanceof LivingEntity) {
            ActiveBoss active = activeBossManager.get(finalDamager.getUniqueId());
            if (active != null) {
                event.setDamage(active.getTemplate().getDamage());
            }
        }
    }

    private Entity resolveProjectileShooter(Entity damager) {
        if (damager instanceof org.bukkit.entity.Projectile) {
            org.bukkit.entity.Projectile proj = (org.bukkit.entity.Projectile) damager;
            if (proj.getShooter() instanceof Entity) {
                return (Entity) proj.getShooter();
            }
        }
        return damager;
    }

    /** Keeps the boss bar progress in sync whenever the boss takes damage. */
    @EventHandler
    public void onBossTakesDamage(EntityDamageEvent event) {
        ActiveBoss active = activeBossManager.get(event.getEntity().getUniqueId());
        if (active == null) return;

        org.bukkit.scheduler.BukkitRunnable task = new org.bukkit.scheduler.BukkitRunnable() {
            @Override
            public void run() {
                LivingEntity entity = activeBossManager.getEntity(active);
                if (entity == null || !entity.isValid()) return;
                double max = entity.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue();
                double pct = Math.max(0, Math.min(1, entity.getHealth() / max));
                active.getBossBar().setProgress(pct);
            }
        };
        task.runTask(plugin);
    }

    @EventHandler
    public void onBossDeath(EntityDeathEvent event) {
        ActiveBoss active = activeBossManager.get(event.getEntity().getUniqueId());
        if (active == null) return;

        activeBossManager.remove(event.getEntity().getUniqueId());

        if (plugin.getConfig().getBoolean("broadcast-on-death", true)) {
            String name = ChatColor.translateAlternateColorCodes('&', active.getTemplate().getDisplayName());
            plugin.getServer().broadcastMessage(ChatColor.GOLD + name + ChatColor.RESET + ChatColor.GOLD + " has been slain!");
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        activeBossManager.addViewerIfNearby(event.getPlayer());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        activeBossManager.addViewerIfNearby(event.getPlayer());
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {
        activeBossManager.addViewerIfNearby(event.getPlayer());
    }
}
