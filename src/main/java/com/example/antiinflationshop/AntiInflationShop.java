package com.example.antiinflationshop;

import com.example.antiinflationshop.commands.ShopCommand;
import com.example.antiinflationshop.commands.ShopReloadCommand;
import com.example.antiinflationshop.commands.ShopSetPriceCommand;
import com.example.antiinflationshop.config.ConfigManager;
import com.example.antiinflationshop.listeners.ShopGUIListener;
import com.example.antiinflationshop.shop.ShopManager;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public final class AntiInflationShop extends JavaPlugin {

    private static AntiInflationShop instance;
    private Economy economy;
    private ConfigManager configManager;
    private ShopManager shopManager;

    @Override
    public void onEnable() {
        instance = this;

        // Setup Vault
        if (!setupEconomy()) {
            getLogger().severe("Vault not found or not enabled. Disabling plugin.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        // Setup Config and Managers
        configManager = new ConfigManager(this);
        shopManager = new ShopManager(this, configManager);

        // Register Commands
        getCommand("shop").setExecutor(new ShopCommand(this));
        getCommand("shopreload").setExecutor(new ShopReloadCommand(this));
        getCommand("shopsetprice").setExecutor(new ShopSetPriceCommand(this));

        // Register Listeners
        getServer().getPluginManager().registerEvents(new ShopGUIListener(this), this);

        getLogger().info("AntiInflationShop has been enabled!");
    }

    @Override
    public void onDisable() {
        // Save data before disabling
        configManager.saveShopData();
        instance = null;
        getLogger().info("AntiInflationShop has been disabled.");
    }

    public static AntiInflationShop getInstance() {
        return instance;
    }

    public Economy getEconomy() {
        return economy;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public ShopManager getShopManager() {
        return shopManager;
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Economy> economyProvider = getServer().getServicesManager().getProvider(Economy.class);
        if (economyProvider != null) {
            economy = economyProvider.getService();
        }
        return economy != null;
    }
}
