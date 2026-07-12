package com.lootdrops.crate;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * A single possible drop inside a crate's loot table.
 */
public class LootItem {

    private Material material;
    private int minAmount;
    private int maxAmount;
    private int weight;
    private String displayName; // nullable
    private List<String> lore;  // nullable

    public LootItem(Material material, int minAmount, int maxAmount, int weight, String displayName, List<String> lore) {
        this.material = material;
        this.minAmount = Math.max(1, minAmount);
        this.maxAmount = Math.max(this.minAmount, maxAmount);
        this.weight = Math.max(1, weight);
        this.displayName = displayName;
        this.lore = lore == null ? new ArrayList<>() : lore;
    }

    public Material getMaterial() {
        return material;
    }

    public void setMaterial(Material material) {
        this.material = material;
    }

    public int getMinAmount() {
        return minAmount;
    }

    public void setMinAmount(int minAmount) {
        this.minAmount = Math.max(1, minAmount);
        if (this.maxAmount < this.minAmount) this.maxAmount = this.minAmount;
    }

    public int getMaxAmount() {
        return maxAmount;
    }

    public void setMaxAmount(int maxAmount) {
        this.maxAmount = Math.max(this.minAmount, maxAmount);
    }

    public int getWeight() {
        return weight;
    }

    public void setWeight(int weight) {
        this.weight = Math.max(1, weight);
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public List<String> getLore() {
        return lore;
    }

    public void setLore(List<String> lore) {
        this.lore = lore;
    }

    /**
     * Rolls a random amount within [minAmount, maxAmount] and builds the ItemStack.
     */
    public ItemStack roll() {
        int amount = minAmount == maxAmount
                ? minAmount
                : ThreadLocalRandom.current().nextInt(minAmount, maxAmount + 1);
        amount = Math.max(1, Math.min(amount, material.getMaxStackSize() * 4));

        ItemStack stack = new ItemStack(material, amount);
        if ((displayName != null && !displayName.isBlank()) || (lore != null && !lore.isEmpty())) {
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                if (displayName != null && !displayName.isBlank()) {
                    meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', displayName));
                }
                if (lore != null && !lore.isEmpty()) {
                    meta.setLore(lore.stream()
                            .map(l -> ChatColor.translateAlternateColorCodes('&', l))
                            .collect(Collectors.toList()));
                }
                stack.setItemMeta(meta);
            }
        }
        return stack;
    }

    public String describe() {
        String name = displayName != null && !displayName.isBlank()
                ? ChatColor.translateAlternateColorCodes('&', displayName)
                : material.name();
        String amt = minAmount == maxAmount ? String.valueOf(minAmount) : minAmount + "-" + maxAmount;
        return name + ChatColor.GRAY + " x" + amt + " (w:" + weight + ")";
    }
}
