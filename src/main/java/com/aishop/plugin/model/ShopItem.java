package com.aishop.plugin.model;

import org.bukkit.Material;

/**
 * Represents a single tradable item in the Anti-Inflation Shop.
 *
 * Pricing model (per-unit compounding):
 *   buyPrice(1)  = basePrice * priceModifier
 *   sellPrice(1) = buyPrice(1) * sellMargin
 *
 * On every unit bought:  priceModifier *= (1 + fluctuationRate)
 * On every unit sold:    priceModifier *= (1 - fluctuationRate)
 *
 * priceModifier is clamped to [minModifier, maxModifier] (set globally).
 * Stock is clamped to [0, maxStock].
 */
public class ShopItem {

    private final String id;
    private String displayName;
    private Material material;
    private double basePrice;
    private double priceModifier;
    private int stock;
    private int maxStock;
    private double fluctuationRate;
    private double sellMargin;

    public ShopItem(String id, String displayName, Material material, double basePrice,
                     double priceModifier, int stock, int maxStock,
                     double fluctuationRate, double sellMargin) {
        this.id = id;
        this.displayName = displayName;
        this.material = material;
        this.basePrice = basePrice;
        this.priceModifier = priceModifier;
        this.stock = stock;
        this.maxStock = maxStock;
        this.fluctuationRate = fluctuationRate;
        this.sellMargin = sellMargin;
    }

    // ---------------- Pricing math ----------------

    /** Current per-unit buy price (what a player pays the shop). */
    public double getCurrentBuyPrice() {
        return round(basePrice * priceModifier);
    }

    /** Current per-unit sell price (what a player receives from the shop). */
    public double getCurrentSellPrice() {
        return round(getCurrentBuyPrice() * sellMargin);
    }

    /** Total cost to buy `amount` units, compounding the modifier as stock depletes. */
    public double quoteBuyTotal(int amount) {
        double modifier = priceModifier;
        double total = 0;
        for (int i = 0; i < amount; i++) {
            total += basePrice * modifier;
            modifier *= (1 + fluctuationRate);
        }
        return round(total);
    }

    /** Total payout for selling `amount` units, compounding the modifier downward. */
    public double quoteSellTotal(int amount) {
        double modifier = priceModifier;
        double total = 0;
        for (int i = 0; i < amount; i++) {
            total += basePrice * modifier * sellMargin;
            modifier *= (1 - fluctuationRate);
        }
        return round(total);
    }

    /** Apply the effect of a purchase: depletes stock, raises price. */
    public void applyBuy(int amount, double minModifier, double maxModifier) {
        for (int i = 0; i < amount; i++) {
            priceModifier *= (1 + fluctuationRate);
        }
        priceModifier = clamp(priceModifier, minModifier, maxModifier);
        stock = Math.max(0, stock - amount);
    }

    /** Apply the effect of a sale to the shop: increases stock, lowers price. */
    public void applySell(int amount, double minModifier, double maxModifier) {
        for (int i = 0; i < amount; i++) {
            priceModifier *= (1 - fluctuationRate);
        }
        priceModifier = clamp(priceModifier, minModifier, maxModifier);
        stock = Math.min(maxStock, stock + amount);
    }

    /** Slowly pulls the modifier back toward 1.0 to simulate market self-correction. */
    public void decayTowardBase(double decayRate, double minModifier, double maxModifier) {
        double diff = 1.0 - priceModifier;
        priceModifier += diff * decayRate;
        priceModifier = clamp(priceModifier, minModifier, maxModifier);
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    private static double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    // ---------------- Getters / Setters ----------------

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public Material getMaterial() { return material; }
    public void setMaterial(Material material) { this.material = material; }
    public double getBasePrice() { return basePrice; }
    public void setBasePrice(double basePrice) { this.basePrice = basePrice; }
    public double getPriceModifier() { return priceModifier; }
    public void setPriceModifier(double priceModifier) { this.priceModifier = priceModifier; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
    public int getMaxStock() { return maxStock; }
    public void setMaxStock(int maxStock) { this.maxStock = maxStock; }
    public double getFluctuationRate() { return fluctuationRate; }
    public void setFluctuationRate(double fluctuationRate) { this.fluctuationRate = fluctuationRate; }
    public double getSellMargin() { return sellMargin; }
    public void setSellMargin(double sellMargin) { this.sellMargin = sellMargin; }
}
