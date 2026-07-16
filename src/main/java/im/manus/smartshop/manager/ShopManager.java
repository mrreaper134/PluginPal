package im.manus.smartshop.manager;

import im.manus.smartshop.SmartShop;
import im.manus.smartshop.model.ShopCategory;
import im.manus.smartshop.model.ShopItem;
import lombok.Getter;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ShopManager {

    @Getter
    private final Map<String, ShopItem> items = new HashMap<>();
    @Getter
    private final Map<String, ShopCategory> categories = new HashMap<>();

    public void loadData() {
        loadItems();
        loadCategories();
    }

    private void loadItems() {
        File file = new File(SmartShop.getInstance().getDataFolder(), "prices.yml");
        if (!file.exists()) SmartShop.getInstance().saveResource("prices.yml", false);
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);

        items.clear();
        ConfigurationSection section = config.getConfigurationSection("items");
        if (section == null) return;

        for (String key : section.getKeys(false)) {
            ConfigurationSection itemSection = section.getConfigurationSection(key);
            if (itemSection == null) continue;

            Material mat = Material.matchMaterial(key);
            if (mat == null) continue;

            ShopItem item = new ShopItem(
                key,
                mat,
                itemSection.getDouble("buy", -1),
                itemSection.getDouble("sell", -1),
                itemSection.getBoolean("buy_enabled", true),
                itemSection.getBoolean("sell_enabled", true),
                itemSection.getString("category", "misc"),
                itemSection.getStringList("lore"),
                itemSection.getInt("custom_model_data", 0)
            );
            items.put(key, item);
        }
    }

    private void loadCategories() {
        File file = new File(SmartShop.getInstance().getDataFolder(), "categories.yml");
        if (!file.exists()) SmartShop.getInstance().saveResource("categories.yml", false);
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);

        categories.clear();
        ConfigurationSection section = config.getConfigurationSection("categories");
        if (section == null) return;

        for (String key : section.getKeys(false)) {
            ConfigurationSection catSection = section.getConfigurationSection(key);
            if (catSection == null) continue;

            Material icon = Material.matchMaterial(catSection.getString("icon", "CHEST"));
            if (icon == null) icon = Material.CHEST;

            ShopCategory category = new ShopCategory(
                key,
                catSection.getString("name", key),
                icon,
                catSection.getInt("slot"),
                new ArrayList<>()
            );
            categories.put(key, category);
        }

        // Assign items to categories
        for (ShopItem item : items.values()) {
            if (categories.containsKey(item.getCategory())) {
                categories.get(item.getCategory()).getItems().add(item.getId());
            }
        }
    }
}
