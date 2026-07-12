package com.customboss.manager;

import com.customboss.model.ActiveBoss;
import com.customboss.model.BossTemplate;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ActiveBossManager {

    private final Plugin plugin;
    private final Map<UUID, ActiveBoss> activeBosses = new ConcurrentHashMap<>();

    public ActiveBossManager(Plugin plugin) {
        this.plugin = plugin;
        // Refresh potion effects periodically so they never wear off while the boss is alive
        Bukkit.getScheduler().runTaskTimer(plugin, this::refreshEffects, 100L, 100L);
    }

    public ActiveBoss spawn(BossTemplate template, Location location) {
        LivingEntity entity = (LivingEntity) location.getWorld().spawnEntity(location, template.getMobType());

        applyTemplate(entity, template);

        BossBar bar = Bukkit.createBossBar(
                org.bukkit.ChatColor.translateAlternateColorCodes('&', template.getDisplayName()),
                template.getBarColor(),
                BarStyle.SEGMENTED_10
        );
        bar.setProgress(1.0);
        for (org.bukkit.entity.Player p : location.getWorld().getPlayers()) {
            bar.addPlayer(p);
        }

        ActiveBoss active = new ActiveBoss(entity, template, bar);
        activeBosses.put(entity.getUniqueId(), active);
        return active;
    }

    private void applyTemplate(LivingEntity entity, BossTemplate template) {
        entity.setCustomName(org.bukkit.ChatColor.translateAlternateColorCodes('&', template.getDisplayName()));
        entity.setCustomNameVisible(true);
        entity.setGlowing(template.isGlowing());
        entity.setRemoveWhenFarAway(false);
        entity.setPersistent(true);

        AttributeInstance maxHealth = entity.getAttribute(Attribute.GENERIC_MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(template.getHealth());
        }
        entity.setHealth(template.getHealth());

        AttributeInstance dmg = entity.getAttribute(Attribute.GENERIC_ATTACK_DAMAGE);
        if (dmg != null) {
            dmg.setBaseValue(template.getDamage());
        }

        AttributeInstance speed = entity.getAttribute(Attribute.GENERIC_MOVEMENT_SPEED);
        if (speed != null) {
            speed.setBaseValue(template.getSpeed());
        }

        EntityEquipment eq = entity.getEquipment();
        if (eq != null) {
            eq.setHelmet(template.getHelmet());
            eq.setChestplate(template.getChestplate());
            eq.setLeggings(template.getLeggings());
            eq.setBoots(template.getBoots());
            eq.setItemInMainHand(template.getMainHand());
            eq.setItemInOffHand(template.getOffHand());
            eq.setHelmetDropChance(0f);
            eq.setChestplateDropChance(0f);
            eq.setLeggingsDropChance(0f);
            eq.setBootsDropChance(0f);
            eq.setItemInMainHandDropChance(0f);
            eq.setItemInOffHandDropChance(0f);
        }

        applyEffects(entity, template);

        // Tag entity so listeners can recognize it as a custom boss even after reload
        entity.getPersistentDataContainer().set(
                new org.bukkit.NamespacedKey(plugin, "custom_boss_id"),
                org.bukkit.persistence.PersistentDataType.STRING,
                template.getId()
        );
    }

    private void applyEffects(LivingEntity entity, BossTemplate template) {
        for (Map.Entry<String, Integer> e : template.getEffects().entrySet()) {
            PotionEffectType type = PotionEffectType.getByName(e.getKey());
            if (type == null) continue;
            entity.addPotionEffect(new PotionEffect(type, 220, Math.max(0, e.getValue() - 1), false, false, true));
        }
    }

    private void refreshEffects() {
        for (ActiveBoss active : activeBosses.values()) {
            LivingEntity entity = getEntity(active);
            if (entity != null && entity.isValid()) {
                applyEffects(entity, active.getTemplate());
                double pct = Math.max(0, Math.min(1, entity.getHealth() / entity.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue()));
                active.getBossBar().setProgress(pct);
            }
        }
    }

    public LivingEntity getEntity(ActiveBoss active) {
        org.bukkit.entity.Entity e = Bukkit.getEntity(active.getEntityUuid());
        return e instanceof LivingEntity ? (LivingEntity) e : null;
    }

    public ActiveBoss get(UUID entityUuid) {
        return activeBosses.get(entityUuid);
    }

    public boolean isBoss(UUID entityUuid) {
        return activeBosses.containsKey(entityUuid);
    }

    public void remove(UUID entityUuid) {
        ActiveBoss active = activeBosses.remove(entityUuid);
        if (active != null) {
            active.getBossBar().removeAll();
        }
    }

    public void addViewerIfNearby(org.bukkit.entity.Player player) {
        for (ActiveBoss active : activeBosses.values()) {
            LivingEntity e = getEntity(active);
            if (e != null && e.getWorld().equals(player.getWorld())) {
                active.getBossBar().addPlayer(player);
            }
        }
    }

    public Map<UUID, ActiveBoss> getAll() {
        return activeBosses;
    }

    public void shutdown() {
        for (ActiveBoss active : activeBosses.values()) {
            active.getBossBar().removeAll();
        }
        activeBosses.clear();
    }
}
