package com.customboss.gui;

import com.customboss.gui.holder.GUIHolder;
import com.customboss.model.BossTemplate;
import com.customboss.util.ItemBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.potion.PotionEffectType;

/**
 * Displays a fixed list of common potion effects. Clicking an icon cycles its
 * amplifier: OFF -> I -> II -> III -> OFF ...
 * Effect name resolution is done defensively since PotionEffectType field
 * names have changed slightly across Bukkit/Paper versions.
 */
public class EffectsGUI {

    public static final int SLOT_BACK = 49;
    public static final int MAX_AMPLIFIER = 3;

    // Preferred name -> fallback alternate name(s) for cross-version safety
    private static final String[][] EFFECTS = {
            {"SPEED"},
            {"SLOWNESS", "SLOW"},
            {"STRENGTH", "INCREASE_DAMAGE"},
            {"RESISTANCE", "DAMAGE_RESISTANCE"},
            {"FIRE_RESISTANCE"},
            {"REGENERATION"},
            {"INVISIBILITY"},
            {"JUMP_BOOST", "JUMP"},
            {"WEAKNESS"},
            {"POISON"},
            {"WITHER"},
            {"HEALTH_BOOST"},
            {"ABSORPTION"},
            {"GLOWING"},
            {"LUCK"},
            {"SLOW_FALLING"},
            {"HASTE", "FAST_DIGGING"},
            {"MINING_FATIGUE", "SLOW_DIGGING"},
            {"NIGHT_VISION"},
            {"WATER_BREATHING"}
    };

    public static PotionEffectType resolve(String[] names) {
        for (String n : names) {
            PotionEffectType t = PotionEffectType.getByName(n);
            if (t != null) return t;
        }
        return null;
    }

    public static void open(org.bukkit.entity.Player player, BossTemplate t) {
        GUIHolder holder = new GUIHolder(GUIHolder.Type.EFFECTS, t.getId());
        Inventory inv = Bukkit.createInventory(holder, 45, "§8§lPotion Effects");
        holder.setInventory(inv);

        int slot = 10;
        for (String[] names : EFFECTS) {
            PotionEffectType type = resolve(names);
            if (type == null) continue;
            int level = t.getEffectLevel(type);
            inv.setItem(slot, buildIcon(names[0], level));
            slot++;
            if (slot % 9 == 8) slot += 3; // skip to next row keeping a border
            if (slot >= 44) break;
        }

        inv.setItem(SLOT_BACK, new ItemBuilder(Material.ARROW).name("&7Back").build());
        player.openInventory(inv);
    }

    private static org.bukkit.inventory.ItemStack buildIcon(String name, int level) {
        Material mat = level > 0 ? Material.POTION : Material.GLASS_BOTTLE;
        String levelStr = level == 0 ? "&cOFF" : "&a" + toRoman(level);
        return new ItemBuilder(mat)
                .name("&f" + prettify(name))
                .lore("&7Level: " + levelStr,
                        "",
                        "&eLeft-click: increase level",
                        "&eRight-click: decrease level")
                .build();
    }

    private static String prettify(String enumName) {
        String[] parts = enumName.split("_");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1).toLowerCase()).append(" ");
        }
        return sb.toString().trim();
    }

    private static String toRoman(int n) {
        switch (n) {
            case 1: return "I";
            case 2: return "II";
            case 3: return "III";
            default: return String.valueOf(n);
        }
    }

    /** Returns the effect name (first alias) mapped to a given slot in the same iteration order used by open(). */
    public static String[] effectNamesAtSlot(int slot) {
        int cur = 10;
        for (String[] names : EFFECTS) {
            PotionEffectType type = resolve(names);
            if (type == null) continue;
            if (cur == slot) return names;
            cur++;
            if (cur % 9 == 8) cur += 3;
            if (cur >= 44) break;
        }
        return null;
    }
}
