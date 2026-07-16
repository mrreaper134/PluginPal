package im.manus.smartshop.economy;

import im.manus.smartshop.SmartShop;
import lombok.Getter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class EconomyEngine {

    @Getter
    private final Map<String, Double> basePrices = new HashMap<>();
    @Getter
    private final Map<String, Integer> globalSales = new HashMap<>();
    private final Map<UUID, Map<String, Integer>> playerHourlySales = new HashMap<>();
    
    private double buyTax = 0.05;
    private double sellTax = 0.10;
    private double dynamicModifier = 0.001;
    private double maxHourlyGeneration = 50000.0;

    public EconomyEngine() {
        loadEconomyConfig();
    }

    public void loadEconomyConfig() {
        File file = new File(SmartShop.getInstance().getDataFolder(), "economy.yml");
        if (!file.exists()) {
            SmartShop.getInstance().saveResource("economy.yml", false);
        }
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        
        this.buyTax = config.getDouble("taxes.buy", 0.05);
        this.sellTax = config.getDouble("taxes.sell", 0.10);
        this.dynamicModifier = config.getDouble("dynamic-pricing.modifier", 0.001);
        this.maxHourlyGeneration = config.getDouble("limits.max-hourly-generation", 50000.0);
    }

    public double calculateBuyPrice(String itemId, int amount) {
        double base = basePrices.getOrDefault(itemId, 10.0);
        double dynamicPrice = applyDynamicPricing(itemId, base, false);
        return (dynamicPrice * amount) * (1 + buyTax);
    }

    public double calculateSellPrice(String itemId, int amount) {
        double base = basePrices.getOrDefault(itemId, 5.0);
        double dynamicPrice = applyDynamicPricing(itemId, base, true);
        
        // Bulk selling penalty
        double bulkPenalty = amount > 64 ? 0.95 : 1.0;
        
        return (dynamicPrice * amount) * (1 - sellTax) * bulkPenalty;
    }

    private double applyDynamicPricing(String itemId, double base, boolean selling) {
        int sales = globalSales.getOrDefault(itemId, 0);
        if (selling) {
            // Price drops as more items are sold
            return Math.max(base * 0.1, base * Math.exp(-dynamicModifier * sales));
        } else {
            // Price increases as more items are bought (simulated)
            return base * (1 + (dynamicModifier * sales * 0.5));
        }
    }

    public boolean canPlayerSell(UUID playerUUID, double amount) {
        // Implementation for max hourly generation check
        return true; 
    }

    public void recordSale(String itemId, int amount) {
        globalSales.put(itemId, globalSales.getOrDefault(itemId, 0) + amount);
    }
}
