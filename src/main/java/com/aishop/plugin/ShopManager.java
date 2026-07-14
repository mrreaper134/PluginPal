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
import java.util.*;
import java.util.stream.Collectors;

/**
 * Owns the shop catalog, all pricing state, YAML persistence, and the
 * actual buy/sell transaction logic (including Vault settlement).
 */
public class ShopManager {

    public enum PendingAction { SET_PRICE, SET_STOCK, SET_MAX_STOCK, SET_FLUCTUATION, SET_DISPLAY_NAME, SET_MATERIAL, SET_BASE_PRICE, SET_PRICE_MODIFIER, SET_ITEM_ID, SET_SALE_MARGIN, SET_FLUCTUATION_RATE }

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
        // Add all vanilla survival items if not already present
        addVanillaItemsIfMissing();

        plugin.getLogger().info("Loaded " + items.size() + " shop items.");
    }

    private void addVanillaItemsIfMissing() {
        Set<String> existingItemIds = items.keySet();
        List<Material> vanillaMaterials = Arrays.stream(Material.values())
                .filter(Material::isItem)
                .collect(Collectors.toList());

        for (Material material : vanillaMaterials) {
            String id = material.name();
            if (!existingItemIds.contains(id)) {
                plugin.getLogger().info("Adding missing vanilla item: " + id);
                // Default values for new items
                double basePrice = getDefaultBasePrice(material);
                int stock = (int) Math.min(material.getMaxStackSize() * 10, 640); // Sensible default stock
                double fluctuationRate = 0.02;
                double sellMargin = 0.7;
                if (material.getMaxStackSize() == 1) { // Tools, weapons, etc.
                    fluctuationRate = 0.04;
                    sellMargin = 0.6;
                }

                ShopItem newItem = new ShopItem(
                        id,
                        ChatColor.translateAlternateColorCodes('&', material.name().replaceAll("_", " ")), // Basic display name
                        material,
                        basePrice,
                        1.0, // Start with default modifier
                        stock,
                        stock, // Max stock same as initial stock
                        fluctuationRate,
                        sellMargin
                );
                items.put(id, newItem);
            }
        }
    }

    // Define default base prices for common items, or use a simple heuristic
    private double getDefaultBasePrice(Material material) {
        switch (material) {
            case STONE, GRANITE, DIORITE, ANDESITE, DEEPSLATE, RAW_IRON, RAW_GOLD, COAL, IRON_INGOT, GOLD_INGOT, DIAMOND, EMERALD, NETHERITE_SCRAP, COPPER_INGOT, RAW_COPPER -> { return 0.1 * material.getMaxStackSize(); }
            case OAK_LOG, SPRUCE_LOG, BIRCH_LOG, JUNGLE_LOG, ACACIA_LOG, DARK_OAK_LOG, MANGROVE_LOG -> { return 0.2 * material.getMaxStackSize(); }
            case IRON_ORE, GOLD_ORE, DIAMOND_ORE, EMERALD_ORE, COAL_ORE, LAPIS_ORE, REDSTONE_ORE, NETHER_QUARTZ_ORE, NETHERITE_ORE -> { return 0.5 * material.getMaxStackSize(); } // Ores are typically more valuable when raw
            case APPLE, CARROT, POTATO, BAKED_POTATO, COOKED_BEEF, COOKED_CHICKEN, COOKED_PORKCHOP, COOKED_MUTTON, COOKED_RABBIT, COOKED_COD, COOKED_SALMON -> { return 0.5 * material.getMaxStackSize(); }
            case WHEAT, SUGAR_CANE, NETHER_WART, SEAGRASS, KELP, SWEET_BERRIES, GLOW_BERRIES, GLOWSTONE_DUST, REDSTONE -> { return 0.1 * material.getMaxStackSize(); }
            case STRING, FEATHER, GUNPOWDER, BONE, LEATHER, RABBIT_HIDE,PAPER, BOOK, MAP, COMPASS, CLOCK, EXPERIENCE_BOTTLE, ENDER_EYE, ENDER_PEARL, FIREWORK_ROCKET, FIREWORK_STAR, SNOWBALL, EGG, CHEST_MINECART, FURNACE_MINECART, HOPPER_MINECART, STORAGE_MINECART, RAIL, POWERED_RAIL, DETECTOR_RAIL, ACTIVATOR_RAIL, TORCH, REDSTONE_TORCH, TORCHFLOWER_SEEDS, TORCHFLOWER -> { return 0.2 * material.getMaxStackSize(); }
            case IRON_SWORD, IRON_AXE, IRON_PICKAXE, IRON_SHOVEL, IRON_HOE, GOLDEN_SWORD, GOLDEN_AXE, GOLDEN_PICKAXE, GOLDEN_SHOVEL, GOLDEN_HOE, DIAMOND_SWORD, DIAMOND_AXE, DIAMOND_PICKAXE, DIAMOND_SHOVEL, DIAMOND_HOE, NETHERITE_SWORD, NETHERITE_AXE, NETHERITE_PICKAXE, NETHERITE_SHOVEL, NETHERITE_HOE, WOODEN_SWORD, WOODEN_AXE, WOODEN_PICKAXE, WOODEN_SHOVEL, WOODEN_HOE, BOW, CROSSBOW, TRIDENT -> { return 1.0 * material.getMaxStackSize(); } // Tools and weapons are more expensive
            case SHIELD, ARMOR_STAND -> { return 5.0 * material.getMaxStackSize(); }
            case GLASS, GLASS_PANE -> { return 0.1 * material.getMaxStackSize(); }
            default -> { return 1.0; } // Default for less common items
        }
    }

    public void reload() {
        pendingEdits.clear();
        load();
    }

    public void save() {
        if (config == null) return;

        // Update the config file with current item states before saving
        ConfigurationSection itemsSection = config.createSection("items");
        for (ShopItem item : items.values()) {
            String path = "items." + item.getId();
            itemsSection.set(item.getId() + ".display-name", item.getDisplayName());
            itemsSection.set(item.getId() + ".material", item.getMaterial().name());
            itemsSection.set(item.getId() + ".base-price", item.getBasePrice());
            itemsSection.set(item.getId() + ".price-modifier", item.getPriceModifier());
            itemsSection.set(item.getId() + ".stock", item.getStock());
            itemsSection.set(item.getId() + ".max-stock", item.getMaxStock());
            itemsSection.set(item.getId() + ".fluctuation-rate", item.getFluctuationRate());
            itemsSection.set(item.getId() + ".sell-margin", item.getSellMargin());
        }

        // Save settings
        config.set("settings.min-modifier", minModifier);
        config.set("settings.max-modifier", maxModifier);
        config.set("settings.decay-rate", decayRate);
        config.set("settings.currency-symbol", currencySymbol);
        config.set("settings.gui-title", ChatColor.stripColor(guiTitle)); // Save raw color codes
        config.set("settings.admin-gui-title", ChatColor.stripColor(adminGuiTitle));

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

    public boolean setDisplayName(String itemId, String name) {
        ShopItem item = items.get(itemId);
        if (item == null) return false;
        item.setDisplayName(name);
        save();
        return true;
    }

    public boolean setMaterial(String itemId, Material material) {
        ShopItem item = items.get(itemId);
        if (item == null || material == null) return false;
        item.setMaterial(material);
        save();
        return true;
    }

    public boolean setBasePriceDirect(String itemId, double basePrice) {
        ShopItem item = items.get(itemId);
        if (item == null || basePrice < 0) return false;
        item.setBasePrice(basePrice);
        save();
        return true;
    }

    public boolean setPriceModifier(String itemId, double priceModifier) {
        ShopItem item = items.get(itemId);
        if (item == null || priceModifier < minModifier || priceModifier > maxModifier) return false;
        item.setPriceModifier(priceModifier);
        save();
        return true;
    }

    public boolean setSellMargin(String itemId, double sellMargin) {
        ShopItem item = items.get(itemId);
        if (item == null || sellMargin <= 0 || sellMargin >= 1) return false;
        item.setSellMargin(sellMargin);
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
    public double getDecayRate() { return decayRate; }
    public Set<String> getVanillaItemIds() {
        return Arrays.stream(Material.values())
                .filter(Material::isItem)
                .map(Material::name)
                .collect(Collectors.toSet());
    }
}
