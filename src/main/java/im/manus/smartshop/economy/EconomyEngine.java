package im.manus.smartshop.economy;

import im.manus.smartshop.SmartShop;
import im.manus.smartshop.model.ShopItem;
import java.io.File;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Handles all price math for the shop. Two things keep the economy stable over the long term:
 *
 * 1. Dynamic pricing: the more a specific item is sold to the shop, the less the shop pays for
 *    it (and the more it costs to buy back), which discourages mass grind-farming a single item
 *    from permanently flooding the server with money. Prices recover over time via daily decay.
 * 2. A per-player hourly earnings cap, so no single player (or duping/macro exploit) can generate
 *    unlimited currency in a short window.
 */
public class EconomyEngine {
    private final Map<String, Double> buyBasePrices = new HashMap<String, Double>();
    private final Map<String, Double> sellBasePrices = new HashMap<String, Double>();
    private final Map<String, Integer> globalSales = new HashMap<String, Integer>();
    private final Map<UUID, Long> playerHourBucket = new HashMap<UUID, Long>();
    private final Map<UUID, Double> playerHourEarnings = new HashMap<UUID, Double>();

    private double buyTax = 0.05;
    private double sellTax = 0.1;
    private double dynamicModifier = 0.001;
    private double minPriceMultiplier = 0.1;
    private double maxHourlyGeneration = 50000.0;
    private int bulkSellThreshold = 64;
    private double bulkSellPenalty = 0.95;

    private boolean dailyDecayEnabled = true;
    private double decayRate = 0.05;
    private LocalTime resetTime = LocalTime.MIDNIGHT;
    private LocalDate lastDecayDate = null;

    public EconomyEngine() {
        this.loadEconomyConfig();
    }

    public void loadEconomyConfig() {
        File file = new File(SmartShop.getInstance().getDataFolder(), "economy.yml");
        if (!file.exists()) {
            SmartShop.getInstance().saveResource("economy.yml", false);
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        this.buyTax = config.getDouble("taxes.buy", 0.05);
        this.sellTax = config.getDouble("taxes.sell", 0.1);
        this.dynamicModifier = config.getDouble("dynamic-pricing.modifier", 0.001);
        this.minPriceMultiplier = config.getDouble("dynamic-pricing.min-price-multiplier", 0.1);
        this.maxHourlyGeneration = config.getDouble("limits.max-hourly-generation", 50000.0);
        this.bulkSellThreshold = config.getInt("limits.bulk-sell-threshold", 64);
        this.bulkSellPenalty = config.getDouble("limits.bulk-sell-penalty", 0.95);
        this.dailyDecayEnabled = config.getBoolean("daily-adjustment.enabled", true);
        this.decayRate = config.getDouble("daily-adjustment.decay-rate", 0.05);
        String resetStr = config.getString("daily-adjustment.reset-time", "00:00");
        try {
            this.resetTime = LocalTime.parse(resetStr);
        } catch (Exception e) {
            this.resetTime = LocalTime.MIDNIGHT;
        }
    }

    /** Called by ShopManager whenever prices.yml is (re)loaded, so dynamic pricing tracks current base prices. */
    public void setBasePrices(Map<String, ShopItem> items) {
        this.buyBasePrices.clear();
        this.sellBasePrices.clear();
        for (ShopItem item : items.values()) {
            this.buyBasePrices.put(item.getId(), item.getBuyPrice());
            this.sellBasePrices.put(item.getId(), item.getSellPrice());
        }
    }

    public double calculateBuyPrice(String itemId, int amount) {
        double base = this.buyBasePrices.getOrDefault(itemId, 10.0);
        double dynamicPrice = this.applyDynamicPricing(itemId, base, false);
        return round2(dynamicPrice * (double) amount * (1.0 + this.buyTax));
    }

    public double calculateSellPrice(String itemId, int amount) {
        double base = this.sellBasePrices.getOrDefault(itemId, 1.0);
        double dynamicPrice = this.applyDynamicPricing(itemId, base, true);
        double bulkPenalty = amount > this.bulkSellThreshold ? this.bulkSellPenalty : 1.0;
        return round2(dynamicPrice * (double) amount * (1.0 - this.sellTax) * bulkPenalty);
    }

    private double applyDynamicPricing(String itemId, double base, boolean selling) {
        int sales = this.globalSales.getOrDefault(itemId, 0);
        if (selling) {
            return Math.max(base * this.minPriceMultiplier, base * Math.exp(-this.dynamicModifier * (double) sales));
        }
        return base * (1.0 + this.dynamicModifier * (double) sales * 0.5);
    }

    public void recordSale(String itemId, int amount) {
        this.globalSales.put(itemId, this.globalSales.getOrDefault(itemId, 0) + amount);
    }

    /** Returns whether depositing `amount` would keep the player under their hourly earnings cap. */
    public boolean canPlayerEarn(UUID playerUUID, double amount) {
        this.rollHourBucket(playerUUID);
        double current = this.playerHourEarnings.getOrDefault(playerUUID, 0.0);
        return current + amount <= this.maxHourlyGeneration;
    }

    /** How much more the player can earn from the shop in the current hour. */
    public double remainingHourlyAllowance(UUID playerUUID) {
        this.rollHourBucket(playerUUID);
        double current = this.playerHourEarnings.getOrDefault(playerUUID, 0.0);
        return Math.max(0.0, this.maxHourlyGeneration - current);
    }

    public void recordEarnings(UUID playerUUID, double amount) {
        this.rollHourBucket(playerUUID);
        this.playerHourEarnings.merge(playerUUID, amount, Double::sum);
    }

    private void rollHourBucket(UUID playerUUID) {
        long bucket = System.currentTimeMillis() / 3_600_000L;
        Long last = this.playerHourBucket.get(playerUUID);
        if (last == null || last != bucket) {
            this.playerHourBucket.put(playerUUID, bucket);
            this.playerHourEarnings.put(playerUUID, 0.0);
        }
    }

    /**
     * Should be scheduled to run periodically (e.g. every few minutes). Once per real-world day,
     * after the configured reset time, global sale counters decay so item prices recover instead
     * of staying crashed at the price floor forever.
     */
    public void tickDailyDecay() {
        if (!this.dailyDecayEnabled) {
            return;
        }
        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();
        if (this.lastDecayDate == null) {
            this.lastDecayDate = today;
            return;
        }
        if (!today.equals(this.lastDecayDate) && !now.isBefore(this.resetTime)) {
            for (Map.Entry<String, Integer> entry : this.globalSales.entrySet()) {
                entry.setValue((int) Math.round(entry.getValue() * (1.0 - this.decayRate)));
            }
            this.lastDecayDate = today;
        }
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public Map<String, Double> getBuyBasePrices() { return this.buyBasePrices; }
    public Map<String, Double> getSellBasePrices() { return this.sellBasePrices; }
    public Map<String, Integer> getGlobalSales() { return this.globalSales; }
}
