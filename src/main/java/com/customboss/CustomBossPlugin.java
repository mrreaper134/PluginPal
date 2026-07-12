package com.customboss;

import com.customboss.commands.BossCommand;
import com.customboss.listeners.BossCombatListener;
import com.customboss.listeners.ChatInputListener;
import com.customboss.listeners.GUIListener;
import com.customboss.manager.ActiveBossManager;
import com.customboss.manager.BossManager;
import com.customboss.util.InputManager;
import org.bukkit.plugin.java.JavaPlugin;

public class CustomBossPlugin extends JavaPlugin {

    private BossManager bossManager;
    private ActiveBossManager activeBossManager;
    private InputManager inputManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.bossManager = new BossManager(this);
        this.activeBossManager = new ActiveBossManager(this);
        this.inputManager = new InputManager();

        getServer().getPluginManager().registerEvents(new GUIListener(this), this);
        getServer().getPluginManager().registerEvents(new ChatInputListener(this), this);
        getServer().getPluginManager().registerEvents(new BossCombatListener(this), this);

        BossCommand cmd = new BossCommand(this);
        getCommand("customboss").setExecutor(cmd);
        getCommand("customboss").setTabCompleter(cmd);

        getLogger().info("CustomBossSystem enabled - " + bossManager.getAll().size() + " boss template(s) loaded.");
    }

    @Override
    public void onDisable() {
        if (activeBossManager != null) {
            activeBossManager.shutdown();
        }
        if (bossManager != null) {
            bossManager.saveAll();
        }
    }

    public BossManager getBossManager() { return bossManager; }
    public ActiveBossManager getActiveBossManager() { return activeBossManager; }
    public InputManager getInputManager() { return inputManager; }
}
