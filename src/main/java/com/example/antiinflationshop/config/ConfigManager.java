package com.example.antiinflationshop.config;

import com.example.antiinflationshop.AntiInflationShop;
import com.example.antiinflationshop.shop.ShopItem;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

public class ConfigManager {

    private final AntiInflationShop plugin;
    private File configFile;
    private File shopDataFile;
    private FileConfiguration shopDataConfig;

    private Map<String, ShopItem> shopItems;

    public ConfigManager(AntiInflationShop plugin) {
        this.plugin = plugin;
        this.shopItems = new HashMap<>();
        loadConfig();
        loadShopData();
    }

    private void loadConfig() {
        plugin.saveDefaultConfig(); // Creates config.yml if it doesn't exist
        // Load other configuration settings from config.yml as needed
    }

    private void loadShopData() {
        shopDataFile = new File(plugin.getDataFolder(), "shopdata.yml");
        if (!shopDataFile.exists()) {
            plugin.saveResource("shopdata.yml", false);
        }
        shopDataConfig = YamlConfiguration.loadConfiguration(shopDataFile);

        ConfigurationSection itemsSection = shopDataConfig.getConfigurationSection("items");
        if (itemsSection != null) {
            for (String key : itemsSection.getKeys(false)) {
                ConfigurationSection itemSection = itemsSection.getConfigurationSection(key);
                if (itemSection != null) {
                    String materialName = itemSection.getString("material");
                    if (materialName != null) {
                        try {
                            Material material = Material.valueOf(materialName.toUpperCase());
                            double basePrice = itemSection.getDouble("basePrice", 10.0);
                            int stockLimit = itemSection.getInt("stockLimit", 100);
                            double currentModifier = itemSection.getDouble("currentModifier", 1.0);
                            shopItems.put(key, new ShopItem(material, basePrice, stockLimit, currentModifier));
                        } catch (IllegalArgumentException e) {
                            plugin.getLogger().log(Level.WARNING, "Invalid material '" + materialName + "' for item key '" + key + "'. Skipping.");
                        }
                    }
                }
            }
        }

        // If no items are loaded, add some defaults (example)
        if (shopItems.isEmpty()) {
            plugin.getLogger().info("No shop items found in shopdata.yml. Adding default items.");
            // Add some default items if the file is empty or malformed
            shopItems.put("DIAMOND", new ShopItem(Material.DIAMOND, 500.0, 50, 1.0));
            shopItems.put("EMERALD", new ShopItem(Material.EMERALD, 300.0, 75, 1.0));
            shopItems.put("IRON_INGOT", new ShopItem(Material.IRON_INGOT, 50.0, 100, 1.0));
            saveShopData(); // Save defaults
        }
    }

    public void saveShopData() {
        if (shopDataConfig == null || shopDataFile == null) {
            plugin.getLogger().log(Level.SEVERE, "Shop data configuration not initialized for saving.");
            return;
        }

        ConfigurationSection itemsSection = shopDataConfig.createSection("items");
        for (Map.Entry<String, ShopItem> entry : shopItems.entrySet()) {
            String key = entry.getKey();
            ShopItem item = entry.getValue();
            ConfigurationSection itemSection = itemsSection.createSection(key);
            itemSection.set("material", item.getMaterial().name());
            itemSection.set("basePrice", item.getBasePrice());
            itemSection.set("stockLimit", item.getStockLimit());
            itemSection.set("currentModifier", item.getCurrentModifier());
        }

        try {
            shopDataConfig.save(shopDataFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save shop data to " + shopDataFile.getName(), e);
        }
    }

    public Map<String, ShopItem> getShopItems() {
        return shopItems;
    }

    public ShopItem getShopItem(Material material) {
        String key = material.name();
        return shopItems.get(key);
    }

    public void setBasePrice(Material material, double price) {
        String key = material.name();
        ShopItem item = shopItems.computeIfAbsent(key, k -> new ShopItem(material, price, 100, 1.0));
        item.setBasePrice(price);
        plugin.getLogger().info("Set base price for " + material.name() + " to " + price);
    }

    // Method to update modifier based on simulated 'stock' or 'demand'
    // This is a simplified example. A real implementation might track actual stock.
    public void updateItemModifier(ShopItem item, int quantitySoldOrBought) {
        double modifier = item.getCurrentModifier();
        double basePrice = item.getBasePrice();
        int stockLimit = item.getStockLimit();

        // Simple dynamic pricing: if many were sold, increase price; if many bought, decrease price.
        // Adjust these factors based on desired inflation speed.
        double inflationFactor = 0.0005; // How much price increases per item sold beyond a baseline
        double deflationFactor = 0.0002; // How much price decreases per item bought

        // Adjust modifier based on sales (increase price)
        if (quantitySoldOrBought > 0) { // Selling to players
            modifier += (quantitySoldOrBought / (double)stockLimit) * inflationFactor;
        }
        // Adjust modifier based on buying from players (decrease price)
        else if (quantitySoldOrBought < 0) { // Buying from players
            // Don't let price go below a certain minimum, e.g., 10% of base price
            modifier += (quantitySoldOrBought / (double)stockLimit) * deflationFactor;
        }

        // Clamp modifier to reasonable bounds (e.g., 0.1x to 5.0x base price)
        modifier = Math.max(0.1, Math.min(5.0, modifier));
        item.setCurrentModifier(modifier);
    }

    public void reloadShopData() {
        shopItems.clear();
        loadShopData();
        plugin.getLogger().info("Shop data reloaded.");
    }
}
