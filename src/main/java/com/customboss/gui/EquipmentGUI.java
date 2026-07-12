package com.customboss.gui;

import com.customboss.gui.holder.GUIHolder;
import com.customboss.model.BossTemplate;
import com.customboss.util.ItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

/**
 * A real inventory GUI: the top half holds equipment slots the admin can drag
 * real items into; the bottom half is the player's own inventory (so they can
 * drag items up). Clicking "Confirm" copies the placed items into the template.
 *
 * Slot layout (size 27):
 *  11 = Helmet   12 = Chestplate   13 = Leggings   14 = Boots
 *  16 = Main hand   17 = Off hand
 *  22 = Confirm & Save
 */
public class EquipmentGUI {

    public static final int SLOT_HELMET = 11;
    public static final int SLOT_CHEST = 12;
    public static final int SLOT_LEGS = 13;
    public static final int SLOT_BOOTS = 14;
    public static final int SLOT_MAINHAND = 16;
    public static final int SLOT_OFFHAND = 17;
    public static final int SLOT_CONFIRM = 22;

    public static void open(Player player, BossTemplate t) {
        GUIHolder holder = new GUIHolder(GUIHolder.Type.EQUIPMENT, t.getId());
        Inventory inv = Bukkit.createInventory(holder, 27, "§8§lEquip: place items, then confirm");
        holder.setInventory(inv);

        org.bukkit.inventory.ItemStack filler = new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE).name(" ").build();
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, filler);

        inv.setItem(SLOT_HELMET, t.getHelmet() != null ? t.getHelmet() : labeled(Material.LEATHER_HELMET, "Helmet slot"));
        inv.setItem(SLOT_CHEST, t.getChestplate() != null ? t.getChestplate() : labeled(Material.LEATHER_CHESTPLATE, "Chestplate slot"));
        inv.setItem(SLOT_LEGS, t.getLeggings() != null ? t.getLeggings() : labeled(Material.LEATHER_LEGGINGS, "Leggings slot"));
        inv.setItem(SLOT_BOOTS, t.getBoots() != null ? t.getBoots() : labeled(Material.LEATHER_BOOTS, "Boots slot"));
        inv.setItem(SLOT_MAINHAND, t.getMainHand() != null ? t.getMainHand() : labeled(Material.WOODEN_SWORD, "Main hand slot"));
        inv.setItem(SLOT_OFFHAND, t.getOffHand() != null ? t.getOffHand() : labeled(Material.SHIELD, "Off hand slot"));

        inv.setItem(SLOT_CONFIRM, new ItemBuilder(Material.LIME_STAINED_GLASS_PANE)
                .name("&a&lConfirm & Save Equipment")
                .lore("&7Copies the items above into the boss")
                .build());

        player.openInventory(inv);
    }

    private static org.bukkit.inventory.ItemStack labeled(Material mat, String label) {
        return new ItemBuilder(mat).name("&7" + label).lore("&8(placeholder - replace with an item)").build();
    }
}
