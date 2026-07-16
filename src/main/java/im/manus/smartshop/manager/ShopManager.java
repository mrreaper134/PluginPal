package im.manus.smartshop.manager;

import im.manus.smartshop.SmartShop;
import im.manus.smartshop.model.ShopCategory;
import im.manus.smartshop.model.ShopItem;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

public class ShopManager {
    private final Map<String, ShopItem> items = new HashMap<String, ShopItem>();
    private final Map<String, ShopCategory> categories = new HashMap<String, ShopCategory>();

    public void loadData() {
        this.loadItems();
        this.loadCategories();
        SmartShop.getInstance().getEconomyEngine().setBasePrices(this.items);
    }

    private void loadItems() {
        File file = new File(SmartShop.getInstance().getDataFolder(), "prices.yml");
        if (!file.exists()) {
            SmartShop.getInstance().saveResource("prices.yml", false);
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        this.items.clear();
        ConfigurationSection section = config.getConfigurationSection("items");
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            Material mat = Material.matchMaterial(key);
            if (mat == null) continue;
            ShopItem item = new ShopItem(key, mat, section.getDouble(key + ".buy", -1.0), section.getDouble(key + ".sell", -1.0), section.getBoolean(key + ".buy_enabled", true), section.getBoolean(key + ".sell_enabled", true), section.getString(key + ".category", "misc"), section.getStringList(key + ".lore"), section.getInt(key + ".custom_model_data", 0));
            this.items.put(key, item);
        }
    }

    private void loadCategories() {
        File file = new File(SmartShop.getInstance().getDataFolder(), "categories.yml");
        if (!file.exists()) {
            SmartShop.getInstance().saveResource("categories.yml", false);
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        this.categories.clear();
        ConfigurationSection section = config.getConfigurationSection("categories");
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            ShopCategory category = new ShopCategory(key, section.getString(key + ".name"), Material.matchMaterial(section.getString(key + ".icon", "CHEST")), section.getInt(key + ".slot", 0), new ArrayList<String>());
            this.categories.put(key, category);
        }
        for (ShopItem item : this.items.values()) {
            if (!this.categories.containsKey(item.getCategory())) continue;
            this.categories.get(item.getCategory()).getItems().add(item.getId());
        }
    }

    /**
     * Persists the current in-memory item map back to prices.yml.
     * Used by the /shopeditor GUI so changes made in-game survive a reload/restart.
     */
    public void saveItems() {
        File file = new File(SmartShop.getInstance().getDataFolder(), "prices.yml");
        YamlConfiguration config = new YamlConfiguration();
        ConfigurationSection section = config.createSection("items");
        for (ShopItem item : this.items.values()) {
            String key = item.getId();
            section.set(key + ".buy", round2(item.getBuyPrice()));
            section.set(key + ".sell", round2(item.getSellPrice()));
            section.set(key + ".category", item.getCategory());
            if (!item.isBuyEnabled()) {
                section.set(key + ".buy_enabled", false);
            }
            if (!item.isSellEnabled()) {
                section.set(key + ".sell_enabled", false);
            }
            if (item.getLore() != null && !item.getLore().isEmpty()) {
                section.set(key + ".lore", item.getLore());
            }
            if (item.getCustomModelData() != 0) {
                section.set(key + ".custom_model_data", item.getCustomModelData());
            }
        }
        try {
            config.save(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    /** Adds or overwrites an item, persists it, and reloads the in-memory state. */
    public void addOrUpdateItem(ShopItem item) {
        this.items.put(item.getId(), item);
        this.saveItems();
        this.loadData();
    }

    /** Removes an item from the shop, persists it, and reloads the in-memory state. */
    public void removeItem(String id) {
        this.items.remove(id);
        this.saveItems();
        this.loadData();
    }

    public Map<String, ShopItem> getItems() { return this.items; }
    public Map<String, ShopCategory> getCategories() { return this.categories; }
}
