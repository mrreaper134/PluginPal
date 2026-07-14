package com.aishop.plugin.gui;

import com.aishop.plugin.ShopManager;
import com.aishop.plugin.model.ShopItem;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.profile.PlayerTextures;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Admin configuration GUI (permission: aishop.admin).
 * Left-click   an item -> prompts in chat for a new BASE PRICE
 * Right-click  an item -> prompts in chat for a new STOCK amount
 * Shift+Right  an item -> prompts in chat for a new MAX STOCK
 * Shift+Left   an item -> prompts in chat for a new FLUCTUATION RATE
 */
public class AdminGUI implements InventoryHolder {

    // Calculate size dynamically if preferred, or keep fixed and pad.
    // For simplicity, let's calculate available slots and pad.
    private static final int ITEM_SLOT_AREA_SIZE = 45; // 5 rows of 9 slots
    private static final int CONTROLS_OFFSET = 45; // First slot of the bottom row
    private static final int TOTAL_SIZE = 54; // Always 6 rows of 9

    private final ShopManager shopManager;
    private final Inventory inventory;
    private final Map<Integer, String> slotToItemId = new LinkedHashMap<>();

    public AdminGUI(ShopManager shopManager) {
        this.shopManager = shopManager;
        this.inventory = Bukkit.createInventory(this, TOTAL_SIZE, shopManager.getAdminGuiTitle());
        build();
    }

    private void build() {
        inventory.clear();
        slotToItemId.clear();

        int slot = 0;
        // Fetch and sort items alphabetically for consistent GUI layout
        List<ShopItem> sortedItems = new ArrayList<>(shopManager.getItems().values());
        // Sort primarily by item ID, then by display name as a fallback
        sortedItems.sort(Comparator.comparing(ShopItem::getId, String::compareToIgnoreCase));

        List<Material> excludedMaterials = Arrays.asList(
            Material.COMMAND_BLOCK, Material.CHAIN_COMMAND_BLOCK, Material.REPEATING_COMMAND_BLOCK, Material.COMMAND_BLOCK_MINECART,
            Material.STRUCTURE_BLOCK, Material.STRUCTURE_VOID, Material.JIGSAW, Material.BONE_BLOCK,
            Material.PLAYER_HEAD, Material.PLAYER_WALL_HEAD, // Avoid recursion with player heads
            Material.BEDROCK, Material.END_PORTAL, Material.END_GATEWAY, Material.COMMAND_SUBOBJECTIVE,
            Material.DEBUG_STICK, Material.LIGHT, Material.LIGHT_BLOCK
            // Add more materials that might cause issues or are not intended for shop
        );

        for (ShopItem item : sortedItems) {
            // Ensure we don't go past the item display area
            if (slot >= CONTROLS_OFFSET) break;

            Material material = item.getMaterial();
            // Skip items with materials that are not suitable for display or interaction
            if (material == null || material == Material.AIR || excludedMaterials.contains(material)) {
                shopManager.getPlugin().getLogger().warning("Skipping shop item '" + item.getId() + "' due to invalid material: " + (material == null ? "null" : material.name()));
                continue;
            }

            ItemStack display = new ItemStack(material);
            ItemMeta meta = display.getItemMeta();

            if (meta != null) {
                String itemId = item.getId();
                // Use the item's display name, ensuring it's colorful and clear
                String displayName = ChatColor.YELLOW + item.getDisplayName();
                meta.setDisplayName(displayName);

                String currency = shopManager.getCurrencySymbol();
                List<String> lore = new ArrayList<>();

                lore.add(ChatColor.GRAY + "Item ID: " + ChatColor.WHITE + itemId);
                lore.add(ChatColor.GRAY + "Material: " + ChatColor.WHITE + item.getMaterial().name());
                lore.add(ChatColor.GRAY + "Base Price: " + ChatColor.WHITE + currency + String.format("%.2f", item.getBasePrice()));
                lore.add(ChatColor.GRAY + "Modifier: " + ChatColor.WHITE + String.format("%.3f", item.getPriceModifier()) + " (" + String.format("%.1f%%", (item.getPriceModifier() - 1) * 100) + ")");
                lore.add(ChatColor.GRAY + "Current Buy: " + ChatColor.GREEN + currency + String.format("%.2f", item.getCurrentBuyPrice()));
                lore.add(ChatColor.GRAY + "Stock: " + ChatColor.WHITE + item.getStock() + "/" + item.getMaxStock());
                lore.add(ChatColor.GRAY + "Fluctuation Rate: " + ChatColor.WHITE + String.format("%.3f", item.getFluctuationRate()));
                lore.add(ChatColor.GRAY + "Sell Margin: " + ChatColor.WHITE + String.format("%.2f", item.getSellMargin()));
                lore.add(""); // separator

                // Admin Actions Legend - kept concise
                lore.add(ChatColor.AQUA + "--- Admin Actions ---");
                lore.add(ChatColor.AQUA.toString() + "Left-Click: " + ChatColor.WHITE + "Set Base Price");
                lore.add(ChatColor.AQUA.toString() + "Shift+Left: " + ChatColor.WHITE + "Set Price Modifier");
                lore.add(ChatColor.AQUA.toString() + "Right-Click: " + ChatColor.WHITE + "Set Current Stock");
                lore.add(ChatColor.AQUA.toString() + "Shift+Right: " + ChatColor.WHITE + "Set Max Stock");
                lore.add(ChatColor.AQUA.toString() + "Ctrl+Left-Click: " + ChatColor.WHITE + "Set Fluctuation Rate");
                lore.add(ChatColor.AQUA.toString() + "Ctrl+Right-Click: " + ChatColor.WHITE + "Set Sell Margin");
                lore.add(ChatColor.AQUA.toString() + "Ctrl+Shift+Left: " + ChatColor.WHITE + "Set Display Name");
                lore.add(ChatColor.AQUA.toString() + "Ctrl+Shift+Right: " + ChatColor.WHITE + "Set Material");

                // Check if this player has a pending edit for this item
                // NOTE: `event.getWhoClicked()` is not available here. We need player context.
                // This check will be done in the handler, not during build.

                meta.setLore(lore);
                display.setItemMeta(meta);
            }
            inventory.setItem(slot, display);
            slotToItemId.put(slot, itemId);
            slot++;
        }

        // Pad remaining slots in the item area with a neutral filler
        while (slot < CONTROLS_OFFSET) {
            inventory.setItem(slot, createFillerItem(Material.GRAY_STAINED_GLASS_PANE, " "));
            slotToItemId.put(slot, null);
            slot++;
        }

        // Bottom row controls
        ItemStack closeBtn = createButton(Material.BARRIER, ChatColor.RED + "Close GUI");
        inventory.setItem(TOTAL_SIZE - 1, closeBtn); // Far right

        ItemStack reloadBtn = createButton(Material.CLOCK, ChatColor.AQUA + "Reload Config");
        inventory.setItem(CONTROLS_OFFSET, reloadBtn); // Far left

        ItemStack saveBtn = createButton(Material.EMERALD_BLOCK, ChatColor.GREEN + "Save Config");
        inventory.setItem(CONTROLS_OFFSET + 4, saveBtn); // Center-right

        // Fill remaining bottom row slots with filler
        for (int i = 1; i < CONTROLS_OFFSET + 4; i++) {
            if (inventory.getItem(CONTROLS_OFFSET + i) == null) {
                 inventory.setItem(CONTROLS_OFFSET + i, createFillerItem(Material.GRAY_STAINED_GLASS_PANE, " "));
            }
        }
    }

