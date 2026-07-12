package com.customboss.model;

import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Represents a fully configurable custom boss "blueprint".
 * Stored in bosses.yml and used to spawn actual boss entities.
 */
public class BossTemplate {

    private final String id;
    private String displayName;
    private EntityType mobType;
    private double health;
    private double damage;
    private double speed; // 0.1 - 1.0 typical range
    private boolean glowing;
    private BarColor barColor;

    // Equipment
    private ItemStack helmet;
    private ItemStack chestplate;
    private ItemStack leggings;
    private ItemStack boots;
    private ItemStack mainHand;
    private ItemStack offHand;

    // effectName -> amplifier (0 = level I). Duration is refreshed while the boss is alive.
    private final Map<String, Integer> effects = new LinkedHashMap<>();

    public BossTemplate(String id) {
        this.id = id;
        this.displayName = "&c&lCustom Boss";
        this.mobType = EntityType.ZOMBIE;
        this.health = 100.0;
        this.damage = 8.0;
        this.speed = 0.25;
        this.glowing = true;
        this.barColor = BarColor.RED;
    }

    // ---------- getters / setters ----------

    public String getId() { return id; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public EntityType getMobType() { return mobType; }
    public void setMobType(EntityType mobType) { this.mobType = mobType; }

    public double getHealth() { return health; }
    public void setHealth(double health) { this.health = Math.max(1, health); }

    public double getDamage() { return damage; }
    public void setDamage(double damage) { this.damage = Math.max(0, damage); }

    public double getSpeed() { return speed; }
    public void setSpeed(double speed) { this.speed = speed; }

    public boolean isGlowing() { return glowing; }
    public void setGlowing(boolean glowing) { this.glowing = glowing; }

    public BarColor getBarColor() { return barColor; }
    public void setBarColor(BarColor barColor) { this.barColor = barColor; }

    public ItemStack getHelmet() { return helmet; }
    public void setHelmet(ItemStack helmet) { this.helmet = helmet; }

    public ItemStack getChestplate() { return chestplate; }
    public void setChestplate(ItemStack chestplate) { this.chestplate = chestplate; }

    public ItemStack getLeggings() { return leggings; }
    public void setLeggings(ItemStack leggings) { this.leggings = leggings; }

    public ItemStack getBoots() { return boots; }
    public void setBoots(ItemStack boots) { this.boots = boots; }

    public ItemStack getMainHand() { return mainHand; }
    public void setMainHand(ItemStack mainHand) { this.mainHand = mainHand; }

    public ItemStack getOffHand() { return offHand; }
    public void setOffHand(ItemStack offHand) { this.offHand = offHand; }

    public Map<String, Integer> getEffects() { return effects; }

    public void setEffectLevel(PotionEffectType type, int amplifier) {
        if (amplifier <= 0) {
            effects.remove(type.getName());
        } else {
            effects.put(type.getName(), amplifier);
        }
    }

    public int getEffectLevel(PotionEffectType type) {
        return effects.getOrDefault(type.getName(), 0);
    }

    // ---------- persistence ----------

    public void save(ConfigurationSection section) {
        section.set("display-name", displayName);
        section.set("mob-type", mobType.name());
        section.set("health", health);
        section.set("damage", damage);
        section.set("speed", speed);
        section.set("glowing", glowing);
        section.set("bar-color", barColor.name());

        section.set("equipment.helmet", helmet);
        section.set("equipment.chestplate", chestplate);
        section.set("equipment.leggings", leggings);
        section.set("equipment.boots", boots);
        section.set("equipment.mainhand", mainHand);
        section.set("equipment.offhand", offHand);

        ConfigurationSection effSec = section.createSection("effects");
        for (Map.Entry<String, Integer> e : effects.entrySet()) {
            effSec.set(e.getKey(), e.getValue());
        }
    }

    public static BossTemplate load(String id, ConfigurationSection section) {
        BossTemplate t = new BossTemplate(id);
        t.displayName = section.getString("display-name", t.displayName);

        EntityType type = safeEntityType(section.getString("mob-type", "ZOMBIE"));
        t.mobType = type != null ? type : EntityType.ZOMBIE;

        t.health = section.getDouble("health", t.health);
        t.damage = section.getDouble("damage", t.damage);
        t.speed = section.getDouble("speed", t.speed);
        t.glowing = section.getBoolean("glowing", t.glowing);

        try {
            t.barColor = BarColor.valueOf(section.getString("bar-color", "RED"));
        } catch (IllegalArgumentException ex) {
            t.barColor = BarColor.RED;
        }

        t.helmet = section.getItemStack("equipment.helmet");
        t.chestplate = section.getItemStack("equipment.chestplate");
        t.leggings = section.getItemStack("equipment.leggings");
        t.boots = section.getItemStack("equipment.boots");
        t.mainHand = section.getItemStack("equipment.mainhand");
        t.offHand = section.getItemStack("equipment.offhand");

        ConfigurationSection effSec = section.getConfigurationSection("effects");
        if (effSec != null) {
            for (String key : effSec.getKeys(false)) {
                t.effects.put(key, effSec.getInt(key));
            }
        }

        return t;
    }

    private static EntityType safeEntityType(String name) {
        try {
            return EntityType.valueOf(name.toUpperCase());
        } catch (Exception e) {
            return null;
        }
    }
}
