package com.customboss.gui;

import com.customboss.CustomBossPlugin;
import com.customboss.boss.BossData;
import com.customboss.boss.LootEntry;
import com.customboss.util.ItemBuilder;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GuiManager {

    private final CustomBossPlugin plugin;
    public final NamespacedKey bossItemKey;
    public final NamespacedKey mobTypeItemKey;

    /** bossId -> (loot slot -> custom drop chance) used while the loot editor is open */
    private final Map<String, Map<Integer, Double>> lootChanceOverrides = new HashMap<>();

    private static final PotionEffectType[] COMMON_EFFECTS = {
            PotionEffectType.SPEED, PotionEffectType.SLOW, PotionEffectType.FAST_DIGGING,
            PotionEffectType.INCREASE_DAMAGE, PotionEffectType.HEAL, PotionEffectType.HARM,
            PotionEffectType.JUMP, PotionEffectType.REGENERATION, PotionEffectType.DAMAGE_RESISTANCE,
            PotionEffectType.FIRE_RESISTANCE, PotionEffectType.WATER_BREATHING, PotionEffectType.INVISIBILITY,
            PotionEffectType.BLINDNESS, PotionEffectType.NIGHT_VISION, PotionEffectType.HUNGER,
            PotionEffectType.WEAKNESS, PotionEffectType.POISON, PotionEffectType.WITHER,
            PotionEffectType.HEALTH_BOOST, PotionEffectType.ABSORPTION, PotionEffectType.SATURATION,
            PotionEffectType.GLOWING, PotionEffectType.LEVITATION, PotionEffectType.LUCK,
            PotionEffectType.SLOW_FALLING, PotionEffectType.CONDUIT_POWER, PotionEffectType.DOLPHINS_GRACE
    };

    public GuiManager(CustomBossPlugin plugin) {
        this.plugin = plugin;
        this.bossItemKey = new NamespacedKey(plugin, "customboss_item_id");
        this.mobTypeItemKey = new NamespacedKey(plugin, "customboss_item_mobtype");
    }

    public Map<Integer, Double> getOverrides(String bossId) {
        return lootChanceOverrides.computeIfAbsent(bossId, k -> new HashMap<>());
    }

    public void clearOverrides(String bossId) {
        lootChanceOverrides.remove(bossId);
    }

    // ============================================================ MAIN MENU

    public void openMainMenu(Player player, int page) {
        MenuHolder holder = new MenuHolder(MenuHolder.MenuType.MAIN, null, page);
        Inventory inv = plugin.getServer().createInventory(holder, 54, ItemBuilder.c("&8&lCustom Boss Manager"));
        holder.setInventory(inv);

        List<BossData> list = new ArrayList<>(plugin.getBossManager().getAllBosses().values());
        int perPage = 45;
        int start = page * perPage;
        for (int i = start; i < Math.min(list.size(), start + perPage); i++) {
            BossData data = list.get(i);
            inv.addItem(bossIcon(data));
        }

        inv.setItem(49, new ItemBuilder(Material.EMERALD)
                .name("&a&lCreate New Boss")
                .lore("&7Click to create a new custom boss.")
                .build());

        if (page > 0) {
            inv.setItem(45, new ItemBuilder(Material.ARROW).name("&ePrevious Page").build());
        }
        if (list.size() > start + perPage) {
            inv.setItem(53, new ItemBuilder(Material.ARROW).name("&eNext Page").build());
        }

        player.openInventory(inv);
    }

    private ItemStack bossIcon(BossData data) {
        Material mat = eggMaterial(data.getEntityType());
        List<String> lore = new ArrayList<>();
        lore.add("&7Mob: &f" + data.getEntityType().name());
        lore.add("&7Health: &f" + data.getMaxHealth());
        lore.add("&7Damage: &f" + data.getDamage());
        lore.add("&7Auto-Spawn: " + (data.isAutoSpawnEnabled() ? "&aEnabled" : "&cDisabled"));
        lore.add("&7Location: " + (data.hasSpawnLocation() ? "&aSet" : "&cNot set"));
        lore.add("");
        lore.add("&eClick to edit this boss");
        ItemStack item = new ItemBuilder(mat)
                .name("&c&l" + ChatColor.stripColor(ItemBuilder.c(data.getDisplayName())) + " &7(" + data.getId() + ")")
                .lore(lore)
                .build();
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(bossItemKey, PersistentDataType.STRING, data.getId());
        item.setItemMeta(meta);
        return item;
    }

    public String getTaggedBossId(ItemStack item) {
        if (item == null || item.getItemMeta() == null) return null;
        return item.getItemMeta().getPersistentDataContainer().get(bossItemKey, PersistentDataType.STRING);
    }

    public String getTaggedMobType(ItemStack item) {
        if (item == null || item.getItemMeta() == null) return null;
        return item.getItemMeta().getPersistentDataContainer().get(mobTypeItemKey, PersistentDataType.STRING);
    }

    private Material eggMaterial(EntityType type) {
        try {
            return Material.valueOf(type.name() + "_SPAWN_EGG");
        } catch (IllegalArgumentException ex) {
            return Material.SPAWNER;
        }
    }

    // ============================================================ BOSS EDITOR

    public void openBossEditor(Player player, String bossId) {
        BossData data = plugin.getBossManager().getBoss(bossId);
        if (data == null) return;

        MenuHolder holder = new MenuHolder(MenuHolder.MenuType.BOSS_EDITOR, bossId, 0);
        Inventory inv = plugin.getServer().createInventory(holder, 54,
                ItemBuilder.c("&8Editing: " + ChatColor.stripColor(ItemBuilder.c(data.getDisplayName()))));
        holder.setInventory(inv);

        inv.setItem(10, new ItemBuilder(eggMaterial(data.getEntityType()))
                .name("&b&lMob Type: &f" + data.getEntityType().name())
                .lore("&7Click to change the mob type.").build());

        inv.setItem(11, new ItemBuilder(Material.REDSTONE)
                .name("&c&lHealth: &f" + data.getMaxHealth())
                .lore("&7Click to set max health.").build());

        inv.setItem(12, new ItemBuilder(Material.DIAMOND_SWORD)
                .name("&6&lDamage: &f" + data.getDamage())
                .lore("&7Click to set melee damage.").build());

        inv.setItem(13, new ItemBuilder(Material.NAME_TAG)
                .name("&e&lDisplay Name: &f" + data.getDisplayName())
                .lore("&7Click to rename (supports & color codes).").build());

        inv.setItem(14, new ItemBuilder(Material.POTION)
                .name("&d&lPotion Effects &7(" + data.getEffects().size() + ")")
                .lore("&7Click to edit active effects.").build());

        inv.setItem(15, new ItemBuilder(Material.IRON_CHESTPLATE)
                .name("&f&lEquipment")
                .lore("&7Click to set armor & weapons.").build());

        inv.setItem(16, new ItemBuilder(Material.CHEST)
                .name("&9&lLoot Table &7(" + data.getLootTable().size() + " items)")
                .lore("&7Click to edit drops on death.").build());

        inv.setItem(19, new ItemBuilder(Material.GOLD_INGOT)
                .name("&6&lEconomy Reward: &f" + plugin.getEconomyHook().format(data.getEconomyReward()))
                .lore("&7Total payout on death, split between", "&7attackers by % damage dealt.").build());

        inv.setItem(20, new ItemBuilder(Material.COMPASS)
                .name("&a&lSet Spawn Location")
                .lore("&7Click to set spawn point to your", "&7current location.",
                        data.hasSpawnLocation() ? "&aCurrently set." : "&cNot set yet.").build());

        inv.setItem(21, new ItemBuilder(Material.CLOCK)
                .name("&b&lAuto-Spawn Interval: &f" + data.getSpawnIntervalSeconds() + "s")
                .lore("&7Click to set the respawn interval", "&7in seconds (0 = disabled).").build());

        inv.setItem(22, new ItemBuilder(data.isAutoSpawnEnabled() ? Material.LIME_DYE : Material.GRAY_DYE)
                .name("&f&lAuto-Spawn: " + (data.isAutoSpawnEnabled() ? "&aEnabled" : "&cDisabled"))
                .lore("&7Click to toggle automatic spawning.").build());

        inv.setItem(23, new ItemBuilder(Material.BLAZE_ROD)
                .name("&d&lSpawn Now")
                .lore("&7Manually spawn this boss immediately.",
                        data.hasSpawnLocation() ? "" : "&cSet a spawn location first!").build());

        inv.setItem(31, new ItemBuilder(Material.BARRIER)
                .name("&c&lDelete Boss")
                .lore("&7Click to permanently delete this boss.").build());

        inv.setItem(49, new ItemBuilder(Material.ARROW).name("&7Back").build());

        player.openInventory(inv);
    }

    // ============================================================ MOB SELECT

    public void openMobSelect(Player player, String bossId, int page) {
        MenuHolder holder = new MenuHolder(MenuHolder.MenuType.MOB_SELECT, bossId, page);
        Inventory inv = plugin.getServer().createInventory(holder, 54, ItemBuilder.c("&8Select Mob Type"));
        holder.setInventory(inv);

        List<EntityType> types = new ArrayList<>();
        for (EntityType t : EntityType.values()) {
            if (t.isAlive() && t.isSpawnable()) types.add(t);
        }

        int perPage = 45;
        int start = page * perPage;
        for (int i = start; i < Math.min(types.size(), start + perPage); i++) {
            EntityType t = types.get(i);
            ItemStack item = new ItemBuilder(eggMaterial(t))
                    .name("&f" + t.name())
                    .lore("&7Click to select this mob type.").build();
            ItemMeta meta = item.getItemMeta();
            meta.getPersistentDataContainer().set(mobTypeItemKey, PersistentDataType.STRING, t.name());
            item.setItemMeta(meta);
            inv.setItem(i - start, item);
        }

        if (page > 0) inv.setItem(45, new ItemBuilder(Material.ARROW).name("&ePrevious Page").build());
        if (types.size() > start + perPage) inv.setItem(53, new ItemBuilder(Material.ARROW).name("&eNext Page").build());
        inv.setItem(49, new ItemBuilder(Material.BARRIER).name("&7Back").build());

        player.openInventory(inv);
    }

    // ============================================================ EFFECTS

    public void openEffectsMenu(Player player, String bossId) {
        BossData data = plugin.getBossManager().getBoss(bossId);
        if (data == null) return;

        MenuHolder holder = new MenuHolder(MenuHolder.MenuType.EFFECTS, bossId, 0);
        Inventory inv = plugin.getServer().createInventory(holder, 54, ItemBuilder.c("&8Effects: " + bossId));
        holder.setInventory(inv);

        for (int i = 0; i < COMMON_EFFECTS.length; i++) {
            PotionEffectType type = COMMON_EFFECTS[i];
            Integer amp = data.getEffects().get(type);
            boolean active = amp != null;
            ItemBuilder b = new ItemBuilder(active ? Material.GLOWSTONE_DUST : Material.GUNPOWDER)
                    .name((active ? "&a" : "&7") + type.getName())
                    .lore(active ? List.of("&7Level: &f" + (amp + 1),
                                    "&eLeft-click: increase level",
                                    "&eRight-click: remove effect")
                            : List.of("&7Inactive", "&eLeft-click: add effect (level 1)"));
            if (active) b.glow();
            inv.setItem(i, b.build());
        }

        inv.setItem(49, new ItemBuilder(Material.ARROW).name("&7Back").build());
        player.openInventory(inv);
    }

    // ============================================================ EQUIPMENT

    public void openEquipmentMenu(Player player, String bossId) {
        BossData data = plugin.getBossManager().getBoss(bossId);
        if (data == null) return;

        MenuHolder holder = new MenuHolder(MenuHolder.MenuType.EQUIPMENT, bossId, 0);
        Inventory inv = plugin.getServer().createInventory(holder, 27, ItemBuilder.c("&8Equipment: " + bossId));
        holder.setInventory(inv);

        // Fixed slot layout for equipment pieces
        int[] slots = {10, 11, 12, 13, 14, 15};
        String[] names = {"HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS", "MAINHAND", "OFFHAND"};
        Material[] placeholders = {Material.LEATHER_HELMET, Material.LEATHER_CHESTPLATE,
                Material.LEATHER_LEGGINGS, Material.LEATHER_BOOTS, Material.WOODEN_SWORD, Material.SHIELD};

        for (int i = 0; i < slots.length; i++) {
            ItemStack existing = data.getEquipment().get(names[i]);
            if (existing != null) {
                inv.setItem(slots[i], existing);
            } else {
                inv.setItem(slots[i], new ItemBuilder(placeholders[i])
                        .name("&7Empty: " + names[i])
                        .lore("&7Place an item here.").build());
            }
        }

        inv.setItem(22, new ItemBuilder(Material.ARROW).name("&7Save & Back").build());

        player.openInventory(inv);
    }

    // ============================================================ LOOT

    public void openLootMenu(Player player, String bossId) {
        BossData data = plugin.getBossManager().getBoss(bossId);
        if (data == null) return;

        clearOverrides(bossId);
        MenuHolder holder = new MenuHolder(MenuHolder.MenuType.LOOT, bossId, 0);
        Inventory inv = plugin.getServer().createInventory(holder, 54, ItemBuilder.c("&8Loot Table: " + bossId));
        holder.setInventory(inv);

        Map<Integer, Double> overrides = getOverrides(bossId);
        List<LootEntry> loot = data.getLootTable();
        for (int i = 0; i < loot.size() && i < 45; i++) {
            LootEntry entry = loot.get(i);
            ItemStack item = entry.getItem().clone();
            overrides.put(i, entry.getChance());
            inv.setItem(i, item);
        }

        inv.setItem(45, new ItemBuilder(Material.PAPER)
                .name("&e&lHow to use")
                .lore("&7Place items in the top 45 slots.",
                        "&7Right-click an item to set its",
                        "&7drop chance (default 100%).",
                        "&7Close this menu to save.").build());

        inv.setItem(49, new ItemBuilder(Material.ARROW).name("&7Save & Back").build());

        player.openInventory(inv);
    }

    // ============================================================ helpers

    public void saveEquipmentFromInventory(Inventory inv, BossData data) {
        int[] slots = {10, 11, 12, 13, 14, 15};
        String[] names = {"HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS", "MAINHAND", "OFFHAND"};
        for (int i = 0; i < slots.length; i++) {
            ItemStack item = inv.getItem(slots[i]);
            if (item == null || item.getType() == Material.AIR || (item.getItemMeta() != null
                    && item.getItemMeta().hasDisplayName()
                    && item.getItemMeta().getDisplayName().contains("Empty:"))) {
                data.getEquipment().remove(names[i]);
            } else {
                data.getEquipment().put(names[i], item.clone());
            }
        }
    }

    public void saveLootFromInventory(Inventory inv, BossData data, String bossId) {
        Map<Integer, Double> overrides = getOverrides(bossId);
        List<LootEntry> newLoot = new ArrayList<>();
        for (int i = 0; i < 45; i++) {
            ItemStack item = inv.getItem(i);
            if (item != null && item.getType() != Material.AIR) {
                double chance = overrides.getOrDefault(i, 100.0);
                newLoot.add(new LootEntry(item.clone(), chance));
            }
        }
        data.getLootTable().clear();
        data.getLootTable().addAll(newLoot);
        clearOverrides(bossId);
    }
}
