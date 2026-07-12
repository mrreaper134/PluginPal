package com.customboss.economy;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public class EconomyHook {

    private Economy economy;
    private boolean enabled = false;

    public boolean setup(JavaPlugin plugin) {
        if (Bukkit.getPluginManager().getPlugin("Vault") == null) {
            enabled = false;
            return false;
        }
        RegisteredServiceProvider<Economy> rsp = Bukkit.getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            enabled = false;
            return false;
        }
        economy = rsp.getProvider();
        enabled = economy != null;
        return enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Deposits money into a player's account. Returns true on success.
     */
    public boolean deposit(OfflinePlayer player, double amount) {
        if (!enabled || amount <= 0) return false;
        try {
            economy.depositPlayer(player, amount);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    public String format(double amount) {
        if (enabled) {
            try {
                return economy.format(amount);
            } catch (Exception ignored) { }
        }
        return String.format("%.2f", amount);
    }
}
