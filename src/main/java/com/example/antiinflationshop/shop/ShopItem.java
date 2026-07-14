package com.example.antiinflationshop.shop;

import com.example.antiinflationshop.AntiInflationShop;
import org.bukkit.Material;

public class ShopItem {

    private final Material material;
    private double basePrice;
    private int stockLimit;
    private double currentModifier;

    public ShopItem(Material material, double basePrice, int stockLimit, double currentModifier) {
        this.material = material;
        this.basePrice = basePrice;
        this.stockLimit = stockLimit;
        this.currentModifier = currentModifier;
    }

    public Material getMaterial() {
        return material;
    }

    public double getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(double basePrice) {
        this.basePrice = basePrice;
    }

    public int getStockLimit() {
        return stockLimit;
    }

    public void setStockLimit(int stockLimit) {
        this.stockLimit = stockLimit;
    }

    public double getCurrentModifier() {
        return currentModifier;
    }

    public void setCurrentModifier(double currentModifier) {
        this.currentModifier = currentModifier;
    }

    // Calculates the current dynamic price
    public double getDynamicPrice() {
        // Basic dynamic pricing: Base price adjusted by modifier
        // More complex logic could involve stock levels, time of day, player count, etc.
        return basePrice * currentModifier;
    }
}
