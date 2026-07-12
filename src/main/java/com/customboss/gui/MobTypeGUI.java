package com.customboss.gui;

import com.customboss.gui.holder.GUIHolder;
import com.customboss.util.ItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;

public class MobTypeGUI {

    public static final int SLOT_BACK = 49;

    // Maps a selectable EntityType to the spawn egg material used as its icon.
    private static final Map<EntityType, Material> MOBS = new LinkedHashMap<>();
    static {
        put(EntityType.ZOMBIE, Material.ZOMBIE_SPAWN_EGG);
        put(EntityType.SKELETON, Material.SKELETON_SPAWN_EGG);
        put(EntityType.STRAY, Material.STRAY_SPAWN_EGG);
        put(EntityType.HUSK, Material.HUSK_SPAWN_EGG);
        put(EntityType.SPIDER, Material.SPIDER_SPAWN_EGG);
        put(EntityType.CAVE_SPIDER, Material.CAVE_SPIDER_SPAWN_EGG);
        put(EntityType.CREEPER, Material.CREEPER_SPAWN_EGG);
        put(EntityType.ENDERMAN, Material.ENDERMAN_SPAWN_EGG);
        put(EntityType.WITCH, Material.WITCH_SPAWN_EGG);
        put(EntityType.WITHER_SKELETON, Material.WITHER_SKELETON_SPAWN_EGG);
        put(EntityType.BLAZE, Material.BLAZE_SPAWN_EGG);
        put(EntityType.GHAST, Material.GHAST_SPAWN_EGG);
        put(EntityType.MAGMA_CUBE, Material.MAGMA_CUBE_SPAWN_EGG);
        put(EntityType.SLIME, Material.SLIME_SPAWN_EGG);
        put(EntityType.PIGLIN, Material.PIGLIN_SPAWN_EGG);
        put(EntityType.PIGLIN_BRUTE, Material.PIGLIN_BRUTE_SPAWN_EGG);
        put(EntityType.HOGLIN, Material.HOGLIN_SPAWN_EGG);
        put(EntityType.ZOGLIN, Material.ZOGLIN_SPAWN_EGG);
        put(EntityType.VINDICATOR, Material.VINDICATOR_SPAWN_EGG);
        put(EntityType.EVOKER, Material.EVOKER_SPAWN_EGG);
        put(EntityType.PILLAGER, Material.PILLAGER_SPAWN_EGG);
        put(EntityType.RAVAGER, Material.RAVAGER_SPAWN_EGG);
        put(EntityType.VEX, Material.VEX_SPAWN_EGG);
        put(EntityType.PHANTOM, Material.PHANTOM_SPAWN_EGG);
        put(EntityType.DROWNED, Material.DROWNED_SPAWN_EGG);
        put(EntityType.GUARDIAN, Material.GUARDIAN_SPAWN_EGG);
        put(EntityType.ELDER_GUARDIAN, Material.ELDER_GUARDIAN_SPAWN_EGG);
        put(EntityType.SHULKER, Material.SHULKER_SPAWN_EGG);
        put(EntityType.ENDERMITE, Material.ENDERMITE_SPAWN_EGG);
        put(EntityType.SILVERFISH, Material.SILVERFISH_SPAWN_EGG);
        put(EntityType.IRON_GOLEM, Material.IRON_GOLEM_SPAWN_EGG);
        put(EntityType.WOLF, Material.WOLF_SPAWN_EGG);
        put(EntityType.POLAR_BEAR, Material.POLAR_BEAR_SPAWN_EGG);
        put(EntityType.WITHER, Material.NETHER_STAR);
        put(EntityType.ENDER_DRAGON, Material.DRAGON_EGG);
        put(EntityType.WARDEN, Material.SCULK_CATALYST);
        put(EntityType.GOAT, Material.GOAT_SPAWN_EGG);
    }

    // NOTE: 1.21+ mobs (Breeze, Bogged, etc.) were intentionally left out because this
    // project targets the 1.20.4 API for broad compatibility. If you bump the Spigot
    // API version in pom.xml to 1.21+, feel free to add them back with put(...).

    private static void put(EntityType type, Material mat) {
        MOBS.put(type, mat);
    }

    public static void open(Player player, String bossId) {
        GUIHolder holder = new GUIHolder(GUIHolder.Type.MOB_TYPE, bossId);
        Inventory inv = Bukkit.createInventory(holder, 54, "§8§lChoose Mob Type");
        holder.setInventory(inv);

        int slot = 0;
        for (Map.Entry<EntityType, Material> e : MOBS.entrySet()) {
            if (slot >= 45) break;
            Material icon;
            try {
                icon = e.getValue();
                new ItemStack(icon); // validate exists in this server version
            } catch (Exception ex) {
                icon = Material.EGG;
            }
            inv.setItem(slot++, new ItemBuilder(icon)
                    .name("&f" + e.getKey().name())
                    .lore("&eClick to select")
                    .build());
        }

        inv.setItem(SLOT_BACK, new ItemBuilder(Material.ARROW).name("&7Back").build());

        player.openInventory(inv);
    }

    /** Returns the EntityType represented at a given inventory slot, in the same order as opened. */
    public static EntityType typeAtSlot(int slot) {
        int i = 0;
        for (EntityType type : MOBS.keySet()) {
            if (i == slot) return type;
            i++;
        }
        return null;
    }
}
