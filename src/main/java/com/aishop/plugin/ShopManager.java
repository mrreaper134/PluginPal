package com.aishop.plugin;

import com.aishop.plugin.economy.VaultEconomy;
import com.aishop.plugin.model.ShopItem;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Owns the shop catalog, all pricing state, YAML persistence, and the
 * actual buy/sell transaction logic (including Vault settlement).
 */
public class ShopManager {

    public enum PendingAction { SET_PRICE, SET_STOCK, SET_MAX_STOCK, SET_FLUCTUATION }

    public static class PendingEdit {
        public final PendingAction action;
        public final String itemId;
        public PendingEdit(PendingAction action, String itemId) {
            this.action = action;
            this.itemId = itemId;
        }
    }

    public enum TxResult { SUCCESS, INSUFFICIENT_FUNDS, INSUFFICIENT_STOCK, ECONOMY_UNAVAILABLE, UNKNOWN_ITEM, INVALID_AMOUNT }

    private final AntiInflationShop plugin;
    private final VaultEconomy economy;
    private final Map<String, ShopItem> items = new LinkedHashMap<>();
    private final Map<UUID, PendingEdit> pendingEdits = new LinkedHashMap<>();

    private File configFile;
    private FileConfiguration config;

    private double minModifier;
    private double maxModifier;
    private double decayRate;
    private String currencySymbol;
    private String guiTitle;
    private String adminGuiTitle;

    public ShopManager(AntiInflationShop plugin, VaultEconomy economy) {
        this.plugin = plugin;
        this.economy = economy;
    }

    // ---------------- Persistence ----------------

    public void load() {
        configFile = new File(plugin.getDataFolder(), "config.yml");
        if (!configFile.exists()) {
            plugin.saveResource("config.yml", false);
        }
        config = YamlConfiguration.loadConfiguration(configFile);

        ConfigurationSection settings = config.getConfigurationSection("settings");
        if (settings != null) {
            minModifier = settings.getDouble("min-modifier", 0.25);
            maxModifier = settings.getDouble("max-modifier", 4.0);
            decayRate = settings.getDouble("decay-rate", 0.02);
            currencySymbol = settings.getString("currency-symbol", "$");
            guiTitle = ChatColor.translateAlternateColorCodes('&',
                    settings.getString("gui-title", "&2&lShop"));
            adminGuiTitle = ChatColor.translateAlternateColorCodes('&',
                    settings.getString("admin-gui-title", "&4&lShop Admin"));
        } else {
            minModifier = 0.25;
            maxModifier = 4.0;
            decayRate = 0.02;
            currencySymbol = "$";
            guiTitle = ChatColor.GREEN + "" + ChatColor.BOLD + "Shop";
            adminGuiTitle = ChatColor.RED + "" + ChatColor.BOLD + "Shop Admin";
        }

        items.clear();
        ConfigurationSection itemsSection = config.getConfigurationSection("items");
        if (itemsSection != null) {
            for (String id : itemsSection.getKeys(false)) {
                ConfigurationSection s = itemsSection.getConfigurationSection(id);
                if (s == null) continue;
                Material mat = Material.matchMaterial(s.getString("material", id));
                if (mat == null) {
                    plugin.getLogger().warning("Unknown material for item '" + id + "', skipping.");
                    continue;
                }
                ShopItem item = new ShopItem(
                        id,
                        ChatColor.translateAlternateColorCodes('&', s.getString("display-name", id)),
                        mat,
                        s.getDouble("base-price", 1.0),
                        s.getDouble("price-modifier", 1.0),
                        s.getInt("stock", 64),
                        s.getInt("max-stock", 64),
                        s.getDouble("fluctuation-rate", 0.02),
                        s.getDouble("sell-margin", 0.7)
                );
                items.put(id, item);
            }
        }
        plugin.getLogger().info("Loaded " + items.size() + " shop items.");
    }

    public void reload() {
        pendingEdits.clear();
        load();
    }

