package im.manus.smartshop.gui;

import im.manus.smartshop.SmartShop;
import im.manus.smartshop.model.ShopCategory;
import im.manus.smartshop.model.ShopItem;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public class ShopGUI {

    public static final NamespacedKey ACTION_KEY = new NamespacedKey(SmartShop.getInstance(), "gui_action");
    public static final NamespacedKey VALUE_KEY = new NamespacedKey(SmartShop.getInstance(), "gui_value");

    public static void openMainMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, "§8SmartShop - Categories");
        fillBackground(inv);

        SmartShop.getInstance().getShopManager().getCategories().values().forEach(cat -> {
            ItemStack icon = new ItemStack(cat.getIcon());
            ItemMeta meta = icon.getItemMeta();
            if (meta == null) return;
            meta.setDisplayName(cat.getDisplayName().replace("&", "§"));
            List<String> lore = new ArrayList<>();
            lore.add("§7Click to view items");
            lore.add("§7Items: §f" + cat.getItems().size());
            meta.setLore(lore);
            meta.getPersistentDataContainer().set(ACTION_KEY, PersistentDataType.STRING, "open_category");
            meta.getPersistentDataContainer().set(VALUE_KEY, PersistentDataType.STRING, cat.getId());
            icon.setItemMeta(meta);
            inv.setItem(cat.getSlot(), icon);
        });

        player.openInventory(inv);
    }

    public static void openCategory(Player player, ShopCategory category) {
        Inventory inv = Bukkit.createInventory(null, 54, "§8SmartShop - " + category.getId());
        fillBackground(inv);

        List<String> itemIds = category.getItems();
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};

        for (int i = 0; i < Math.min(itemIds.size(), slots.length); i++) {
            ShopItem shopItem = SmartShop.getInstance().getShopManager().getItems().get(itemIds.get(i));
            if (shopItem == null) continue;

            ItemStack item = new ItemStack(shopItem.getMaterial());
            ItemMeta meta = item.getItemMeta();
            if (meta == null) continue;
            meta.setDisplayName("§b" + formatName(shopItem.getMaterial().name()));
            List<String> lore = new ArrayList<>();
            if (shopItem.isBuyEnabled()) lore.add("§7Buy Price: §a$" + String.format("%.2f", shopItem.getBuyPrice()));
            if (shopItem.isSellEnabled()) lore.add("§7Sell Price: §e$" + String.format("%.2f", shopItem.getSellPrice()));
            lore.add("");
            lore.add("§eLeft-Click to Buy 1");
            lore.add("§eRight-Click to Sell 1");
            lore.add("§6Shift-Left to Buy 64");
            lore.add("§6Shift-Right to Sell All");
            meta.setLore(lore);
            meta.getPersistentDataContainer().set(ACTION_KEY, PersistentDataType.STRING, "shop_item");
            meta.getPersistentDataContainer().set(VALUE_KEY, PersistentDataType.STRING, shopItem.getId());
            item.setItemMeta(meta);
            inv.setItem(slots[i], item);
        }

        ItemStack back = new ItemStack(Material.ARROW);
        ItemMeta backMeta = back.getItemMeta();
        if (backMeta != null) {
            backMeta.setDisplayName("§cBack to Categories");
            backMeta.getPersistentDataContainer().set(ACTION_KEY, PersistentDataType.STRING, "open_main");
            back.setItemMeta(backMeta);
        }
        inv.setItem(49, back);

        player.openInventory(inv);
    }

    public static void openSellGUI(Player player) {
        Inventory inv = Bukkit.createInventory(null, 36, "§8SmartShop - Sell GUI");
        ItemStack filler = new ItemStack(Material.LIGHT_GRAY_STAINED_GLASS_PANE);
        ItemMeta fillerMeta = filler.getItemMeta();
        if (fillerMeta != null) {
            fillerMeta.setDisplayName(" ");
            filler.setItemMeta(fillerMeta);
        }
        for (int i = 27; i < 36; i++) inv.setItem(i, filler);

        ItemStack confirm = new ItemStack(Material.GREEN_STAINED_GLASS_PANE);
        ItemMeta meta = confirm.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("§a§lConfirm Sale");
            List<String> lore = new ArrayList<>();
            lore.add("§7Click to sell all items inside");
            meta.setLore(lore);
            meta.getPersistentDataContainer().set(ACTION_KEY, PersistentDataType.STRING, "confirm_sellgui");
            confirm.setItemMeta(meta);
        }

        inv.setItem(31, confirm);
        player.openInventory(inv);
    }

    public static void openEditorGUI(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, "§8SmartShop - Admin Editor");
        fillBackground(inv);

        ItemStack reload = new ItemStack(Material.REPEATING_COMMAND_BLOCK);
        ItemMeta reloadMeta = reload.getItemMeta();
        if (reloadMeta != null) {
            reloadMeta.setDisplayName("§a§lReload Config");
            reloadMeta.getPersistentDataContainer().set(ACTION_KEY, PersistentDataType.STRING, "admin_reload");
            reload.setItemMeta(reloadMeta);
        }
        inv.setItem(11, reload);

        ItemStack categories = new ItemStack(Material.CHEST);
        ItemMeta categoriesMeta = categories.getItemMeta();
        if (categoriesMeta != null) {
            categoriesMeta.setDisplayName("§b§lView Categories");
            List<String> lore = new ArrayList<>();
            lore.add("§7Browse configured categories");
            lore.add("§7and the items inside them.");
            categoriesMeta.setLore(lore);
            categoriesMeta.getPersistentDataContainer().set(ACTION_KEY, PersistentDataType.STRING, "editor_categories");
            categories.setItemMeta(categoriesMeta);
        }
        inv.setItem(13, categories);

        ItemStack items = new ItemStack(Material.KNOWLEDGE_BOOK);
        ItemMeta itemsMeta = items.getItemMeta();
        if (itemsMeta != null) {
            itemsMeta.setDisplayName("§e§lView Items");
            List<String> lore = new ArrayList<>();
            lore.add("§7Browse all shop items");
            lore.add("§7and use commands to edit prices.");
            itemsMeta.setLore(lore);
            itemsMeta.getPersistentDataContainer().set(ACTION_KEY, PersistentDataType.STRING, "editor_items");
            items.setItemMeta(itemsMeta);
        }
        inv.setItem(15, items);

        player.openInventory(inv);
    }

    private static void fillBackground(Inventory inv) {
        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = filler.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(" ");
            filler.setItemMeta(meta);
        }
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, filler);
    }

    private static String formatName(String name) {
        String[] parts = name.toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1)).append(" ");
        }
        return sb.toString().trim();
    }
}
