package com.customboss.boss;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Holds the full configuration of one custom boss. Fully serializable to/from YAML.
 */
public class BossData {

    public static final String[] EQUIP_SLOTS = {"HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS", "MAINHAND", "OFFHAND"};

    private final String id;
    private String displayName;
    private EntityType entityType = EntityType.ZOMBIE;
    private double maxHealth = 100.0;
    private double damage = 6.0;

    private final Map<PotionEffectType, Integer> effects = new LinkedHashMap<>();
    private final Map<String, ItemStack> equipment = new LinkedHashMap<>();
    private final List<LootEntry> lootTable = new ArrayList<>();

    private double economyReward = 0.0;

    private String world;
    private double x, y, z;
    private float yaw, pitch;

    private long spawnIntervalSeconds = 0;
    private boolean autoSpawnEnabled = false;

    private transient UUID activeEntityUUID;

    public BossData(String id) {
        this.id = id;
        this.displayName = "&c" + id;
    }

    // ---------- basic getters/setters ----------

    public String getId() { return id; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public EntityType getEntityType() { return entityType; }
    public void setEntityType(EntityType entityType) { this.entityType = entityType; }

    public double getMaxHealth() { return maxHealth; }
    public void setMaxHealth(double maxHealth) { this.maxHealth = maxHealth; }

    public double getDamage() { return damage; }
    public void setDamage(double damage) { this.damage = damage; }

    public Map<PotionEffectType, Integer> getEffects() { return effects; }

    public Map<String, ItemStack> getEquipment() { return equipment; }

    public List<LootEntry> getLootTable() { return lootTable; }

    public double getEconomyReward() { return economyReward; }
    public void setEconomyReward(double economyReward) { this.economyReward = economyReward; }

    public long getSpawnIntervalSeconds() { return spawnIntervalSeconds; }
    public void setSpawnIntervalSeconds(long spawnIntervalSeconds) { this.spawnIntervalSeconds = spawnIntervalSeconds; }

    public boolean isAutoSpawnEnabled() { return autoSpawnEnabled; }
    public void setAutoSpawnEnabled(boolean autoSpawnEnabled) { this.autoSpawnEnabled = autoSpawnEnabled; }

    public UUID getActiveEntityUUID() { return activeEntityUUID; }
    public void setActiveEntityUUID(UUID activeEntityUUID) { this.activeEntityUUID = activeEntityUUID; }

    // ---------- spawn location ----------

    public boolean hasSpawnLocation() {
        return world != null && Bukkit.getWorld(world) != null;
    }

    public Location getSpawnLocation() {
        if (!hasSpawnLocation()) return null;
        World w = Bukkit.getWorld(world);
        return new Location(w, x, y, z, yaw, pitch);
    }

    public void setSpawnLocation(Location loc) {
        this.world = loc.getWorld().getName();
        this.x = loc.getX();
        this.y = loc.getY();
        this.z = loc.getZ();
        this.yaw = loc.getYaw();
        this.pitch = loc.getPitch();
    }

    // ---------- persistence ----------

    public void save(ConfigurationSection s) {
        s.set("display-name", displayName);
        s.set("entity-type", entityType.name());
        s.set("max-health", maxHealth);
        s.set("damage", damage);
        s.set("economy-reward", economyReward);
        s.set("spawn-interval-seconds", spawnIntervalSeconds);
        s.set("auto-spawn-enabled", autoSpawnEnabled);

        if (world != null) {
            s.set("location.world", world);
            s.set("location.x", x);
            s.set("location.y", y);
            s.set("location.z", z);
            s.set("location.yaw", yaw);
            s.set("location.pitch", pitch);
        }

        ConfigurationSection effSec = s.createSection("effects");
        for (Map.Entry<PotionEffectType, Integer> e : effects.entrySet()) {
            effSec.set(e.getKey().getName(), e.getValue());
        }

        ConfigurationSection eqSec = s.createSection("equipment");
        for (String slot : EQUIP_SLOTS) {
            ItemStack item = equipment.get(slot);
            if (item != null) eqSec.set(slot, item);
        }

        ConfigurationSection lootSec = s.createSection("loot");
        int i = 0;
        for (LootEntry entry : lootTable) {
            entry.save(lootSec.createSection(String.valueOf(i++)));
        }
    }

    public static BossData load(String id, ConfigurationSection s) {
        BossData data = new BossData(id);
        data.displayName = s.getString("display-name", "&c" + id);
        try {
            data.entityType = EntityType.valueOf(s.getString("entity-type", "ZOMBIE"));
        } catch (IllegalArgumentException ex) {
            data.entityType = EntityType.ZOMBIE;
        }
        data.maxHealth = s.getDouble("max-health", 100.0);
        data.damage = s.getDouble("damage", 6.0);
        data.economyReward = s.getDouble("economy-reward", 0.0);
        data.spawnIntervalSeconds = s.getLong("spawn-interval-seconds", 0);
        data.autoSpawnEnabled = s.getBoolean("auto-spawn-enabled", false);

        if (s.isConfigurationSection("location")) {
            ConfigurationSection loc = s.getConfigurationSection("location");
            data.world = loc.getString("world");
            data.x = loc.getDouble("x");
            data.y = loc.getDouble("y");
            data.z = loc.getDouble("z");
            data.yaw = (float) loc.getDouble("yaw");
            data.pitch = (float) loc.getDouble("pitch");
        }

        if (s.isConfigurationSection("effects")) {
            ConfigurationSection eff = s.getConfigurationSection("effects");
            for (String key : eff.getKeys(false)) {
                PotionEffectType type = PotionEffectType.getByName(key);
                if (type != null) data.effects.put(type, eff.getInt(key));
            }
        }

        if (s.isConfigurationSection("equipment")) {
            ConfigurationSection eq = s.getConfigurationSection("equipment");
            for (String slot : EQUIP_SLOTS) {
                ItemStack item = eq.getItemStack(slot);
                if (item != null) data.equipment.put(slot, item);
            }
        }

        if (s.isConfigurationSection("loot")) {
            ConfigurationSection loot = s.getConfigurationSection("loot");
            for (String key : loot.getKeys(false)) {
                LootEntry entry = LootEntry.load(loot.getConfigurationSection(key));
                if (entry != null) data.lootTable.add(entry);
            }
        }

        return data;
    }
}
