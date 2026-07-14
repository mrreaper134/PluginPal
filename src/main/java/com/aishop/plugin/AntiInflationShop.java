package com.aishop.plugin;

import com.aishop.plugin.commands.ShopCommand;
import com.aishop.plugin.economy.VaultEconomy;
import com.aishop.plugin.listeners.GUIListener;
import org.bukkit.plugin.java.JavaPlugin;

public class AntiInflationShop extends JavaPlugin {

    private VaultEconomy vaultEconomy;
    private ShopManager shopManager;

    @Override
    public void onEnable() {
        // Moved config saving to the end of onEnable after loading, ensuring default config is used if missing.
        saveDefaultConfig();

        vaultEconomy = new VaultEconomy(this);
        if (!vaultEconomy.setup()) {
            getLogger().severe("Vault economy provider not found! Disabling Anti-Inflation Shop.");
            getLogger().severe("Make sure Vault and an economy plugin (e.g. EssentialsX) are installed.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        shopManager = new ShopManager(this, vaultEconomy);
        shopManager.load(); // Load existing config or defaults

        // Register commands
        ShopCommand shopCommand = new ShopCommand(shopManager);
        getCommand("shop").setExecutor(shopCommand);
        getCommand("shop").setTabCompleter(shopCommand);

        // Register listeners
        getServer().getPluginManager().registerEvents(new GUIListener(shopManager, vaultEconomy), this);

        // Anti-inflation self-correction: periodically decay price modifiers back toward 1.0
        int intervalMinutes = getConfig().getInt("settings.decay-interval-minutes", 10);
        // Ensure interval is at least 1 minute to avoid excessive ticks
        long periodTicks = 20L * 60L * Math.max(1, intervalMinutes);
        getServer().getScheduler().runTaskTimer(this, () -> {
            shopManager.runDecayTick();
        }, periodTicks, periodTicks);

        // Autosave every 5 minutes so price/stock state survives crashes
        long autosaveIntervalTicks = 20L * 60L * 5;
        getServer().getScheduler().runTaskTimer(this, shopManager::save, autosaveIntervalTicks, autosaveIntervalTicks);

        getLogger().info("Anti-Inflation Shop enabled. Hooked into Vault economy: " +
                vaultEconomy.isReady());
    }

    @Override
    public void onDisable() {
        if (shopManager != null) {
            shopManager.save(); // Final save on disable
        }
        getLogger().info("Anti-Inflation Shop disabled, state saved.");
    }

    public ShopManager getShopManager() {
        return shopManager;
    }

    public VaultEconomy getVaultEconomy() {
        return vaultEconomy;
    }
}