    // Helper to create named item stacks for buttons
    private ItemStack createButton(Material mat, String name) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.getPersistentDataContainer().set(new NamespacedKey(shopManager.getPlugin(), "gui_button"), PersistentDataType.BYTE, (byte)1);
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
            // Use PDCs to identify filler items if needed, though slotToItemId is primary
            meta.getPersistentDataContainer().set(new NamespacedKey(shopManager.getPlugin(), "gui_filler"), PersistentDataType.BYTE, (byte)1);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    /** Returns the item id represented at the given slot, or null if it's a control/empty slot. */
    public String getItemIdAt(int slot) {
        return slotToItemId.get(slot);
    }

    public void refresh() {
        // Re-build the inventory. This ensures dynamic item additions/removals and updates are reflected.
        build();
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    // Method to retrieve the slot for a given item ID
    public int getSlotForItem(String itemId) {
        for (Map.Entry<Integer, String> entry : slotToItemId.entrySet()) {
            if (entry.getValue() != null && entry.getValue().equals(itemId)) {
                return entry.getKey();
            }
        }
        return -1;
    }

    // Method to highlight an item if it's pending an edit
    public void highlightPendingEdit(Player player, ItemStack itemStack, String itemId) {
        if (itemStack == null || itemStack.getType() == Material.AIR) return;
        if (shopManager.hasPendingEdit(player) && shopManager.getItem(itemId) != null) {
            ShopItem item = shopManager.getItem(itemId);
            // Check if the pending edit belongs to this player and this item
            ShopManager.PendingEdit edit = shopManager.getPendingEditForPlayer(player.getUniqueId()); // Assuming such a method exists
            if (edit != null && edit.itemId.equals(itemId) && edit.playerUUID.equals(player.getUniqueId())) {
                ItemMeta meta = itemStack.getItemMeta();
                if (meta != null) {
                    List<String> lore = meta.getLore();
                    if (lore == null) lore = new ArrayList<>();
                    // Add a visual indicator if not already present
                    if (!lore.stream().anyMatch(l -> l.contains("(PENDING EDIT)"))) {
                        lore.add(ChatColor.BOLD.toString() + ChatColor.RED + "(PENDING EDIT)");
                        meta.setLore(lore);
                        // Optionally add a glow effect if possible without enchantments
                        // Example: apply glow via potion effect on item (if it makes sense)
                        // Or using PDCs if you have a custom client mod handling it
                        // For now, lore is sufficient.
                        itemStack.setItemMeta(meta);
                    }
                }
            }
        }
    }
}
