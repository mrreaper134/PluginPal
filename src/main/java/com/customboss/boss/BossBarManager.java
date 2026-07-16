package com.customboss.boss;

import com.customboss.CustomBossPlugin;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class BossBarManager {

    private final CustomBossPlugin plugin;
    private final Map<UUID, BossBar> bossBars = new ConcurrentHashMap<>();

    public BossBarManager(CustomBossPlugin plugin) {
        this.plugin = plugin;
        startUpdateTask();
    }

    public void createBossBar(LivingEntity entity, BossData data) {
        String title = ChatColor.translateAlternateColorCodes('&', data.getDisplayName());
        BossBar bossBar = Bukkit.createBossBar(title, BarColor.RED, BarStyle.SOLID);
        bossBar.setProgress(entity.getHealth() / entity.getMaxHealth());
        bossBars.put(entity.getUniqueId(), bossBar);
    }

    public void updateBossBar(UUID entityUUID, double health, double maxHealth) {
        BossBar bossBar = bossBars.get(entityUUID);
        if (bossBar != null) {
            double progress = Math.max(0.0, Math.min(1.0, health / maxHealth));
            bossBar.setProgress(progress);
        }
    }

    public void removeBossBar(UUID entityUUID) {
        BossBar bossBar = bossBars.remove(entityUUID);
        if (bossBar != null) {
            bossBar.removeAll();
        }
    }

    public void removeAll() {
        bossBars.values().forEach(BossBar::removeAll);
        bossBars.clear();
    }

    private void startUpdateTask() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Map.Entry<UUID, BossBar> entry : bossBars.entrySet()) {
                UUID entityUUID = entry.getKey();
                BossBar bossBar = entry.getValue();
                
                org.bukkit.entity.Entity entity = Bukkit.getEntity(entityUUID);
                if (entity instanceof LivingEntity livingEntity && !entity.isDead()) {
                    updatePlayerVisibility(livingEntity, bossBar);
                } else {
                    removeBossBar(entityUUID);
                }
            }
        }, 20L, 20L); // Update every second
    }

    private void updatePlayerVisibility(LivingEntity boss, BossBar bossBar) {
        double radius = 50.0; // Visibility radius
        for (Player player : Bukkit.getOnlinePlayers()) {
            boolean inRange = player.getWorld().equals(boss.getWorld()) && 
                             player.getLocation().distanceSquared(boss.getLocation()) < radius * radius;
            
            if (inRange) {
                if (!bossBar.getPlayers().contains(player)) {
                    bossBar.addPlayer(player);
                }
            } else {
                bossBar.removePlayer(player);
            }
        }
    }
}
