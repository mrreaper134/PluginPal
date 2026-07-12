package com.lootdrops.crate;

import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * A configurable crate definition: its odds of spawning, its loot table, and its key requirement.
 */
public class CrateType {

    private String id;
    private String displayName;
    private Material icon;
    private int weight;              // chance to be picked relative to other crate types
    private boolean keyRequired;
    private Material keyMaterial;
    private int minItems;
    private int maxItems;
    private final List<LootItem> loot = new ArrayList<>();

    public CrateType(String id, String displayName, Material icon, int weight,
                      boolean keyRequired, Material keyMaterial, int minItems, int maxItems) {
        this.id = id;
        this.displayName = displayName;
        this.icon = icon;
        this.weight = Math.max(1, weight);
        this.keyRequired = keyRequired;
        this.keyMaterial = keyMaterial == null ? Material.TRIPWIRE_HOOK : keyMaterial;
        this.minItems = Math.max(1, minItems);
        this.maxItems = Math.max(this.minItems, maxItems);
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public Material getIcon() {
        return icon;
    }

    public void setIcon(Material icon) {
        this.icon = icon;
    }

    public int getWeight() {
        return weight;
    }

    public void setWeight(int weight) {
        this.weight = Math.max(1, weight);
    }

    public boolean isKeyRequired() {
        return keyRequired;
    }

    public void setKeyRequired(boolean keyRequired) {
        this.keyRequired = keyRequired;
    }

    public Material getKeyMaterial() {
        return keyMaterial;
    }

    public void setKeyMaterial(Material keyMaterial) {
        this.keyMaterial = keyMaterial;
    }

    public int getMinItems() {
        return minItems;
    }

    public void setMinItems(int minItems) {
        this.minItems = Math.max(1, minItems);
        if (this.maxItems < this.minItems) this.maxItems = this.minItems;
    }

    public int getMaxItems() {
        return maxItems;
    }

    public void setMaxItems(int maxItems) {
        this.maxItems = Math.max(this.minItems, maxItems);
    }

    public List<LootItem> getLoot() {
        return loot;
    }

    public void addLoot(LootItem item) {
        loot.add(item);
    }

    public void removeLoot(int index) {
        if (index >= 0 && index < loot.size()) loot.remove(index);
    }

    /**
     * Rolls the number of items to give and picks each via weighted random selection.
     */
    public List<org.bukkit.inventory.ItemStack> rollLoot() {
        List<org.bukkit.inventory.ItemStack> results = new ArrayList<>();
        if (loot.isEmpty()) return results;

        int count = minItems == maxItems
                ? minItems
                : ThreadLocalRandom.current().nextInt(minItems, maxItems + 1);

        int totalWeight = loot.stream().mapToInt(LootItem::getWeight).sum();
        for (int i = 0; i < count; i++) {
            int roll = ThreadLocalRandom.current().nextInt(totalWeight);
            int cumulative = 0;
            for (LootItem li : loot) {
                cumulative += li.getWeight();
                if (roll < cumulative) {
                    results.add(li.roll());
                    break;
                }
            }
        }
        return results;
    }
}
