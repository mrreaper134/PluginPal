package im.manus.smartshop.economy;

import im.manus.smartshop.SmartShop;
import lombok.Getter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class EconomyEngine {

    @Getter
    private final Map<String, Double> basePrices = new HashMap<>();
    @Getter
    private final Map<String, Integer> globalSales = new HashMap<>();
    private final Map<UUID, Map<String, Integer>> playerHourlySales = new HashMap<>();

    private double buyTax = 0.08;
    private double sellTax = 0.18;
    private double dynamicModifier = 0.00035;
    private double maxHourlyGeneration = 12000.0;
    private double minPriceMultiplier = 0.20;
    private double bulkSellPenalty = 0.92;
    private int bulkSellThreshold = 64;

    public EconomyEngine() {
        loadEconomyConfig();
    }

    public void loadEconomyConfig() {
        File file = new File(SmartShop.getInstance().getDataFolder(), "economy.yml");
        if (!file.exists()) {
            SmartShop.getInstance().saveResource("economy.yml", false);
        }
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);

        this.buyTax = config.getDouble("taxes.buy", 0.08);
        this.sellTax = config.getDouble("taxes.sell", 0.18);
        this.dynamicModifier = config.getDouble("dynamic-pricing.modifier", 0.00035);
        this.maxHourlyGeneration = config.getDouble("limits.max-hourly-generation", 12000.0);
        this.minPriceMultiplier = config.getDouble("dynamic-pricing.min-price-multiplier", 0.20);
        this.bulkSellThreshold = config.getInt("limits.bulk-sell-threshold", 64);
        this.bulkSellPenalty = config.getDouble("limits.bulk-sell-penalty", 0.92);
    }

    public double calculateBuyPrice(String itemId, int amount) {
        double base = basePrices.getOrDefault(itemId, 10.0);
        double dynamicPrice = applyDynamicPricing(itemId, base, false);
        return (dynamicPrice * amount) * (1 + buyTax);
    }

    public double calculateSellPrice(String itemId, int amount) {
        double base = basePrices.getOrDefault(itemId, 5.0);
        double dynamicPrice = applyDynamicPricing(itemId, base, true);
        double bulkPenalty = amount > bulkSellThreshold ? bulkSellPenalty : 1.0;
        return (dynamicPrice * amount) * (1 - sellTax) * bulkPenalty;
    }

    private double applyDynamicPricing(String itemId, double base, boolean selling) {
        int sales = globalSales.getOrDefault(itemId, 0);
        double multiplier;
        if (selling) {
            multiplier = Math.exp(-dynamicModifier * sales);
            multiplier = Math.max(minPriceMultiplier, multiplier);
        } else {
            multiplier = 1.0 + (dynamicModifier * sales * 0.35);
            multiplier = Math.min(2.5, multiplier);
        }
        return base * multiplier;
    }

    public boolean canPlayerSell(UUID playerUUID, double amount) {
        return true;
    }

    public void recordSale(String itemId, int amount) {
        globalSales.put(itemId, globalSales.getOrDefault(itemId, 0) + amount);
    }
}
