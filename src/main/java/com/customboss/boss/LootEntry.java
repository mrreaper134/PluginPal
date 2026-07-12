package com.customboss.boss;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

/**
 * A single loot table entry: an item plus the percentage chance (0-100) it drops.
 */
public class LootEntry {

    private ItemStack item;
    private double chance;

    public LootEntry(ItemStack item, double chance) {
        this.item = item;
        this.chance = chance;
    }

    public ItemStack getItem() {
        return item;
    }

    public void setItem(ItemStack item) {
        this.item = item;
    }

    public double getChance() {
        return chance;
    }

    public void setChance(double chance) {
        this.chance = chance;
    }

    public void save(ConfigurationSection section) {
        section.set("item", item);
        section.set("chance", chance);
    }

    public static LootEntry load(ConfigurationSection section) {
        ItemStack item = section.getItemStack("item");
        double chance = section.getDouble("chance", 100.0);
        if (item == null) return null;
        return new LootEntry(item, chance);
    }
}
