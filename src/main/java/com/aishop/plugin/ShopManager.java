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
        // Track the player who initiated the edit to know who to prompt
        public final UUID playerUUID;

        public PendingEdit(PendingAction action, String itemId, UUID playerUUID) {
            this.action = action;
            this.itemId = itemId;
            this.playerUUID = playerUUID;
        }
    }

    public enum TxResult { SUCCESS, INSUFFICIENT_FUNDS, INSUFFICIENT_STOCK, ECONOMY_UNAVAILABLE, UNKNOWN_ITEM, INVALID_AMOUNT }

    private final AntiInflationShop plugin;
    private final VaultEconomy economy;
    private final Map<String, ShopItem> items = new LinkedHashMap<>();
    // Store pending edits with player UUID as key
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
            // Fallback if settings section is missing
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
        // Add all vanilla survival items if they aren't already defined
        addVanillaItemsIfMissing();

        plugin.getLogger().info("Loaded " + items.size() + " shop items.");
    }

    private void addVanillaItemsIfMissing() {
        Set<String> existingItemIds = items.keySet();
        List<Material> vanillaMaterials = Arrays.stream(Material.values())
                .filter(Material::isItem) // Only consider actual items
                // Exclude blocks that are not typically traded as items or have obscure uses as items
                // This list is not exhaustive and may need refinement
                .filter(material -> !material.name().endsWith("_WALL") && !material.name().endsWith("_FACE") && !material.name().contains("_SLAB") && !material.name().contains("_STAIRS") && !material.name().endsWith("_BUTTON") && !material.name().endsWith("_PRESSURE_PLATE") && !material.name().endsWith("_TRAPDOOR") && !material.name().endsWith("_HANGING_SIGN") && !material.name().endsWith("_SIGN") && !material.name().endsWith("_BANNER") && !material.name().endsWith("_WALL_BANNER") && !material.name().endsWith("_FLOW") && !material.name().equals("AIR") && !material.name().equals("VOID_AIR") && !material.name().equals("CAVE_AIR") && !material.name().startsWith("SPAWNER") && !material.name().startsWith("COMMAND") && !material.name().startsWith("STRUCTURE") && !material.name().startsWith("JIGSAW") && !material.name().startsWith("DEBUG_STICK") && !material.name().startsWith("LIGHT") && !material.name().startsWith("PLAYER_HEAD") && !material.name().startsWith("PLAYER_WALL_HEAD") && !material.name().equals("BEDROCK"))
                .collect(Collectors.toList());

        for (Material material : vanillaMaterials) {
            String id = material.name();
            if (!existingItemIds.contains(id)) {
                plugin.getLogger().info("Adding missing vanilla item: " + id);
                // Default values for new items, aiming for sensible defaults
                double basePrice = getDefaultBasePrice(material);
                int maxStackSize = material.getMaxStackSize();
                int defaultStock = Math.max(1, Math.min(maxStackSize * 10, 640)); // Sensible default stock
                double fluctuationRate = 0.02;
                double sellMargin = 0.7;

                // Adjustations for specific item types
                if (material.isBlock()) {
                    fluctuationRate = 0.01;
                    sellMargin = 0.8;
                }
                if (material.getMaxStackSize() == 1) { // Tools, weapons, armor, etc.
                    fluctuationRate = material.isEdible() ? 0.03 : 0.05; // More volatile for tools/weapons/rare consumables
                    sellMargin = 0.5;
                }
                if (material.name().contains("ORE") || material.name().contains("INGOT") || material.name().contains("DIAMOND") || material.name().contains("EMERALD") || material.name().contains("NETHERITE")) {
                    fluctuationRate = 0.03;
                    sellMargin = 0.6;
                }

                ShopItem newItem = new ShopItem(
                        id,
                        ChatColor.translateAlternateColorCodes('&', material.name().replace("_", " ")),
                        material,
                        basePrice,
                        1.0,
                        defaultStock, // Initial stock
                        defaultStock, // Max stock same as initial stock
                        fluctuationRate,
                        sellMargin
                );
                items.put(id, newItem);
            }
        }
    }

    // Define default base prices for common items, or use a simple heuristic
    private double getDefaultBasePrice(Material material) {
        // Basic price heuristic based on material type and max stack size
        double materialValue = 0.1; // Default value per item
        String name = material.name();

        if (name.contains("DIAMOND") || name.contains("EMERALD") || name.contains("NETHERITE")) materialValue = 5.0;
        else if (name.contains("GOLD") || name.contains("IRON")) materialValue = 1.0;
        else if (name.contains("COPPER")) materialValue = 0.5;
        else if (name.contains("COAL") || name.contains("LAPIS") || name.contains("REDSTONE")) materialValue = 0.3;
        else if (name.contains("ORE")) materialValue = 0.8;
        else if (name.contains("LOG") || name.contains("WOOD")) materialValue = 0.2;
        else if (name.contains("SWORD") || name.contains("PICKAXE") || name.contains("AXE") || name.contains("SHOVEL") || name.contains("HOE")) materialValue = 2.0;
        else if (name.contains("ARMOR")) materialValue = 3.0;
        else if (name.contains("FOOD") || name.contains("CROP") || name.contains("SEEDS") || material.isEdible()) materialValue = 0.15; // Adjusted for edible items too
        else if (name.contains("STONE") || name.contains("DIRT") || name.contains("SAND") || name.contains("GRAVEL")) materialValue = 0.05;

        // Adjust for stackability
        return materialValue * material.getMaxStackSize();
    }

    public void reload() {
        pendingEdits.clear(); // Clear any pending edits when reloading
        load();
    }

    public void save() {
        if (config == null || configFile == null) return;

        // Ensure the "items" section exists, create if not
        if (!config.contains("items")) {
            config.createSection("items");
        }
        ConfigurationSection itemsSection = config.getConfigurationSection("items");
        itemsSection.clear(); // Clear existing items to prevent outdated entries

        for (ShopItem item : items.values()) {
            String path = item.getId();
            itemsSection.set(path + ".display-name", item.getDisplayName());
            itemsSection.set(path + ".material", item.getMaterial().name());
            itemsSection.set(path + ".base-price", item.getBasePrice());
            itemsSection.set(path + ".price-modifier", item.getPriceModifier());
            itemsSection.set(path + ".stock", item.getStock());
            itemsSection.set(path + ".max-stock", item.getMaxStock());
            itemsSection.set(path + ".fluctuation-rate", item.getFluctuationRate());
            itemsSection.set(path + ".sell-margin", item.getSellMargin());
        }

        // Save settings
        config.set("settings.min-modifier", minModifier);
        config.set("settings.max-modifier", maxModifier);
        config.set("settings.decay-rate", decayRate);
        config.set("settings.currency-symbol", currencySymbol);
        // Save raw color codes, ensure they are not stripped implicitly
        config.set("settings.gui-title", getRawGuiTitle());
        config.set("settings.admin-gui-title", getRawAdminGuiTitle());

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

        // Perform transaction directly here to ensure atomicity if possible
        if (!economy.withdraw(player, total)) return TxResult.INSUFFICIENT_FUNDS; // Should not happen if economy.has checked, but for safety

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

        // Check if shop can absorb the full amount
        if (item.getStock() + amount > item.getMaxStock()) {
            // Shop cannot absorb more than max stock; clamp the sell amount
            amount = item.getMaxStock() - item.getStock();
            if (amount <= 0) return TxResult.INSUFFICIENT_STOCK; // Shop is already full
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
        // The inventory contents are updated in-place, but calling updateInventory() might help some older versions or specific scenarios.
        player.getInventory().// updateInventory(); // This call is often optional and can cause issues in async contexts if not handled carefully. Removing for now.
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
        // Pass player's UUID to the PendingEdit constructor
        pendingEdits.put(player.getUniqueId(), new PendingEdit(action, itemId, player.getUniqueId()));
    }

    public PendingEdit consumePendingEdit(Player player) {
        // Retrieve and remove the pending edit for the player
        return pendingEdits.remove(player.getUniqueId());
    }

    public boolean hasPendingEdit(Player player) {
        return pendingEdits.containsKey(player.getUniqueId());
    }

    // Method to check if a specific player has a pending edit
    public PendingEdit getPendingEditForPlayer(UUID playerUUID) {
        return pendingEdits.get(playerUUID);
    }

    // ---------------- Direct admin setters (used by commands + chat input) ----------------

    public boolean setBasePrice(String itemId, double price) {
        ShopItem item = items.get(itemId);
        if (item == null || price < 0) return false;
        item.setBasePrice(price);
        save(); // Save immediately after change
        return true;
    }

    public boolean setStock(String itemId, int stock) {
        ShopItem item = items.get(itemId);
        if (item == null || stock < 0) return false;
        item.setStock(Math.min(stock, item.getMaxStock())); // Ensure stock does not exceed max stock
        save();
        return true;
    }

    public boolean setMaxStock(String itemId, int maxStock) {
        ShopItem item = items.get(itemId);
        if (item == null || maxStock < 0) return false;
        item.setMaxStock(maxStock);
        if (item.getStock() > maxStock) item.setStock(maxStock); // Adjust current stock if it exceeds new max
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
        // Prevent setting to a non-item material if possible
        if (!material.isItem()) {
           plugin.getLogger().warning("Attempted to set item material to non-item: " + material.name() + " for " + itemId);
           return false;
        }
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
        // Sell margin should be positive and reasonably less than 1 to ensure shop profit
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

    // Provides the raw, uncolored title strings to be saved to config
    public String getRawGuiTitle() { 
        return ChatColor.stripColor(guiTitle);
    }
    public String getRawAdminGuiTitle() {
        return ChatColor.stripColor(adminGuiTitle);
    }

    public Set<String> getVanillaItemIds() {
        return Arrays.stream(Material.values())
                .filter(Material::isItem)
                .map(Material::name)
                .collect(Collectors.toSet());
    }
    
    // Getter for the plugin instance
    public AntiInflationShop getPlugin() {
        return this.plugin;
    }
}
