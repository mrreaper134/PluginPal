package com.aishop.plugin.gui;

import com.aishop.plugin.ShopManager;
import com.aishop.plugin.model.ShopItem;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Comparator;

/**
 * The main browsing/trading GUI shown to players via /shop.
 * Left-click  = buy 1     Shift-left-click  = buy 10
 * Right-click = sell 1    Shift-right-click = sell 10
 */
public class ShopGUI implements InventoryHolder {

    private static final int MAX_VISIBLE_ITEMS_PER_ROW = 9;
    private static final int BOTTOM_ROW_SIZE = 9;
    private static final int ITEM_DISPLAY_ROWS = 5; // Allows for 5 rows of items
    private static final int TOTAL_INVENTORY_SIZE = (ITEM_DISPLAY_ROWS * MAX_VISIBLE_ITEMS_PER_ROW) + BOTTOM_ROW_SIZE;

    private final ShopManager shopManager;
    private final Inventory inventory;
    private final Map<Integer, String> slotToItemId = new LinkedHashMap<>();

    public ShopGUI(ShopManager shopManager) {
        this.shopManager = shopManager;
        this.inventory = Bukkit.createInventory(this, TOTAL_INVENTORY_SIZE, shopManager.getGuiTitle());
        build();
    }

    private void build() {
        inventory.clear();
        slotToItemId.clear();

        int currentSlot = 0;
        // Fetch and sort items alphabetically for consistent GUI layout
        List<ShopItem> sortedItems = new ArrayList<>(shopManager.getItems().values());
        sortedItems.sort(Comparator.comparing(ShopItem::getId, String::compareToIgnoreCase));

        List<Material> excludedMaterials = Arrays.asList(
            Material.COMMAND_BLOCK, Material.CHAIN_COMMAND_BLOCK, Material.REPEATING_COMMAND_BLOCK, Material.COMMAND_BLOCK_MINECART,
            Material.STRUCTURE_BLOCK, Material.STRUCTURE_VOID, Material.JIGSAW, Material.BONE_BLOCK,
            Material.PLAYER_HEAD, Material.PLAYER_WALL_HEAD,
            Material.BEDROCK, Material.END_PORTAL, Material.END_GATEWAY, Material.COMMAND_SUBOBJECTIVE,
            Material.DEBUG_STICK, Material.LIGHT, Material.LIGHT_BLOCK
        );

        for (ShopItem item : sortedItems) {
            // Check if we have filled the item display area
            if (currentSlot >= ITEM_DISPLAY_ROWS * MAX_VISIBLE_ITEMS_PER_ROW) break;

            Material material = item.getMaterial();
            if (material == null || material == Material.AIR || excludedMaterials.contains(material)) {
                 shopManager.plugin.getLogger().warning("Skipping shop item '" + item.getId() + "' due to invalid material: " + (material == null ? "null" : material.name()));
                continue;
            }

            ItemStack displayStack = new ItemStack(material);
            ItemMeta meta = displayStack.getItemMeta();

            if (meta != null) {
                meta.setDisplayName(item.getDisplayName()); // Already colorized by ShopManager if set
                String currency = shopManager.getCurrencySymbol();
                List<String> lore = new ArrayList<>();

                // Display current buy and sell prices
                lore.add(ChatColor.GRAY + "Buy Earlier: " + ChatColor.GREEN + currency + String.format("%.2f", item.getCurrentBuyPrice()) + ChatColor.GRAY + " / unit");
                lore.add(ChatColor.GRAY + "Sell Later: " + ChatColor.GOLD + currency + String.format("%.2f", item.getCurrentSellPrice()) + ChatColor.GRAY + " / unit");
                lore.add(""); // Spacer

                // Stock information with color coding
                int currentStock = item.getStock();
                int maxStock = item.getMaxStock();
                String stockString;
                if (currentStock <= 0) {
                    stockString = ChatColor.RED.toString() + "OUT OF STOCK";
                } else if (currentStock <= maxStock * 0.1) {
                    stockString = ChatColor.RED.toString() + currentStock + "/" + maxStock;
                } else if (currentStock <= maxStock * 0.3) {
                    stockString = ChatColor.YELLOW.toString() + currentStock + "/" + maxStock;
                } else {
                    stockString = ChatColor.WHITE.toString() + currentStock + "/" + maxStock;
                }
                lore.add(ChatColor.GRAY + "Stock: " + stockString);
                lore.add(""); // Spacer

                // Action information - make it concise and clear
                lore.add(ChatColor.YELLOW.toString() + "[" + ChatColor.WHITE + "Click" + ChatColor.YELLOW + "] Buy 1");
                lore.add(ChatColor.YELLOW.toString() + "[" + ChatColor.WHITE + "Shift+Click" + ChatColor.YELLOW + "] Buy 10");
                lore.add(ChatColor.YELLOW.toString() + "[" + ChatColor.AQUA + "Right-Click" + ChatColor.YELLOW + "] Sell 1");
                lore.add(ChatColor.YELLOW.toString() + "[" + ChatColor.AQUA + "Shift+Right-Click" + ChatColor.YELLOW + "] Sell 10");

                // --- Advanced UI/UX Features ---
                // Placeholder for potential particle effects or visual cues
                // Example: If player has enough money for one unit, add a glowing effect
                // (Requires sophisticated handling, may be too complex for standard GUI update)

                // Use Persistent Data Container to mark items for specific GUI actions or info
                PersistentDataContainer pdc = meta.getPersistentDataContainer();
                // Example: Mark item for buy action
                pdc.set(new org.bukkit.NamespacedKey(shopManager.plugin, "item_id"), PersistentDataType.STRING, item.getId());

                meta.setLore(lore);
                displayStack.setItemMeta(meta);
            }
            inventory.setItem(currentSlot, displayStack);
            slotToItemId.put(currentSlot, item.getId());
            currentSlot++;
        }

        // Pad remaining item slots with a neutral filler
        while (currentSlot < ITEM_DISPLAY_ROWS * MAX_VISIBLE_ITEMS_PER_ROW) {
            inventory.setItem(currentSlot, createFillerItem(Material.GRAY_STAINED_GLASS_PANE, " "));
            slotToItemId.put(currentSlot, null);
            currentSlot++;
        }

        // Bottom row controls
        ItemStack closeBtn = createButton(Material.BARRIER, ChatColor.RED + "Close");
        inventory.setItem(TOTAL_INVENTORY_SIZE - 1, closeBtn); // Far right

        ItemStack refreshBtn = createButton(Material.CLOCK, ChatColor.AQUA + "Refresh Prices");
        inventory.setItem(ITEM_DISPLAY_ROWS * MAX_VISIBLE_ITEMS_PER_ROW, refreshBtn); // Far left of bottom row

        // Fill remaining bottom row slots with filler
        for (int i = 1; i < BOTTOM_ROW_SIZE; i++) {
             if (inventory.getItem(ITEM_DISPLAY_ROWS * MAX_VISIBLE_ITEMS_PER_ROW + i) == null) {
                 inventory.setItem(ITEM_DISPLAY_ROWS * MAX_VISIBLE_ITEMS_PER_ROW + i, createFillerItem(Material.GRAY_STAINED_GLASS_PANE, " "));
             }
        }
    }

    // Helper to create named item stacks for buttons
    private ItemStack createButton(Material mat, String name) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.getPersistentDataContainer().set(new org.bukkit.NamespacedKey(shopManager.plugin, "gui_button"), PersistentDataType.BYTE, (byte)1);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    // Helper to create styled filler items
    private ItemStack createFillerItem(Material mat, String name) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.getPersistentDataContainer().set(new org.bukkit.NamespacedKey(shopManager.plugin, "gui_filler"), PersistentDataType.BYTE, (byte)1);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    /** Returns the item id represented at the given slot, or null if it's a control/empty slot. */
    public String getItemIdAt(int slot) {
        return slotToItemId.get(slot);
    }

    public void refresh() {
        // Simply rebuild the inventory to reflect current states
        build();
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
