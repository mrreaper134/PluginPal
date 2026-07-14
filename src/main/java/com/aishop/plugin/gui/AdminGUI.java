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
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.profile.PlayerTextures;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Admin configuration GUI (permission: aishop.admin).
 * Left-click   an item -> prompts in chat for a new BASE PRICE
 * Right-click  an item -> prompts in chat for a new STOCK amount
 * Shift+Right  an item -> prompts in chat for a new MAX STOCK
 * Shift+Left   an item -> prompts in chat for a new FLUCTUATION RATE
 */
public class AdminGUI implements InventoryHolder {

    public static final int SIZE = 54;

    private final ShopManager shopManager;
    private final Inventory inventory;
    private final Map<Integer, String> slotToItemId = new LinkedHashMap<>(); // Changed to Map for better performance and clarity
    private final Map<String, Boolean> pendingEditItems = new LinkedHashMap<>(); // Track items being edited

    public AdminGUI(ShopManager shopManager) {
        this.shopManager = shopManager;
        this.inventory = Bukkit.createInventory(this, SIZE, shopManager.getAdminGuiTitle());
        updatePendingEdits(); // Initialize pending edits status
        build();
    }

    private void updatePendingEdits() {
        // This would typically be populated from a persistent storage or ShopManager's pending edit tracking.
        // For synchronous GUI updates, we'll clear it or provide a placeholder if the ShopManager doesn't expose this directly.
        // Assume for now that pending edits are handled by the listener and we just need to reflect them visually.
        // A better approach would be for the ShopManager to provide a set of item IDs currently in pending edit state.
    }

    private void build() {
        inventory.clear();
        slotToItemId.clear();

        int slot = 0;
        // Sort items alphabetically for consistent GUI layout
        List<ShopItem> sortedItems = new ArrayList<>(shopManager.getItems().values());
        sortedItems.sort((item1, item2) -> item1.getId().compareToIgnoreCase(item2.getId()));

        for (ShopItem item : sortedItems) {
            if (slot >= SIZE - 9) break; // Reserve bottom row for controls

            ItemStack display = new ItemStack(item.getMaterial());
            ItemMeta meta = display.getItemMeta();

            // Check if this item is pending an edit
            boolean isPending = shopManager.hasPendingEdit(Bukkit.getPlayer(UUID.randomUUID())); // Placeholder - needs player context

            if (meta != null) {
                String itemId = item.getId();
                String displayName = ChatColor.YELLOW + item.getDisplayName();
                meta.setDisplayName(displayName);

                String currency = shopManager.getCurrencySymbol();
                List<String> lore = new ArrayList<>();

                lore.add(ChatColor.GRAY + "Item ID: " + ChatColor.WHITE + itemId);
                lore.add(ChatColor.GRAY + "Material: " + ChatColor.WHITE + item.getMaterial().name());
                lore.add(ChatColor.GRAY + "Base Price: " + ChatColor.WHITE + currency + String.format("%.2f", item.getBasePrice()));
                lore.add(ChatColor.GRAY + "Modifier: " + ChatColor.WHITE + String.format("%.3f", item.getPriceModifier()));
                lore.add(ChatColor.GRAY + "Current Buy: " + ChatColor.GREEN + currency + String.format("%.2f", item.getCurrentBuyPrice()));
                lore.add(ChatColor.GRAY + "Stock: " + ChatColor.WHITE + item.getStock() + "/" + item.getMaxStock());
                lore.add(ChatColor.GRAY + "Fluctuation Rate: " + ChatColor.WHITE + String.format("%.3f", item.getFluctuationRate()));
                lore.add(ChatColor.GRAY + "Sell Margin: " + ChatColor.WHITE + String.format("%.2f", item.getSellMargin()));
                lore.add(""); // separator

                // Admin Actions Legend
                lore.add(ChatColor.AQUA + "--- Admin Actions ---");
                lore.add(ChatColor.AQUA.toString() + "Click: " + ChatColor.WHITE + "Set Base Price");
                lore.add(ChatColor.AQUA.toString() + "Shift+Click: " + ChatColor.WHITE + "Set Price Modifier");
                lore.add(ChatColor.AQUA.toString() + "Right-Click: " + ChatColor.WHITE + "Set Current Stock");
                lore.add(ChatColor.AQUA.toString() + "Shift+Right-Click: " + ChatColor.WHITE + "Set Max Stock");
                lore.add(ChatColor.AQUA.toString() + "Ctrl+Left-Click: " + ChatColor.WHITE + "Set Fluctuation Rate");
                lore.add(ChatColor.AQUA.toString() + "Ctrl+Right-Click: " + ChatColor.WHITE + "Set Sell Margin");
                lore.add(ChatColor.AQUA.toString() + "Ctrl+Shift+Left-Click: " + ChatColor.WHITE + "Set Display Name");
                lore.add(ChatColor.AQUA.toString() + "Ctrl+Shift+Right-Click: " + ChatColor.WHITE + "Set Material");

                // Highlight if pending edit
                if (isPending) {
                    lore.add("" + ChatColor.BOLD + ChatColor.RED + "(PENDING EDIT)");
                    // Optionally apply a glow effect
                    // applyGlow(display);
                }

                meta.setLore(lore);
                display.setItemMeta(meta);
            }
            inventory.setItem(slot, display);
            slotToItemId.put(slot, itemId);
            slot++;
        }

        // Pad remaining slots with empty items if needed
        while (slot < SIZE - 9) {
            inventory.setItem(slot, new ItemStack(Material.GRAY_STAINED_GLASS_PANE));
            slotToItemId.put(slot, null);
            slot++;
        }

        // bottom-row controls
        ItemStack closeBtn = namedItem(Material.BARRIER, ChatColor.RED + "Close");
        inventory.setItem(49, closeBtn);
        ItemStack reloadBtn = namedItem(Material.CLOCK, ChatColor.AQUA + "Reload Config");
        inventory.setItem(45, reloadBtn);
        ItemStack saveBtn = namedItem(Material.EMERALD_BLOCK, ChatColor.GREEN + "Save Config");
        inventory.setItem(53, saveBtn);
    }

    // Helper to create named item stacks
    private ItemStack namedItem(Material mat, String name) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    // Placeholder for applying glow effect (requires enchantments or other methods)
    // private void applyGlow(ItemStack item) {
    //     // Implementation for applying glow effect
    // }

    /** Returns the item id represented at the given slot, or null if it's a control/empty slot. */
    public String getItemIdAt(int slot) {
        return slotToItemId.get(slot);
    }

    public void refresh() {
        updatePendingEdits(); // Ensure pending edits are up-to-date before refreshing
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
}
