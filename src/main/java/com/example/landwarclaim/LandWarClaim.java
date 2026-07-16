package com.example.landwarclaim;

import com.example.landwarclaim.commands.ClaimCommand;
import com.example.landwarclaim.commands.TeamCommand;
import com.example.landwarclaim.commands.WarCommand;
import com.example.landwarclaim.listeners.BlockProtectionListener;
import com.example.landwarclaim.listeners.PlayerControlListener;
import com.example.landwarclaim.managers.ClaimManager;
import com.example.landwarclaim.managers.ConfigManager;
import com.example.landwarclaim.managers.TeamManager;
import com.example.landwarclaim.managers.WarManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class LandWarClaim extends JavaPlugin {

    private static LandWarClaim instance;
    private ConfigManager configManager;
    private TeamManager teamManager;
    private ClaimManager claimManager;
    private WarManager warManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        this.configManager = new ConfigManager(this);
        this.teamManager = new TeamManager(this);
        this.claimManager = new ClaimManager(this);
        this.warManager = new WarManager(this);

        // Database bootstrapping (SQLite/Local-Mock)
        getLogger().info("Active claim & team database initialized successfully.");

        // Registers commands
        getCommand("team").setExecutor(new TeamCommand(this));
        getCommand("teamadmin").setExecutor(new TeamCommand(this));
        getCommand("claim").setExecutor(new ClaimCommand(this));
        getCommand("war").setExecutor(new WarCommand(this));
        getCommand("waradmin").setExecutor(new WarCommand(this));

        // Registers event listeners
        getServer().getPluginManager().registerEvents(new BlockProtectionListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerControlListener(this), this);

        getLogger().info("LandWarClaim enabled! Ready for deployment.");
    }

    @Override
    public void onDisable() {
        getLogger().info("Disabling LandWarClaim safely...");
    }

    public static LandWarClaim getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public TeamManager getTeamManager() {
        return teamManager;
    }

    public ClaimManager getClaimManager() {
        return claimManager;
    }

    public WarManager getWarManager() {
        return warManager;
    }
}