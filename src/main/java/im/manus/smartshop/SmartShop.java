package im.manus.smartshop;

import im.manus.smartshop.command.ShopCommand;
import im.manus.smartshop.economy.EconomyEngine;
import im.manus.smartshop.gui.GUIListener;
import im.manus.smartshop.manager.ShopManager;
import lombok.Getter;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Logger;

public class SmartShop extends JavaPlugin {

    @Getter
    private static SmartShop instance;
    @Getter
    private static Economy econ = null;
    @Getter
    private ShopManager shopManager;
    @Getter
    private EconomyEngine economyEngine;
    private static final Logger log = Logger.getLogger("Minecraft");

    @Override
    public void onEnable() {
        instance = this;

        if (!setupEconomy()) {
            log.severe(String.format("[%s] - Disabled due to no Vault dependency found!", getDescription().getName()));
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        saveDefaultConfig();
        this.economyEngine = new EconomyEngine();
        this.shopManager = new ShopManager();
        this.shopManager.loadData();

        ShopCommand command = new ShopCommand();
        PluginCommand shop = getCommand("shop");
        if (shop != null) {
            shop.setExecutor(command);
            shop.setTabCompleter(command);
        }
        PluginCommand sellgui = getCommand("sellgui");
        if (sellgui != null) {
            sellgui.setExecutor(command);
            sellgui.setTabCompleter(command);
        }
        PluginCommand shopeditor = getCommand("shopeditor");
        if (shopeditor != null) {
            shopeditor.setExecutor(command);
            shopeditor.setTabCompleter(command);
        }

        getServer().getPluginManager().registerEvents(new GUIListener(), this);

        log.info(String.format("[%s] Enabled Version %s", getDescription().getName(), getDescription().getVersion()));
    }

    @Override
    public void onDisable() {
        log.info(String.format("[%s] Disabled Version %s", getDescription().getName(), getDescription().getVersion()));
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        econ = rsp.getProvider();
        return econ != null;
    }
}
