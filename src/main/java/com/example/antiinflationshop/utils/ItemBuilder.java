package com.example.antiinflationshop.utils;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.enchantments.Enchantment;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// Basic Item Builder class for creating ItemStacks
public class ItemBuilder {

    private final ItemStack itemStack;
    private final ItemMeta itemMeta;

    public ItemBuilder(Material material) {
        this.itemStack = new ItemStack(material);
        this.itemMeta = itemStack.getItemMeta();
    }

    public ItemBuilder setDisplayName(String displayName) {
        itemMeta.setDisplayName(displayName);
        return this;
    }

    public ItemBuilder addLore(String lore) {
        List<String> loreList = itemMeta.hasLore() ? itemMeta.getLore() : new ArrayList<>();
        loreList.add(lore);
        itemMeta.setLore(loreList);
        return this;
    }

    public ItemBuilder setLore(List<String> loreList) {
        itemMeta.setLore(loreList);
        return this;
    }

    // Add other common ItemStack functionalities as needed
    public ItemBuilder setAmount(int amount) {
        itemStack.setAmount(amount);
        return this;
    }

    public ItemBuilder addEnchantment(Enchantment enchantment, int level) {
        itemMeta.addEnchant(enchantment, level, true);
        return this;
    }

    public ItemStack build() {
        itemStack.setItemMeta(itemMeta);
        return itemStack;
    }
}
