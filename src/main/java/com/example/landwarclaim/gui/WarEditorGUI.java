package com.example.landwarclaim.gui;

import com.example.landwarclaim.LandWarClaim;
import com.example.landwarclaim.managers.ConfigManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import java.util.Arrays;

public class WarEditorGUI implements Listener {

    private final LandWarClaim plugin;
    private static final String TITLE = ChatColor.RED + "War Manager Admin Editor";

    public WarEditorGUI(LandWarClaim plugin) {
        this.plugin = plugin;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    public void open(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, TITLE);
        ConfigManager cfg = plugin.getConfigManager();

        // Index mapping layouts for properties
        inv.setItem(10, createGuiItem(cfg.getClaimToolItem(), "&6Claim Tool Item", "&7Current: &e" + cfg.getClaimToolItem().name(), "&7- Click with new item to change!"));
        inv.setItem(11, createGuiItem(Material.DIAMOND, "&6Claim Accrual Rate", "&7Current: &e" + cfg.getClaimBlocksAccrualRate(), "&7- Click to add 5", "&7- Shift click to sub 5"));
        inv.setItem(12, createGuiItem(Material.IRON_SWORD, "&6War Declaration Cost", "&7Current: &e" + cfg.getWarDeclarationCost(), "&7- Click to add 100", "&7- Shift click to sub 100"));
        inv.setItem(13, createGuiItem(Material.SHIELD, "&6War Mode", "&7Current: &e" + cfg.getWarBehaviorMode() , "&7Click to Cycle Modes:", "&e- DISABLE_PROTECTION", "&e- TEMPORARY_TRUST"));
        inv.setItem(14, createGuiItem(Material.GOLDEN_APPLE, "&6Required Kills", "&7Current: &e" + cfg.getKillsRequiredToWin(), "&7- Click to add 1", "&7- Shift click to sub 1"));
        inv.setItem(15, createGuiItem(cfg.getWarCoreBlockType(), "&6War Core Block Type", "&7Current: &e" + cfg.getWarCoreBlockType().name(), "&7- Click with blocks in hand to swap!"));
        inv.setItem(16, createGuiItem(Material.CLOCK, "&6Active Duration", "&7Current: &e" + cfg.getWarActiveDurationSeconds() + "s", "&7- Click to add 60s", "&7- Shift click to sub 60s"));

        player.openInventory(inv);
    }

    private ItemStack createGuiItem(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', name));
        meta.setLore(Arrays.stream(lore).map(line -> ChatColor.translateAlternateColorCodes('&', line)).toList());
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!event.getView().getTitle().equals(TITLE)) return;
        event.setCancelled(true);

        Player player = (Player) event.getWhoClicked();
        int slot = event.getRawSlot();
        ConfigManager cfg = plugin.getConfigManager();

        switch (slot) {
            case 10:
                if (player.getInventory().getItemInMainHand().getType() != Material.AIR) {
                    cfg.setClaimToolItem(player.getInventory().getItemInMainHand().getType());
                }
                break;
            case 11:
                int rate = cfg.getClaimBlocksAccrualRate() + (event.isShiftClick() ? -5 : 5);
                cfg.setClaimBlocksAccrualRate(Math.max(1, rate));
                break;
            case 12:
                double cost = cfg.getWarDeclarationCost() + (event.isShiftClick() ? -100 : 100);
                cfg.setWarDeclarationCost(Math.max(0, cost));
                break;
            case 13:
                String currentMode = cfg.getWarBehaviorMode();
                if (currentMode.equalsIgnoreCase("DISABLE_PROTECTION")) {
                    cfg.setWarBehaviorMode("TEMPORARY_TRUST");
                } else {
                    cfg.setWarBehaviorMode("DISABLE_PROTECTION");
                }
                break;
            case 14:
                int kills = cfg.getKillsRequiredToWin() + (event.isShiftClick() ? -1 : 1);
                cfg.setKillsRequiredToWin(Math.max(1, kills));
                break;
            case 15:
                ItemStack inHand = player.getInventory().getItemInMainHand();
                if (inHand.getType() != Material.AIR && inHand.getType().isBlock()) {
                    cfg.setWarCoreBlockType(inHand.getType());
                }
                break;
            case 16:
                int sec = cfg.getWarActiveDurationSeconds() + (event.isShiftClick() ? -60 : 60);
                cfg.setWarActiveDurationSeconds(Math.max(10, sec));
                break;
        }
        open(player); // Refreshes state view
    }
}