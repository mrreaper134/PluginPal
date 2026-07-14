package com.aishop.plugin.economy;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Thin wrapper around the Vault Economy service.
 * Centralizes balance checks / deposits / withdrawals so transaction
 * logic never touches the Vault API directly.
 */
public class VaultEconomy {

    private final JavaPlugin plugin;
    private Economy economy;

    public VaultEconomy(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Hooks into Vault's registered Economy provider.
     * @return true if a compatible economy plugin (e.g. EssentialsX) was found.
     */
    public boolean setup() {
        if (plugin.getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Economy> rsp =
                plugin.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        this.economy = rsp.getProvider();
        return economy != null;
    }

    public boolean isReady() {
        return economy != null;
    }

    public double getBalance(Player player) {
        return economy.getBalance(player);
    }

    public boolean has(Player player, double amount) {
        return economy.has(player, amount);
    }

    /** Withdraws money from the player (used when they buy from the shop). */
    public boolean withdraw(Player player, double amount) {
        if (!economy.has(player, amount)) return false;
        return economy.withdrawPlayer(player, amount).transactionSuccess();
    }

    /** Deposits money into the player's account (used when they sell to the shop). */
    public boolean deposit(Player player, double amount) {
        return economy.depositPlayer(player, amount).transactionSuccess();
    }

    public String format(double amount) {
        try {
            return economy.format(amount);
        } catch (Exception e) {
            return String.format("%.2f", amount);
        }
    }
}
