package com.customboss.gui;

import com.customboss.gui.holder.GUIHolder;
import com.customboss.manager.BossManager;
import com.customboss.model.BossTemplate;
import com.customboss.util.ItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.ArrayList;
import java.util.List;

public class BossListGUI {

    public static final int SLOT_CREATE_NEW = 49;

    public static void open(Player player, BossManager manager) {
        GUIHolder holder = new GUIHolder(GUIHolder.Type.BOSS_LIST, null);
        Inventory inv = Bukkit.createInventory(holder, 54, "§8§lCustom Bosses");
        holder.setInventory(inv);

        List<BossTemplate> templates = new ArrayList<>(manager.getAll().values());
        int slot = 0;
        for (BossTemplate t : templates) {
            if (slot >= 45) break;
            inv.setItem(slot++, new ItemBuilder(Material.PLAYER_HEAD)
                    .name("&e&l" + t.getId())
                    .lore("&7Mob: &f" + t.getMobType().name(),
                            "&7Health: &f" + t.getHealth(),
                            "&7Damage: &f" + t.getDamage(),
                            "",
                            "&aLeft-click: Edit",
                            "&cRight-click: Delete",
                            "&bShift-click: Spawn at your location")
                    .build());
        }

        inv.setItem(SLOT_CREATE_NEW, new ItemBuilder(Material.EMERALD)
                .name("&a&l+ Create New Boss")
                .lore("&7Click to create a new boss template")
                .build());

        player.openInventory(inv);
    }

    /** Returns the boss id represented at the given slot, or null. */
    public static String idAtSlot(BossManager manager, int slot) {
        List<BossTemplate> templates = new ArrayList<>(manager.getAll().values());
        if (slot < 0 || slot >= templates.size()) return null;
        return templates.get(slot).getId();
    }
}