    public void save() {
        if (config == null) return;
        for (ShopItem item : items.values()) {
            String path = "items." + item.getId();
            config.set(path + ".display-name", item.getDisplayName());
            config.set(path + ".material", item.getMaterial().name());
            config.set(path + ".base-price", item.getBasePrice());
            config.set(path + ".price-modifier", item.getPriceModifier());
            config.set(path + ".stock", item.getStock());
            config.set(path + ".max-stock", item.getMaxStock());
            config.set(path + ".fluctuation-rate", item.getFluctuationRate());
            config.set(path + ".sell-margin", item.getSellMargin());
        }
        try {
            config.save(configFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save shop config: " + e.getMessage());
        }
    }

    // ---------------- Decay task (anti-inflation self-correction) ----------------

    public void runDecayTick() {
        for (ShopItem item : items.values()) {
            item.decayTowardBase(decayRate, minModifier, maxModifier);
        }
    }

    // ---------------- Transactions ----------------

    public TxResult buy(Player player, String itemId, int amount) {
        if (amount <= 0) return TxResult.INVALID_AMOUNT;
        ShopItem item = items.get(itemId);
        if (item == null) return TxResult.UNKNOWN_ITEM;
        if (!economy.isReady()) return TxResult.ECONOMY_UNAVAILABLE;
        if (item.getStock() < amount) return TxResult.INSUFFICIENT_STOCK;

        double total = item.quoteBuyTotal(amount);
        if (!economy.has(player, total)) return TxResult.INSUFFICIENT_FUNDS;

        if (!economy.withdraw(player, total)) return TxResult.INSUFFICIENT_FUNDS;

        item.applyBuy(amount, minModifier, maxModifier);
        giveItems(player, item.getMaterial(), amount);
        return TxResult.SUCCESS;
    }

    public TxResult sell(Player player, String itemId, int amount) {
        if (amount <= 0) return TxResult.INVALID_AMOUNT;
        ShopItem item = items.get(itemId);
        if (item == null) return TxResult.UNKNOWN_ITEM;
        if (!economy.isReady()) return TxResult.ECONOMY_UNAVAILABLE;

        int have = countMaterial(player, item.getMaterial());
        if (have < amount) return TxResult.INSUFFICIENT_STOCK; // reused: means "not enough items"

        if (item.getStock() + amount > item.getMaxStock()) {
            // shop cannot absorb more than max stock; clamp the sell amount
            amount = item.getMaxStock() - item.getStock();
            if (amount <= 0) return TxResult.INSUFFICIENT_STOCK;
        }

        double total = item.quoteSellTotal(amount);
        removeItems(player, item.getMaterial(), amount);
        item.applySell(amount, minModifier, maxModifier);
        economy.deposit(player, total);
        return TxResult.SUCCESS;
    }

    private void giveItems(Player player, Material material, int amount) {
        int maxStack = material.getMaxStackSize();
        int remaining = amount;
        while (remaining > 0) {
            int stack = Math.min(maxStack, remaining);
            player.getInventory().addItem(new org.bukkit.inventory.ItemStack(material, stack));
            remaining -= stack;
        }
    }

    private void removeItems(Player player, Material material, int amount) {
        int remaining = amount;
        org.bukkit.inventory.ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length && remaining > 0; i++) {
            org.bukkit.inventory.ItemStack stack = contents[i];
            if (stack != null && stack.getType() == material) {
                int take = Math.min(stack.getAmount(), remaining);
                stack.setAmount(stack.getAmount() - take);
                remaining -= take;
                if (stack.getAmount() <= 0) {
                    player.getInventory().setItem(i, null);
                } else {
                    player.getInventory().setItem(i, stack);
                }
            }
        }
    }

    private int countMaterial(Player player, Material material) {
        int count = 0;
        for (org.bukkit.inventory.ItemStack stack : player.getInventory().getContents()) {
            if (stack != null && stack.getType() == material) {
                count += stack.getAmount();
            }
        }
        return count;
    }

    // ---------------- Admin edit flow ----------------

    public void setPendingEdit(Player player, PendingAction action, String itemId) {
        pendingEdits.put(player.getUniqueId(), new PendingEdit(action, itemId));
    }

    public PendingEdit consumePendingEdit(Player player) {
        return pendingEdits.remove(player.getUniqueId());
    }

    public boolean hasPendingEdit(Player player) {
        return pendingEdits.containsKey(player.getUniqueId());
    }

    // ---------------- Direct admin setters (used by commands + chat input) ----------------

    public boolean setBasePrice(String itemId, double price) {
        ShopItem item = items.get(itemId);
        if (item == null || price < 0) return false;
        item.setBasePrice(price);
        save();
        return true;
    }

    public boolean setStock(String itemId, int stock) {
        ShopItem item = items.get(itemId);
        if (item == null || stock < 0) return false;
        item.setStock(Math.min(stock, item.getMaxStock()));
        save();
        return true;
    }

    public boolean setMaxStock(String itemId, int maxStock) {
        ShopItem item = items.get(itemId);
        if (item == null || maxStock < 0) return false;
        item.setMaxStock(maxStock);
        if (item.getStock() > maxStock) item.setStock(maxStock);
        save();
        return true;
    }

    public boolean setFluctuationRate(String itemId, double rate) {
        ShopItem item = items.get(itemId);
        if (item == null || rate < 0 || rate > 1) return false;
        item.setFluctuationRate(rate);
        save();
        return true;
    }

    // ---------------- Getters ----------------

    public Map<String, ShopItem> getItems() { return items; }
    public ShopItem getItem(String id) { return items.get(id); }
    public double getMinModifier() { return minModifier; }
    public double getMaxModifier() { return maxModifier; }
    public String getCurrencySymbol() { return currencySymbol; }
    public String getGuiTitle() { return guiTitle; }
    public String getAdminGuiTitle() { return adminGuiTitle; }
    public VaultEconomy getEconomy() { return economy; }
}
