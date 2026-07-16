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
            Material mat = Material.matchMaterial(key);
            if (mat == null) continue;

            ShopItem item = new ShopItem(
                key,
                mat,
                section.getDouble(key + ".buy", -1),
                section.getDouble(key + ".sell", -1),
                section.getBoolean(key + ".buy_enabled", true),
                section.getBoolean(key + ".sell_enabled", true),
                section.getString(key + ".category", "misc"),
                section.getStringList(key + ".lore"),
                section.getInt(key + ".custom_model_data", 0)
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
            ShopCategory category = new ShopCategory(
                key,
                section.getString(key + ".name", key),
                Material.matchMaterial(section.getString(key + ".icon", "CHEST")),
                section.getInt(key + ".slot"),
                new ArrayList<>()
            );
            if (category.getIcon() == null) {
                category.setIcon(Material.CHEST);
            }
            categories.put(key, category);
        }

        for (ShopItem item : items.values()) {
            if (categories.containsKey(item.getCategory())) {
                categories.get(item.getCategory()).getItems().add(item.getId());
            }
        }
    }
}
