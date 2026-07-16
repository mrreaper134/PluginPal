package com.example.landclaim.claim;

import com.example.landclaim.ClaimPlugin;
import com.example.landclaim.commands.ClaimCommand;
import com.example.landclaim.config.ConfigManager;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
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

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        Material configuredTool = Material.matchMaterial(config.getClaimToolMaterial());
        if (configuredTool == null) return;

        var item = event.getPlayer().getInventory().getItemInMainHand();
        if (item == null || item.getType() != configuredTool) return;

        Action action = event.getAction();
        if (action != Action.LEFT_CLICK_BLOCK && action != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getClickedBlock() == null) return;

        event.setCancelled(true);
        claimCommand.handleToolUse(event.getPlayer(), event.getClickedBlock().getLocation(), action == Action.LEFT_CLICK_BLOCK);
    }
}
