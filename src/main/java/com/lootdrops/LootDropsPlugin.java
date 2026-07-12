package com.lootdrops;

import com.lootdrops.command.LootDropsCommand;
import com.lootdrops.config.ConfigManager;
import com.lootdrops.crate.CrateManager;
import com.lootdrops.gui.GUIManager;
import com.lootdrops.listener.ChatInputListener;
import com.lootdrops.listener.CrateInteractListener;
import org.bukkit.plugin.java.JavaPlugin;

public class LootDropsPlugin extends JavaPlugin {

    private static LootDropsPlugin instance;

    private ConfigManager configManager;
    private CrateManager crateManager;
    private GUIManager guiManager;

    @Override
    public void onEnable() {
        instance = this;

        configManager = new ConfigManager(this);
        configManager.load();

        crateManager = new CrateManager(this);
        guiManager = new GUIManager(this);

        getServer().getPluginManager().registerEvents(new CrateInteractListener(this), this);
        getServer().getPluginManager().registerEvents(guiManager, this);
        getServer().getPluginManager().registerEvents(new ChatInputListener(this), this);

        LootDropsCommand commandExecutor = new LootDropsCommand(this);
        getCommand("lootdrops").setExecutor(commandExecutor);
        getCommand("lootdrops").setTabCompleter(commandExecutor);

        crateManager.start();

        getLogger().info("LootDrops enabled: " + configManager.getCrateTypes().size() + " crate type(s) loaded.");
    }

    @Override
    public void onDisable() {
        if (crateManager != null) crateManager.stop();
    }

    public static LootDropsPlugin getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public CrateManager getCrateManager() {
        return crateManager;
    }

    public GUIManager getGuiManager() {
        return guiManager;
    }

    public void reload() {
        configManager.load();
        crateManager.restart();
    }
}
