package com.customboss;

import com.customboss.boss.ActiveBossTracker;
import com.customboss.boss.BossManager;
import com.customboss.commands.BossCommand;
import com.customboss.economy.EconomyHook;
import com.customboss.gui.ChatInputManager;
import com.customboss.gui.GuiManager;
import com.customboss.listeners.BossCombatListener;
import com.customboss.listeners.ChatInputListener;
import com.customboss.listeners.GuiListener;
import org.bukkit.ChatColor;
import org.bukkit.plugin.java.JavaPlugin;

public class CustomBossPlugin extends JavaPlugin {

    private BossManager bossManager;
    private com.customboss.boss.BossBarManager bossBarManager;
    private ActiveBossTracker activeBossTracker;
    private GuiManager guiManager;
    private ChatInputManager chatInputManager;
    private EconomyHook economyHook;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.activeBossTracker = new ActiveBossTracker();
        this.economyHook = new EconomyHook();
        this.bossManager = new BossManager(this); // loads bosses.yml
        this.bossBarManager = new com.customboss.boss.BossBarManager(this);
        this.guiManager = new GuiManager(this);
        this.chatInputManager = new ChatInputManager();

        boolean vault = economyHook.setup(this);
        if (getConfig().getBoolean("economy.enabled", true)) {
            getLogger().info(vault ? "Vault economy hooked successfully." : "Vault not found - economy rewards disabled.");
        }

        getServer().getPluginManager().registerEvents(new GuiListener(this), this);
        getServer().getPluginManager().registerEvents(new ChatInputListener(this), this);
        getServer().getPluginManager().registerEvents(new BossCombatListener(this), this);

        BossCommand command = new BossCommand(this);
        getCommand("customboss").setExecutor(command);
        getCommand("customboss").setTabCompleter(command);

        bossManager.scheduleAll();

        getLogger().info("CustomBossPlugin enabled with " + bossManager.getAllBosses().size() + " boss(es) loaded.");
    }

    @Override
    public void onDisable() {
        if (bossManager != null) {
            bossManager.cancelAll();
            bossManager.saveAll();
        }
        if (bossBarManager != null) {
            bossBarManager.removeAll();
        }
    }

    public String msg(String s) {
        String prefix = getConfig().getString("messages.prefix", "&8[&cCustomBoss&8] &r");
        return ChatColor.translateAlternateColorCodes('&', prefix + s);
    }

    public BossManager getBossManager() { return bossManager; }
    public com.customboss.boss.BossBarManager getBossBarManager() { return bossBarManager; }
    public ActiveBossTracker getActiveBossTracker() { return activeBossTracker; }
    public GuiManager getGuiManager() { return guiManager; }
    public ChatInputManager getChatInputManager() { return chatInputManager; }
    public EconomyHook getEconomyHook() { return economyHook; }
}
