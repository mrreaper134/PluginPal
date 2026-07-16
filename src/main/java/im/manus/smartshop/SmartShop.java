package im.manus.smartshop;

import im.manus.smartshop.command.BalTopCommand;
import im.manus.smartshop.command.BalanceCommand;
import im.manus.smartshop.command.EcoCommand;
import im.manus.smartshop.command.PayCommand;
import im.manus.smartshop.command.ShopCommand;
import im.manus.smartshop.command.TradeCommand;
import im.manus.smartshop.economy.EconomyEngine;
import im.manus.smartshop.gui.GUIListener;
import im.manus.smartshop.manager.ShopManager;
import im.manus.smartshop.trade.TradeListener;
import im.manus.smartshop.trade.TradeManager;
import java.util.logging.Logger;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.TabCompleter;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public class SmartShop extends JavaPlugin {
    private static SmartShop instance;
    private static Economy econ;
    private ShopManager shopManager;
    private EconomyEngine economyEngine;
    private TradeManager tradeManager;
    private TradeListener tradeListener;
    private static final Logger log = Logger.getLogger("Minecraft");

    public void onEnable() {
        instance = this;
        if (!this.setupEconomy()) {
            log.severe(String.format("[%s] - Disabled due to no Vault dependency found!", this.getDescription().getName()));
            this.getServer().getPluginManager().disablePlugin((Plugin) this);
            return;
        }
        this.saveDefaultConfig();
        this.economyEngine = new EconomyEngine();
        this.shopManager = new ShopManager();
        this.shopManager.loadData();
        this.tradeManager = new TradeManager();

        // NOTE: the previous build only ever registered an executor for "shop", which is why
        // /sellgui and /shopeditor just echoed their usage string back instead of doing anything.
        ShopCommand sharedExecutor = new ShopCommand();
        this.getCommand("shop").setExecutor((CommandExecutor) sharedExecutor);
        this.getCommand("shop").setTabCompleter((TabCompleter) sharedExecutor);
        this.getCommand("sellgui").setExecutor((CommandExecutor) sharedExecutor);
        this.getCommand("shopeditor").setExecutor((CommandExecutor) sharedExecutor);

        EcoCommand ecoCommand = new EcoCommand();
        this.getCommand("eco").setExecutor((CommandExecutor) ecoCommand);
        this.getCommand("eco").setTabCompleter((TabCompleter) ecoCommand);

        PayCommand payCommand = new PayCommand();
        this.getCommand("pay").setExecutor((CommandExecutor) payCommand);
        this.getCommand("pay").setTabCompleter((TabCompleter) payCommand);

        BalanceCommand balanceCommand = new BalanceCommand();
        this.getCommand("bal").setExecutor((CommandExecutor) balanceCommand);
        this.getCommand("bal").setTabCompleter((TabCompleter) balanceCommand);

        BalTopCommand balTopCommand = new BalTopCommand();
        this.getCommand("baltop").setExecutor((CommandExecutor) balTopCommand);

        TradeCommand tradeCommand = new TradeCommand();
        this.getCommand("trade").setExecutor((CommandExecutor) tradeCommand);
        this.getCommand("trade").setTabCompleter((TabCompleter) tradeCommand);

        this.getServer().getPluginManager().registerEvents((Listener) new GUIListener(), (Plugin) this);
        this.tradeListener = new TradeListener();
        this.getServer().getPluginManager().registerEvents((Listener) this.tradeListener, (Plugin) this);

        // Anti-inflation: periodically let dynamic-pricing sale counters decay so the market
        // recovers over time instead of prices staying crashed at the floor forever.
        this.getServer().getScheduler().runTaskTimer((Plugin) this, () -> this.economyEngine.tickDailyDecay(), 20L * 60L * 5L, 20L * 60L * 5L);

        log.info(String.format("[%s] Enabled Version %s", this.getDescription().getName(), this.getDescription().getVersion()));
    }

    public void onDisable() {
        log.info(String.format("[%s] Disabled Version %s", this.getDescription().getName(), this.getDescription().getVersion()));
    }

    private boolean setupEconomy() {
        if (this.getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Economy> rsp = this.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        econ = rsp.getProvider();
        return econ != null;
    }

    public static SmartShop getInstance() { return instance; }
    public static Economy getEcon() { return econ; }
    public ShopManager getShopManager() { return this.shopManager; }
    public EconomyEngine getEconomyEngine() { return this.economyEngine; }
    public TradeManager getTradeManager() { return this.tradeManager; }
    public TradeListener getTradeListener() { return this.tradeListener; }
}
