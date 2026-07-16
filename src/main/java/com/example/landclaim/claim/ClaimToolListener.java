package com.example.landclaim.claim;

import com.example.landclaim.ClaimPlugin;
import com.example.landclaim.commands.ClaimCommand;
import com.example.landclaim.config.ConfigManager;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

public class ClaimToolListener implements Listener {

    private final ConfigManager config;
    private final ClaimCommand claimCommand;

    public ClaimToolListener(ClaimPlugin plugin, ClaimCommand claimCommand) {
        this.config = plugin.getConfigManager();
        this.claimCommand = claimCommand;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) return;
        var item = event.getPlayer().getInventory().getItemInMainHand();
        if (item.getType() == Material.AIR) return;

        // Reads the tool material live from config every click - so a GUI change to the tool
        // takes effect immediately for every player, with no restart or cache invalidation needed.
        Material configuredTool = Material.matchMaterial(config.getClaimToolMaterial());
        if (configuredTool == null || item.getType() != configuredTool) return;

        event.setCancelled(true);
        claimCommand.setCorner(event.getPlayer(), event.getClickedBlock().getLocation());
    }
}
