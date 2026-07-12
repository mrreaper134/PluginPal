package com.lootdrops.config;

import com.lootdrops.LootDropsPlugin;
import com.lootdrops.crate.CrateType;
import com.lootdrops.crate.LootItem;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads/saves settings, messages and crate type definitions from config.yml.
 */
public class ConfigManager {

    private final LootDropsPlugin plugin;
    private FileConfiguration config;

    private final Map<String, CrateType> crateTypes = new LinkedHashMap<>();

    // cached settings
    private List<String> worlds;
    private int minIntervalSeconds;
    private int maxIntervalSeconds;
    private int minCratesPerDrop;
    private int maxCratesPerDrop;
    private int maxActiveCrates;
    private int crateLifetimeMinutes;
    private int spawnRadius;
    private Material crateBlock;
    private boolean particleEnabled;
    private String particleEffect;
    private String openSound;
    private boolean broadcastSpawn;
    private boolean broadcastOpen;

    public ConfigManager(LootDropsPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        this.config = plugin.getConfig();

        ConfigurationSection settings = config.getConfigurationSection("settings");
        if (settings == null) settings = config.createSection("settings");

        worlds = settings.getStringList("worlds");
        minIntervalSeconds = settings.getInt("min-interval-seconds", 300);
        maxIntervalSeconds = Math.max(minIntervalSeconds, settings.getInt("max-interval-seconds", 1200));
        minCratesPerDrop = Math.max(1, settings.getInt("min-crates-per-drop", 1));
        maxCratesPerDrop = Math.max(minCratesPerDrop, settings.getInt("max-crates-per-drop", 2));
        maxActiveCrates = Math.max(1, settings.getInt("max-active-crates", 15));
        crateLifetimeMinutes = settings.getInt("crate-lifetime-minutes", 30);
        spawnRadius = Math.max(10, settings.getInt("spawn-radius", 750));
        crateBlock = Material.matchMaterial(settings.getString("crate-block", "CHEST"));
        if (crateBlock == null) crateBlock = Material.CHEST;
        particleEnabled = settings.getBoolean("particle-enabled", true);
        particleEffect = settings.getString("particle-effect", "TOTEM");
        openSound = settings.getString("open-sound", "ENTITY_PLAYER_LEVELUP");
        broadcastSpawn = settings.getBoolean("broadcast-spawn", true);
        broadcastOpen = settings.getBoolean("broadcast-open", true);

        loadCrateTypes();
    }

    private void loadCrateTypes() {
        crateTypes.clear();
        ConfigurationSection cratesSection = config.getConfigurationSection("crates");
        if (cratesSection == null) return;

        for (String id : cratesSection.getKeys(false)) {
            ConfigurationSection cs = cratesSection.getConfigurationSection(id);
            if (cs == null) continue;

            String displayName = cs.getString("display-name", id);
            Material icon = Material.matchMaterial(cs.getString("icon", "CHEST"));
            if (icon == null) icon = Material.CHEST;
            int weight = cs.getInt("weight", 10);
            boolean keyRequired = cs.getBoolean("key-required", false);
            Material keyMat = Material.matchMaterial(cs.getString("key-material", "TRIPWIRE_HOOK"));
            int minItems = cs.getInt("min-items", 1);
            int maxItems = cs.getInt("max-items", 3);

            CrateType type = new CrateType(id, displayName, icon, weight, keyRequired, keyMat, minItems, maxItems);

            List<Map<?, ?>> lootList = cs.getMapList("loot");
            for (Map<?, ?> entry : lootList) {
                try {
                    Material mat = Material.matchMaterial(String.valueOf(entry.get("material")));
                    if (mat == null) continue;
                    int minA = entry.get("min-amount") != null ? Integer.parseInt(String.valueOf(entry.get("min-amount"))) : 1;
                    int maxA = entry.get("max-amount") != null ? Integer.parseInt(String.valueOf(entry.get("max-amount"))) : minA;
                    int w = entry.get("weight") != null ? Integer.parseInt(String.valueOf(entry.get("weight"))) : 10;
                    String name = entry.get("display-name") != null ? String.valueOf(entry.get("display-name")) : null;
                    @SuppressWarnings("unchecked")
                    List<String> lore = entry.get("lore") != null ? (List<String>) entry.get("lore") : null;
                    type.addLoot(new LootItem(mat, minA, maxA, w, name, lore));
                } catch (Exception ex) {
                    plugin.getLogger().warning("Skipped malformed loot entry in crate '" + id + "': " + ex.getMessage());
                }
            }

            crateTypes.put(id, type);
        }
    }

