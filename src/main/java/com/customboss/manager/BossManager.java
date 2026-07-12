package com.customboss.manager;

import com.customboss.model.BossTemplate;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;

public class BossManager {

    private final Plugin plugin;
    private final File file;
    private final Map<String, BossTemplate> templates = new LinkedHashMap<>();

    public BossManager(Plugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "bosses.yml");
        loadAll();
    }

    public void loadAll() {
        templates.clear();
        if (!file.exists()) return;

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("bosses");
        if (root == null) return;

        for (String id : root.getKeys(false)) {
            ConfigurationSection sec = root.getConfigurationSection(id);
            if (sec != null) {
                templates.put(id.toLowerCase(), BossTemplate.load(id, sec));
            }
        }
    }

    public void saveAll() {
        YamlConfiguration yaml = new YamlConfiguration();
        ConfigurationSection root = yaml.createSection("bosses");
        for (BossTemplate t : templates.values()) {
            ConfigurationSection sec = root.createSection(t.getId());
            t.save(sec);
        }
        try {
            if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save bosses.yml", e);
        }
    }

    public BossTemplate create(String id) {
        BossTemplate t = new BossTemplate(id);
        templates.put(id.toLowerCase(), t);
        saveAll();
        return t;
    }

    public BossTemplate get(String id) {
        return templates.get(id.toLowerCase());
    }

    public boolean exists(String id) {
        return templates.containsKey(id.toLowerCase());
    }

    public void delete(String id) {
        templates.remove(id.toLowerCase());
        saveAll();
    }

    public Map<String, BossTemplate> getAll() {
        return templates;
    }
}
