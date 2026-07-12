package com.lootdrops.listener;

import com.lootdrops.LootDropsPlugin;
import com.lootdrops.crate.ActiveCrate;
import com.lootdrops.crate.CrateManager;
import com.lootdrops.crate.CrateType;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

public class CrateInteractListener implements Listener {

    private final LootDropsPlugin plugin;

    public CrateInteractListener(LootDropsPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block block = event.getClickedBlock();
        if (block == null) return;

        CrateManager crateManager = plugin.getCrateManager();
        ActiveCrate ac = crateManager.getCrateAt(block.getLocation());
        if (ac == null) return;

        event.setCancelled(true);
        Player player = event.getPlayer();

        if (!player.hasPermission("lootdrops.open")) {
            player.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
            return;
        }

        CrateType type = plugin.getConfigManager().getCrateTypes().get(ac.getCrateTypeId());
        if (type == null) {
            crateManager.removeCrate(ac, false);
            return;
        }

        if (type.isKeyRequired()) {
            Material key = type.getKeyMaterial();
            if (!player.getInventory().containsAtLeast(new ItemStack(key), 1)) {
                String msg = plugin.getConfigManager().getMessage("need-key")
                        .replace("{key}", ChatColor.translateAlternateColorCodes('&', key.name()));
                player.sendMessage(msg);
                return;
            }
            player.getInventory().removeItem(new ItemStack(key, 1));
        }

        crateManager.openCrate(player, ac);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        ActiveCrate ac = plugin.getCrateManager().getCrateAt(event.getBlock().getLocation());
        if (ac == null) return;
        // Crates should only be removed by opening them, not by mining
        event.setCancelled(true);
    }
}