    /** Persists the current in-memory crate types and settings back to config.yml */
    public void save() {
        config.set("settings.worlds", worlds);
        config.set("settings.min-interval-seconds", minIntervalSeconds);
        config.set("settings.max-interval-seconds", maxIntervalSeconds);
        config.set("settings.min-crates-per-drop", minCratesPerDrop);
        config.set("settings.max-crates-per-drop", maxCratesPerDrop);
        config.set("settings.max-active-crates", maxActiveCrates);
        config.set("settings.crate-lifetime-minutes", crateLifetimeMinutes);
        config.set("settings.spawn-radius", spawnRadius);
        config.set("settings.crate-block", crateBlock.name());
        config.set("settings.particle-enabled", particleEnabled);
        config.set("settings.particle-effect", particleEffect);
        config.set("settings.open-sound", openSound);
        config.set("settings.broadcast-spawn", broadcastSpawn);
        config.set("settings.broadcast-open", broadcastOpen);

        config.set("crates", null); // clear before rewrite
        for (CrateType type : crateTypes.values()) {
            String base = "crates." + type.getId();
            config.set(base + ".display-name", type.getDisplayName());
            config.set(base + ".icon", type.getIcon().name());
            config.set(base + ".weight", type.getWeight());
            config.set(base + ".key-required", type.isKeyRequired());
            config.set(base + ".key-material", type.getKeyMaterial().name());
            config.set(base + ".min-items", type.getMinItems());
            config.set(base + ".max-items", type.getMaxItems());

            List<Map<String, Object>> lootList = new java.util.ArrayList<>();
            for (LootItem li : type.getLoot()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("material", li.getMaterial().name());
                m.put("min-amount", li.getMinAmount());
                m.put("max-amount", li.getMaxAmount());
                m.put("weight", li.getWeight());
                if (li.getDisplayName() != null) m.put("display-name", li.getDisplayName());
                if (li.getLore() != null && !li.getLore().isEmpty()) m.put("lore", li.getLore());
                lootList.add(m);
            }
            config.set(base + ".loot", lootList);
        }

        plugin.saveConfig();
    }

    public String getMessage(String key) {
        String prefix = config.getString("messages.prefix", "");
        String msg = config.getString("messages." + key, key);
        return ChatColor.translateAlternateColorCodes('&', prefix + msg);
    }

    public String getRawMessage(String key) {
        return ChatColor.translateAlternateColorCodes('&', config.getString("messages." + key, key));
    }

    // ---- getters/setters for settings ----

    public Map<String, CrateType> getCrateTypes() {
        return crateTypes;
    }

    public List<String> getWorlds() {
        return worlds;
    }

    public void setWorlds(List<String> worlds) {
        this.worlds = worlds;
    }

    public int getMinIntervalSeconds() {
        return minIntervalSeconds;
    }

    public int getMaxIntervalSeconds() {
        return maxIntervalSeconds;
    }

    public void setInterval(int min, int max) {
        this.minIntervalSeconds = Math.max(5, min);
        this.maxIntervalSeconds = Math.max(this.minIntervalSeconds, max);
    }

    public int getMinCratesPerDrop() {
        return minCratesPerDrop;
    }

    public int getMaxCratesPerDrop() {
        return maxCratesPerDrop;
    }

    public void setCratesPerDrop(int min, int max) {
        this.minCratesPerDrop = Math.max(1, min);
        this.maxCratesPerDrop = Math.max(this.minCratesPerDrop, max);
    }

    public int getMaxActiveCrates() {
        return maxActiveCrates;
    }

    public void setMaxActiveCrates(int maxActiveCrates) {
        this.maxActiveCrates = Math.max(1, maxActiveCrates);
    }

    public int getCrateLifetimeMinutes() {
        return crateLifetimeMinutes;
    }

    public void setCrateLifetimeMinutes(int crateLifetimeMinutes) {
        this.crateLifetimeMinutes = Math.max(0, crateLifetimeMinutes);
    }

    public int getSpawnRadius() {
        return spawnRadius;
    }

    public void setSpawnRadius(int spawnRadius) {
        this.spawnRadius = Math.max(10, spawnRadius);
    }

    public Material getCrateBlock() {
        return crateBlock;
    }

    public void setCrateBlock(Material crateBlock) {
        this.crateBlock = crateBlock;
    }

    public boolean isParticleEnabled() {
        return particleEnabled;
    }

    public void setParticleEnabled(boolean particleEnabled) {
        this.particleEnabled = particleEnabled;
    }

    public String getParticleEffect() {
        return particleEffect;
    }

    public void setParticleEffect(String particleEffect) {
        this.particleEffect = particleEffect;
    }

    public String getOpenSound() {
        return openSound;
    }

    public void setOpenSound(String openSound) {
        this.openSound = openSound;
    }

    public boolean isBroadcastSpawn() {
        return broadcastSpawn;
    }

    public void setBroadcastSpawn(boolean broadcastSpawn) {
        this.broadcastSpawn = broadcastSpawn;
    }

    public boolean isBroadcastOpen() {
        return broadcastOpen;
    }

    public void setBroadcastOpen(boolean broadcastOpen) {
        this.broadcastOpen = broadcastOpen;
    }
}
