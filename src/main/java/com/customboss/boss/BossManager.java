package com.customboss.boss;

import com.customboss.CustomBossPlugin;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.ChatColor;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

public class BossManager {

    private final CustomBossPlugin plugin;
    private final File file;
    private final Map<String, BossData> bosses = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final Map<String, BukkitTask> autoSpawnTasks = new LinkedHashMap<>();

    public NamespacedKey bossIdKey;
    public NamespacedKey isBossKey;

    public BossManager(CustomBossPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "bosses.yml");
        this.bossIdKey = new NamespacedKey(plugin, "customboss_id");
        this.isBossKey = new NamespacedKey(plugin, "customboss_flag");
        load();
    }

    // ---------------- persistence ----------------

    public void load() {
        bosses.clear();
        if (!file.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        if (!cfg.isConfigurationSection("bosses")) return;
        for (String id : cfg.getConfigurationSection("bosses").getKeys(false)) {
            BossData data = BossData.load(id, cfg.getConfigurationSection("bosses." + id));
            bosses.put(id, data);
        }
    }

    public void saveAll() {
        YamlConfiguration cfg = new YamlConfiguration();
        for (BossData data : bosses.values()) {
            data.save(cfg.createSection("bosses." + data.getId()));
        }
        try {
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save bosses.yml: " + e.getMessage());
        }
    }

    // ---------------- CRUD ----------------

    public BossData createBoss(String id) {
        BossData data = new BossData(id);
        bosses.put(id, data);
        saveAll();
        return data;
    }

    public boolean deleteBoss(String id) {
        cancelAutoSpawn(id);
        boolean removed = bosses.remove(id) != null;
        if (removed) saveAll();
        return removed;
    }

    public BossData getBoss(String id) {
        return bosses.get(id);
    }

    public Map<String, BossData> getAllBosses() {
        return bosses;
    }

    // ---------------- spawning ----------------

    public LivingEntity spawnBoss(BossData data) {
        Location loc = data.getSpawnLocation();
        if (loc == null || loc.getWorld() == null) return null;

        Entity spawned = loc.getWorld().spawnEntity(loc, data.getEntityType());
        if (!(spawned instanceof LivingEntity)) {
            spawned.remove();
            return null;
        }
        LivingEntity entity = (LivingEntity) spawned;

        // Name
        entity.setCustomName(ChatColor.translateAlternateColorCodes('&', data.getDisplayName()));
        entity.setCustomNameVisible(true);

        // Health
        if (entity.getAttribute(Attribute.GENERIC_MAX_HEALTH) != null) {
            entity.getAttribute(Attribute.GENERIC_MAX_HEALTH).setBaseValue(data.getMaxHealth());
            entity.setHealth(data.getMaxHealth());
        }

        // Effects
        for (Map.Entry<PotionEffectType, Integer> e : data.getEffects().entrySet()) {
            entity.addPotionEffect(new PotionEffect(e.getKey(), Integer.MAX_VALUE, e.getValue(), true, false, true));
        }

        // Equipment
        EntityEquipment eq = entity.getEquipment();
        if (eq != null) {
            ItemStack helmet = data.getEquipment().get("HELMET");
            ItemStack chest = data.getEquipment().get("CHESTPLATE");
            ItemStack legs = data.getEquipment().get("LEGGINGS");
            ItemStack boots = data.getEquipment().get("BOOTS");
            ItemStack main = data.getEquipment().get("MAINHAND");
            ItemStack off = data.getEquipment().get("OFFHAND");
            if (helmet != null) eq.setHelmet(helmet);
            if (chest != null) eq.setChestplate(chest);
            if (legs != null) eq.setLeggings(legs);
            if (boots != null) eq.setBoots(boots);
            if (main != null) eq.setItemInMainHand(main);
            if (off != null) eq.setItemInOffHand(off);
            // Prevent vanilla equipment drops so only the configured loot table drops
            eq.setHelmetDropChance(0f);
            eq.setChestplateDropChance(0f);
            eq.setLeggingsDropChance(0f);
            eq.setBootsDropChance(0f);
            eq.setItemInMainHandDropChance(0f);
            eq.setItemInOffHandDropChance(0f);
        }

        // Tag entity so listeners can identify it
        entity.getPersistentDataContainer().set(bossIdKey, PersistentDataType.STRING, data.getId());
        entity.getPersistentDataContainer().set(isBossKey, PersistentDataType.BYTE, (byte) 1);
        entity.setRemoveWhenFarAway(false);

        data.setActiveEntityUUID(entity.getUniqueId());
        plugin.getActiveBossTracker().register(entity.getUniqueId(), data.getId());
        plugin.getBossBarManager().createBossBar(entity, data);

        if (plugin.getConfig().getBoolean("broadcast.on-spawn", true)) {
            plugin.getServer().broadcastMessage(plugin.msg("&6A wild boss has appeared: " +
                    ChatColor.translateAlternateColorCodes('&', data.getDisplayName()) + "&6!"));
        }

        return entity;
    }

    public boolean isAlive(BossData data) {
        if (data.getActiveEntityUUID() == null) return false;
        Entity e = plugin.getServer().getEntity(data.getActiveEntityUUID());
        return e != null && !e.isDead() && e instanceof LivingEntity && ((LivingEntity) e).getHealth() > 0;
    }

    // ---------------- auto spawn scheduling ----------------

    public void scheduleAutoSpawn(BossData data) {
        cancelAutoSpawn(data.getId());
        if (!data.isAutoSpawnEnabled() || data.getSpawnIntervalSeconds() <= 0 || !data.hasSpawnLocation()) {
            return;
        }
        long periodTicks = data.getSpawnIntervalSeconds() * 20L;
        BukkitTask task = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            if (!isAlive(data)) {
                spawnBoss(data);
            }
        }, 20L, periodTicks);
        autoSpawnTasks.put(data.getId(), task);
    }

    public void cancelAutoSpawn(String id) {
        BukkitTask task = autoSpawnTasks.remove(id);
        if (task != null) task.cancel();
    }

    public void scheduleAll() {
        for (BossData data : bosses.values()) {
            scheduleAutoSpawn(data);
        }
    }

    public void cancelAll() {
        for (BukkitTask task : autoSpawnTasks.values()) task.cancel();
        autoSpawnTasks.clear();
    }
}
