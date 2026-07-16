package com.example.landclaim;

import com.example.landclaim.claim.ClaimManager;
import com.example.landclaim.claim.ClaimToolListener;
import com.example.landclaim.claim.ProtectionListener;
import com.example.landclaim.commands.*;
import com.example.landclaim.config.ConfigManager;
import com.example.landclaim.storage.StorageManager;
import com.example.landclaim.storage.dao.ClaimDAO;
import com.example.landclaim.storage.dao.TeamDAO;
import com.example.landclaim.team.TeamManager;
import com.example.landclaim.war.WarManager;
import com.example.landclaim.war.gui.WarEditorGUI;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public class ClaimPlugin extends JavaPlugin {

    private ConfigManager configManager;
    private StorageManager storageManager;
    private ClaimManager claimManager;
    private TeamManager teamManager;
    private WarManager warManager;
    private WarEditorGUI warEditorGUI;
    private Economy economy; // null if Vault/an economy plugin isn't present

    @Override
    public void onEnable() {
        // Order matters: config -> storage -> DAOs -> domain managers -> listeners/commands -> GUI
        this.configManager = new ConfigManager(this);
        this.storageManager = new StorageManager(this);

        ClaimDAO claimDAO = new ClaimDAO(storageManager, getLogger());
        TeamDAO teamDAO = new TeamDAO(storageManager, getLogger());

        this.teamManager = new TeamManager(this, teamDAO);
        this.claimManager = new ClaimManager(this, claimDAO);
        this.warManager = new WarManager(this);

        setupEconomy();

        // Commands
        ClaimCommand claimCommand = new ClaimCommand(this);
        TeamCommand teamCommand = new TeamCommand(this);
        TeamAdminCommand teamAdminCommand = new TeamAdminCommand(this);
        WarCommand warCommand = new WarCommand(this);
        AdminConfigCommand adminConfigCommand = new AdminConfigCommand(this);
        AutofillCommand autofillCommand = new AutofillCommand(this);

        PluginCommand claim = getCommand("claim");
        if (claim != null) {
            claim.setExecutor(claimCommand);
            claim.setTabCompleter(claimCommand);
        }

        PluginCommand team = getCommand("team");
        if (team != null) {
            team.setExecutor(teamCommand);
            team.setTabCompleter(teamCommand);
        }

        PluginCommand teamadmin = getCommand("teamadmin");
        if (teamadmin != null) {
            teamadmin.setExecutor(teamAdminCommand);
            teamadmin.setTabCompleter(teamAdminCommand);
        }

        PluginCommand war = getCommand("war");
        if (war != null) {
            war.setExecutor(warCommand);
            war.setTabCompleter(warCommand);
        }

        PluginCommand waradmin = getCommand("waradmin");
        if (waradmin != null) {
            waradmin.setExecutor(adminConfigCommand);
            waradmin.setTabCompleter(adminConfigCommand);
        }

        PluginCommand autofill = getCommand("autofill");
        if (autofill != null) {
            autofill.setExecutor(autofillCommand);
            autofill.setTabCompleter(autofillCommand);
        }

        // Listeners
        getServer().getPluginManager().registerEvents(new ProtectionListener(this), this);
        getServer().getPluginManager().registerEvents(new ClaimToolListener(this, claimCommand), this);

        this.warEditorGUI = new WarEditorGUI(this); // registers its own inventory/chat listeners

        getLogger().info("LandClaim enabled. Storage: " + configManager.getStorageType());
    }

    @Override
    public void onDisable() {
        if (storageManager != null) storageManager.shutdown();
    }

    private void setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) return;
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp != null) this.economy = rsp.getProvider();
    }

    public ConfigManager getConfigManager() { return configManager; }
    public StorageManager getStorageManager() { return storageManager; }
    public ClaimManager getClaimManager() { return claimManager; }
    public TeamManager getTeamManager() { return teamManager; }
    public WarManager getWarManager() { return warManager; }
    public WarEditorGUI getWarEditorGUI() { return warEditorGUI; }
    public Economy getEconomy() { return economy; }
}
