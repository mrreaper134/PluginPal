package im.manus.smartshop.trade;

import im.manus.smartshop.SmartShop;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * Renders each side of a trade as its own 54-slot inventory:
 *   0-8    your offered items (editable)
 *   9-17   their offered items (read-only mirror)
 *   18-25  status/controls row (money buttons, lock, cancel)
 *   26     status glass (locked/unlocked indicator)
 * Kept small (a single row of 9 each) rather than the full 27 used server-side, since most
 * trades are a handful of items/stacks; this keeps the whole thing on one screen without
 * scrolling. TradeSession still stores the full 27-slot backing inventory internally.
 */
public class TradeGUI {
    public static final NamespacedKey TRADE_ACTION_KEY = new NamespacedKey(SmartShop.getInstance(), "trade_action");
    public static final String TITLE_PREFIX = "\u00a78Trade: ";

    public static final int[] YOUR_SLOTS = {0, 1, 2, 3, 4, 5, 6, 7, 8};
    public static final int[] THEIR_SLOTS = {9, 10, 11, 12, 13, 14, 15, 16, 17};

    public static void open(TradeSession session, UUID viewer) {
        Player player = Bukkit.getPlayer(viewer);
        if (player == null) return;
        UUID other = session.getOther(viewer);
        OfflinePlayer otherPlayer = Bukkit.getOfflinePlayer(other);
        String title = TITLE_PREFIX + (otherPlayer.getName() != null ? otherPlayer.getName() : "Unknown");

        Inventory display = Bukkit.createInventory(null, 54, title);
        refresh(session, viewer, display);
        player.openInventory(display);
    }

    /** Rebuilds the read-only rows/controls of a viewer's already-open trade display inventory. */
    public static void refresh(TradeSession session, UUID viewer, Inventory display) {
        Inventory mine = session.getInventoryFor(viewer);
        Inventory theirs = session.getInventoryForOther(viewer);

        for (int i = 0; i < YOUR_SLOTS.length; ++i) {
            display.setItem(YOUR_SLOTS[i], mine.getItem(i));
        }
        for (int i = 0; i < THEIR_SLOTS.length; ++i) {
            ItemStack mirrored = theirs.getItem(i);
            display.setItem(THEIR_SLOTS[i], mirrored == null ? null : lockItem(mirrored.clone()));
        }

        double myMoney = session.getMoneyOffered(viewer);
        double theirMoney = session.getMoneyOffered(session.getOther(viewer));

        display.setItem(18, button(Material.GOLD_NUGGET, "\u00a76\u00a7lYour Offer: $" + fmt(myMoney),
                List.of("\u00a77Left-click: \u00a7f+$10", "\u00a77Shift-click: \u00a7f+$100", "\u00a77Right-click: \u00a7fReset to $0"),
                "money_adjust"));
        display.setItem(19, button(Material.GOLD_INGOT, "\u00a76\u00a7lTheir Offer: $" + fmt(theirMoney), null, null));

        boolean myLock = session.isLocked(viewer);
        boolean theirLock = session.isLocked(session.getOther(viewer));
        display.setItem(22, button(myLock ? Material.LIME_DYE : Material.GRAY_DYE,
                myLock ? "\u00a7a\u00a7lYou: Locked In" : "\u00a7e\u00a7lClick to Lock In",
                List.of("\u00a77Locking freezes your offer.", "\u00a77Both sides must lock to confirm."), "toggle_lock"));
        display.setItem(23, button(theirLock ? Material.LIME_DYE : Material.GRAY_DYE,
                theirLock ? "\u00a7a\u00a7lThem: Locked In" : "\u00a7c\u00a7lThem: Not Locked", null, null));

        display.setItem(26, button(Material.BARRIER, "\u00a7c\u00a7lCancel Trade",
                List.of("\u00a77Cancels the trade for both players", "\u00a77and returns all offered items."), "cancel_trade"));

        for (int slot : new int[]{20, 21, 24, 25} ) {
            if (display.getItem(slot) == null) {
                display.setItem(slot, filler());
            }
        }
        for (int i = 27; i < 54; ++i) {
            if (display.getItem(i) == null) {
                display.setItem(i, filler());
            }
        }
    }

    private static ItemStack lockItem(ItemStack stack) {
        // Their-offer items are display-only; tag them so the click listener always blocks
        // taking from that mirrored row regardless of what item type it is.
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(TRADE_ACTION_KEY, PersistentDataType.STRING, "readonly_mirror");
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private static ItemStack button(Material material, String name, List<String> lore, String action) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(name);
        if (lore != null) {
            meta.setLore(new ArrayList<String>(lore));
        }
        if (action != null) {
            meta.getPersistentDataContainer().set(TRADE_ACTION_KEY, PersistentDataType.STRING, action);
        }
        stack.setItemMeta(meta);
        return stack;
    }

    private static ItemStack filler() {
        ItemStack stack = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(" ");
        stack.setItemMeta(meta);
        return stack;
    }

    private static String fmt(double value) {
        return String.format("%.2f", value);
    }
}
