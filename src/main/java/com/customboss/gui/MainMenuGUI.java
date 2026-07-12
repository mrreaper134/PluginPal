package com.customboss.gui;

import com.customboss.gui.holder.GUIHolder;
import com.customboss.model.BossTemplate;
import com.customboss.util.ItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.boss.BarColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.Arrays;

/**
 * Slot layout (size 45):
 *  10 = Mob type      12 = Health        14 = Damage       16 = Display name
 *  20 = Effects        22 = Equipment     24 = Glowing toggle
 *  30 = Bar color      32 = Speed
 *  40 = Spawn here      38 = Delete boss   44 = Close
 */
public class MainMenuGUI {

    public static final int SLOT_MOB_TYPE = 10;
    public static final int SLOT_HEALTH = 12;
    public static final int SLOT_DAMAGE = 14;
    public static final int SLOT_NAME = 16;
    public static final int SLOT_EFFECTS = 20;
    public static final int SLOT_EQUIPMENT = 22;
    public static final int SLOT_GLOWING = 24;
    public static final int SLOT_BAR_COLOR = 30;
    public static final int SLOT_SPEED = 32;
    public static final int SLOT_SPAWN = 40;
    public static final int SLOT_DELETE = 38;
    public static final int SLOT_CLOSE = 44;

    public static void open(Player player, BossTemplate t) {
        GUIHolder holder = new GUIHolder(GUIHolder.Type.MAIN_MENU, t.getId());
        Inventory inv = Bukkit.createInventory(holder, 45,
                org.bukkit.ChatColor.translateAlternateColorCodes('&', "&8&lEditing: &c" + t.getId()));
        holder.setInventory(inv);

        fillBorder(inv);

        inv.setItem(SLOT_MOB_TYPE, new ItemBuilder(Material.ZOMBIE_SPAWN_EGG)
                .name("&a&lMob Type")
                .lore("&7Current: &f" + t.getMobType().name(),
                        "",
                        "&eClick to choose a different mob")
                .build());

        inv.setItem(SLOT_HEALTH, new ItemBuilder(Material.GOLDEN_APPLE)
                .name("&c&lHealth")
                .lore("&7Current: &f" + t.getHealth(),
                        "",
                        "&eClick to type a new value in chat")
                .build());

        inv.setItem(SLOT_DAMAGE, new ItemBuilder(Material.IRON_SWORD)
                .name("&4&lDamage")
                .lore("&7Current: &f" + t.getDamage(),
                        "",
                        "&eClick to type a new value in chat")
                .build());

        inv.setItem(SLOT_NAME, new ItemBuilder(Material.NAME_TAG)
                .name("&e&lDisplay Name")
                .lore("&7Current: &r" + org.bukkit.ChatColor.translateAlternateColorCodes('&', t.getDisplayName()),
                        "&7(supports &f&&codes&7, e.g. &c&&c&7)",
                        "",
                        "&eClick to type a new name in chat")
                .build());

        inv.setItem(SLOT_EFFECTS, new ItemBuilder(Material.POTION)
                .name("&d&lPotion Effects")
                .lore("&7Active: &f" + t.getEffects().size(),
                        "",
                        "&eClick to configure effects")
                .build());

        inv.setItem(SLOT_EQUIPMENT, new ItemBuilder(Material.DIAMOND_CHESTPLATE)
                .name("&b&lWeapon & Armor")
                .lore("&7Click to configure equipment",
                        "&7(helmet, chest, legs, boots, hands)")
                .build());

        inv.setItem(SLOT_GLOWING, new ItemBuilder(t.isGlowing() ? Material.GLOWSTONE_DUST : Material.GUNPOWDER)
                .name("&f&lGlowing: " + (t.isGlowing() ? "&aON" : "&cOFF"))
                .lore("&eClick to toggle")
                .build());

        inv.setItem(SLOT_BAR_COLOR, new ItemBuilder(Material.ORANGE_DYE)
                .name("&6&lBoss Bar Color")
                .lore("&7Current: &f" + t.getBarColor().name(),
                        "",
                        "&eClick to cycle color")
                .build());

        inv.setItem(SLOT_SPEED, new ItemBuilder(Material.SUGAR)
                .name("&b&lMovement Speed")
                .lore("&7Current: &f" + t.getSpeed(),
                        "",
                        "&eClick to type a new value in chat")
                .build());

        inv.setItem(SLOT_SPAWN, new ItemBuilder(Material.EMERALD_BLOCK)
                .name("&a&l>> SPAWN AT MY LOCATION <<")
                .lore("&7Spawns this boss where you stand")
                .build());

        inv.setItem(SLOT_DELETE, new ItemBuilder(Material.BARRIER)
                .name("&4&lDelete This Boss")
                .lore("&7Removes the saved template permanently")
                .build());

        inv.setItem(SLOT_CLOSE, new ItemBuilder(Material.OAK_DOOR)
                .name("&7Close")
                .build());

        player.openInventory(inv);
    }

    public static BarColor nextColor(BarColor current) {
        BarColor[] all = BarColor.values();
        int idx = Arrays.asList(all).indexOf(current);
        return all[(idx + 1) % all.length];
    }

    private static void fillBorder(Inventory inv) {
        org.bukkit.inventory.ItemStack filler = new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE).name(" ").build();
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, filler);
        }
        // clear the slots we actually use
        int[] used = {SLOT_MOB_TYPE, SLOT_HEALTH, SLOT_DAMAGE, SLOT_NAME, SLOT_EFFECTS, SLOT_EQUIPMENT,
                SLOT_GLOWING, SLOT_BAR_COLOR, SLOT_SPEED, SLOT_SPAWN, SLOT_DELETE, SLOT_CLOSE};
        for (int slot : used) inv.setItem(slot, null);
    }
}
