package im.manus.smartshop.gui;

import im.manus.smartshop.SmartShop;
import im.manus.smartshop.model.ShopCategory;
import im.manus.smartshop.model.ShopItem;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public class ShopGUI {
    public static final NamespacedKey ACTION_KEY = new NamespacedKey(SmartShop.getInstance(), "gui_action");
    public static final NamespacedKey VALUE_KEY = new NamespacedKey(SmartShop.getInstance(), "gui_value");

    private static final int[] GRID_SLOTS = new int[]{10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};

    public static void openMainMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, "\u00a78Shop - Categories");
        fillBackground(inv);
        SmartShop.getInstance().getShopManager().getCategories().values().forEach(cat -> {
            ItemStack icon = new ItemStack(cat.getIcon());
            ItemMeta meta = icon.getItemMeta();
            meta.setDisplayName(cat.getDisplayName().replace("&", "\u00a7"));
            ArrayList<String> lore = new ArrayList<String>();
            lore.add("\u00a77Click to view items");
            meta.setLore(lore);
            meta.getPersistentDataContainer().set(ACTION_KEY, PersistentDataType.STRING, "open_category");
            meta.getPersistentDataContainer().set(VALUE_KEY, PersistentDataType.STRING, cat.getId());
            icon.setItemMeta(meta);
            inv.setItem(cat.getSlot(), icon);
        });
        player.openInventory(inv);
    }

    public static void openCategory(Player player, ShopCategory category) {
        Inventory inv = Bukkit.createInventory(null, 54, "\u00a78Shop - " + category.getId());
        fillBackground(inv);
        List<String> itemIds = category.getItems();
        for (int i = 0; i < Math.min(itemIds.size(), GRID_SLOTS.length); ++i) {
            ShopItem shopItem = SmartShop.getInstance().getShopManager().getItems().get(itemIds.get(i));
            if (shopItem == null) continue;
            ItemStack item = new ItemStack(shopItem.getMaterial());
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName("\u00a7b" + formatName(shopItem.getMaterial().name()));
            ArrayList<String> lore = new ArrayList<String>();
            if (shopItem.isBuyEnabled()) {
                lore.add("\u00a77Buy Price: \u00a7a$" + String.format("%.2f", shopItem.getBuyPrice()));
            }
            if (shopItem.isSellEnabled()) {
                lore.add("\u00a77Sell Price: \u00a7e$" + String.format("%.2f", shopItem.getSellPrice()));
            }
            lore.add("");
            lore.add("\u00a7eLeft-Click to Buy 1");
            lore.add("\u00a7eRight-Click to Sell 1");
            lore.add("\u00a76Shift-Left to Buy 64");
            lore.add("\u00a76Shift-Right to Sell All");
            meta.setLore(lore);
            meta.getPersistentDataContainer().set(ACTION_KEY, PersistentDataType.STRING, "shop_item");
            meta.getPersistentDataContainer().set(VALUE_KEY, PersistentDataType.STRING, shopItem.getId());
            item.setItemMeta(meta);
            inv.setItem(GRID_SLOTS[i], item);
        }
        ItemStack back = new ItemStack(Material.ARROW);
        ItemMeta backMeta = back.getItemMeta();
        backMeta.setDisplayName("\u00a7cBack to Categories");
        backMeta.getPersistentDataContainer().set(ACTION_KEY, PersistentDataType.STRING, "open_main");
        back.setItemMeta(backMeta);
        inv.setItem(49, back);
        player.openInventory(inv);
    }

    public static void openSellGUI(Player player) {
        Inventory inv = Bukkit.createInventory(null, 36, "\u00a78Shop - Sell GUI");
        ItemStack confirm = new ItemStack(Material.LIME_STAINED_GLASS_PANE);
        ItemMeta meta = confirm.getItemMeta();
        meta.setDisplayName("\u00a7a\u00a7lConfirm Sale");
        ArrayList<String> lore = new ArrayList<String>();
        lore.add("\u00a77Click to sell all items inside");
        meta.setLore(lore);
        meta.getPersistentDataContainer().set(ACTION_KEY, PersistentDataType.STRING, "confirm_sellgui");
        confirm.setItemMeta(meta);
        for (int i = 27; i < 36; ++i) {
            inv.setItem(i, confirm);
        }
        player.openInventory(inv);
    }

    // ----------------------------------------------------------------------------------
    // /shopeditor - in-game shop editor
    // ----------------------------------------------------------------------------------

    public static void openEditorCategories(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, "\u00a78Shop Editor - Categories");
        fillBackground(inv);
        SmartShop.getInstance().getShopManager().getCategories().values().forEach(cat -> {
            ItemStack icon = new ItemStack(cat.getIcon());
            ItemMeta meta = icon.getItemMeta();
            meta.setDisplayName(cat.getDisplayName().replace("&", "\u00a7"));
            ArrayList<String> lore = new ArrayList<String>();
            lore.add("\u00a77" + cat.getItems().size() + " items");
            lore.add("\u00a7eClick to manage");
            meta.setLore(lore);
            meta.getPersistentDataContainer().set(ACTION_KEY, PersistentDataType.STRING, "edit_open_category");
            meta.getPersistentDataContainer().set(VALUE_KEY, PersistentDataType.STRING, cat.getId());
            icon.setItemMeta(meta);
            inv.setItem(cat.getSlot(), icon);
        });
        ItemStack reload = new ItemStack(Material.REPEATING_COMMAND_BLOCK);
        ItemMeta reloadMeta = reload.getItemMeta();
        reloadMeta.setDisplayName("\u00a7a\u00a7lReload Config");
        reloadMeta.getPersistentDataContainer().set(ACTION_KEY, PersistentDataType.STRING, "admin_reload");
        reload.setItemMeta(reloadMeta);
        inv.setItem(48, reload);

        ItemStack close = new ItemStack(Material.BARRIER);
        ItemMeta closeMeta = close.getItemMeta();
        closeMeta.setDisplayName("\u00a7c\u00a7lClose");
        closeMeta.getPersistentDataContainer().set(ACTION_KEY, PersistentDataType.STRING, "edit_close");
        close.setItemMeta(closeMeta);
        inv.setItem(50, close);

        player.openInventory(inv);
    }

    public static void openEditorCategory(Player player, ShopCategory category) {
        Inventory inv = Bukkit.createInventory(null, 54, "\u00a78Shop Editor - " + category.getId());
        fillBackground(inv);
        List<String> itemIds = category.getItems();
        for (int i = 0; i < Math.min(itemIds.size(), GRID_SLOTS.length); ++i) {
            ShopItem shopItem = SmartShop.getInstance().getShopManager().getItems().get(itemIds.get(i));
            if (shopItem == null) continue;
            ItemStack item = new ItemStack(shopItem.getMaterial());
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName("\u00a7b" + formatName(shopItem.getMaterial().name()));
            ArrayList<String> lore = new ArrayList<String>();
            lore.add("\u00a77Buy: \u00a7a$" + String.format("%.2f", shopItem.getBuyPrice()) + (shopItem.isBuyEnabled() ? "" : " \u00a7c(off)"));
            lore.add("\u00a77Sell: \u00a7e$" + String.format("%.2f", shopItem.getSellPrice()) + (shopItem.isSellEnabled() ? "" : " \u00a7c(off)"));
            lore.add("");
            lore.add("\u00a7eClick to edit");
            meta.setLore(lore);
            meta.getPersistentDataContainer().set(ACTION_KEY, PersistentDataType.STRING, "edit_open_item");
            meta.getPersistentDataContainer().set(VALUE_KEY, PersistentDataType.STRING, shopItem.getId());
            item.setItemMeta(meta);
            inv.setItem(GRID_SLOTS[i], item);
        }

        ItemStack addHeld = new ItemStack(Material.EMERALD);
        ItemMeta addMeta = addHeld.getItemMeta();
        addMeta.setDisplayName("\u00a7a\u00a7lAdd Held Item");
        ArrayList<String> addLore = new ArrayList<String>();
        addLore.add("\u00a77Hold an item and click here");
        addLore.add("\u00a77to add it to this category");
        addLore.add("\u00a77with default prices.");
        addMeta.setLore(addLore);
        addMeta.getPersistentDataContainer().set(ACTION_KEY, PersistentDataType.STRING, "edit_add_held");
        addMeta.getPersistentDataContainer().set(VALUE_KEY, PersistentDataType.STRING, category.getId());
        addHeld.setItemMeta(addMeta);
        inv.setItem(48, addHeld);

        ItemStack back = new ItemStack(Material.ARROW);
        ItemMeta backMeta = back.getItemMeta();
        backMeta.setDisplayName("\u00a7cBack to Categories");
        backMeta.getPersistentDataContainer().set(ACTION_KEY, PersistentDataType.STRING, "edit_back_categories");
        back.setItemMeta(backMeta);
        inv.setItem(45, back);

        ItemStack close = new ItemStack(Material.BARRIER);
        ItemMeta closeMeta = close.getItemMeta();
        closeMeta.setDisplayName("\u00a7c\u00a7lClose");
        closeMeta.getPersistentDataContainer().set(ACTION_KEY, PersistentDataType.STRING, "edit_close");
        close.setItemMeta(closeMeta);
        inv.setItem(50, close);

        player.openInventory(inv);
    }

    public static void openEditorItem(Player player, ShopItem item) {
        Inventory inv = Bukkit.createInventory(null, 45, "\u00a78Shop Editor - Item: " + item.getId());
        fillBackground(inv);

        ItemStack icon = new ItemStack(item.getMaterial());
        ItemMeta iconMeta = icon.getItemMeta();
        iconMeta.setDisplayName("\u00a7b" + formatName(item.getMaterial().name()));
        ArrayList<String> iconLore = new ArrayList<String>();
        iconLore.add("\u00a77Category: \u00a7f" + item.getCategory());
        icon.setItemMeta(iconMeta);
        inv.setItem(4, icon);

        putEditorButton(inv, 20, Material.RED_STAINED_GLASS_PANE, "\u00a7c\u00a7l- Buy Price",
                List.of("\u00a77Left-click: \u00a7f-0.10", "\u00a77Shift-click: \u00a7f-1.00"), "edit_buy_dec", item.getId());
        putEditorButton(inv, 21, Material.PAPER, "\u00a7a\u00a7lBuy: $" + String.format("%.2f", item.getBuyPrice()),
                List.of(item.isBuyEnabled() ? "\u00a7aBuying enabled" : "\u00a7cBuying disabled"), null, null);
        putEditorButton(inv, 22, Material.LIME_STAINED_GLASS_PANE, "\u00a7a\u00a7l+ Buy Price",
                List.of("\u00a77Left-click: \u00a7f+0.10", "\u00a77Shift-click: \u00a7f+1.00"), "edit_buy_inc", item.getId());
        putEditorButton(inv, 23, Material.LEVER, "\u00a7e\u00a7lToggle Buying",
                List.of("\u00a77Currently: " + (item.isBuyEnabled() ? "\u00a7aON" : "\u00a7cOFF")), "edit_toggle_buy", item.getId());

        putEditorButton(inv, 29, Material.RED_STAINED_GLASS_PANE, "\u00a7c\u00a7l- Sell Price",
                List.of("\u00a77Left-click: \u00a7f-0.10", "\u00a77Shift-click: \u00a7f-1.00"), "edit_sell_dec", item.getId());
        putEditorButton(inv, 30, Material.PAPER, "\u00a7e\u00a7lSell: $" + String.format("%.2f", item.getSellPrice()),
                List.of(item.isSellEnabled() ? "\u00a7aSelling enabled" : "\u00a7cSelling disabled"), null, null);
        putEditorButton(inv, 31, Material.LIME_STAINED_GLASS_PANE, "\u00a7a\u00a7l+ Sell Price",
                List.of("\u00a77Left-click: \u00a7f+0.10", "\u00a77Shift-click: \u00a7f+1.00"), "edit_sell_inc", item.getId());
        putEditorButton(inv, 32, Material.LEVER, "\u00a7e\u00a7lToggle Selling",
                List.of("\u00a77Currently: " + (item.isSellEnabled() ? "\u00a7aON" : "\u00a7cOFF")), "edit_toggle_sell", item.getId());

        putEditorButton(inv, 40, Material.BARRIER, "\u00a74\u00a7lDelete Item",
                List.of("\u00a77Removes this item from the shop entirely."), "edit_delete_item", item.getId());

        ItemStack back = new ItemStack(Material.ARROW);
        ItemMeta backMeta = back.getItemMeta();
        backMeta.setDisplayName("\u00a7cBack to Category");
        backMeta.getPersistentDataContainer().set(ACTION_KEY, PersistentDataType.STRING, "edit_back_category");
        backMeta.getPersistentDataContainer().set(VALUE_KEY, PersistentDataType.STRING, item.getCategory());
        back.setItemMeta(backMeta);
        inv.setItem(36, back);

        player.openInventory(inv);
    }

    private static void putEditorButton(Inventory inv, int slot, Material material, String name, List<String> lore, String action, String value) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(name);
        if (lore != null) {
            meta.setLore(new ArrayList<String>(lore));
        }
        if (action != null) {
            meta.getPersistentDataContainer().set(ACTION_KEY, PersistentDataType.STRING, action);
        }
        if (value != null) {
            meta.getPersistentDataContainer().set(VALUE_KEY, PersistentDataType.STRING, value);
        }
        stack.setItemMeta(meta);
        inv.setItem(slot, stack);
    }

    private static void fillBackground(Inventory inv) {
        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = filler.getItemMeta();
        meta.setDisplayName(" ");
        filler.setItemMeta(meta);
        for (int i = 0; i < inv.getSize(); ++i) {
            inv.setItem(i, filler);
        }
    }

    private static String formatName(String name) {
        String[] parts = name.toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1)).append(" ");
        }
        return sb.toString().trim();
    }
}
