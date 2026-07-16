package im.manus.smartshop.command;

import im.manus.smartshop.SmartShop;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

/**
 * /eco give|set|remove|reset <player> [amount] - admin currency management, backed by Vault
 * so it works with whatever economy plugin is actually holding the balances.
 */
public class EcoCommand implements CommandExecutor, TabCompleter {
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("smartshop.eco")) {
            sender.sendMessage("\u00a7cYou don't have permission to manage the economy!");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage("\u00a7cUsage: /eco <give|set|remove|reset> <player> [amount]");
            return true;
        }

        String sub = args[0].toLowerCase();
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        if (target == null || (!target.hasPlayedBefore() && !target.isOnline())) {
            sender.sendMessage("\u00a7cThat player has never joined this server.");
            return true;
        }

        Economy econ = SmartShop.getEcon();

        switch (sub) {
            case "give": {
                Double amount = parseAmount(sender, args, 2);
                if (amount == null) return true;
                EconomyResponse response = econ.depositPlayer(target, amount);
                if (response.transactionSuccess()) {
                    sender.sendMessage("\u00a7aGave \u00a7f$" + format(amount) + "\u00a7a to \u00a7f" + target.getName() + "\u00a7a. New balance: \u00a7f$" + format(econ.getBalance(target)));
                    notifyTarget(target, "\u00a7aYou received \u00a7f$" + format(amount) + "\u00a7a from an admin.");
                } else {
                    sender.sendMessage("\u00a7cTransaction failed: " + response.errorMessage);
                }
                break;
            }
            case "remove": case "take": {
                Double amount = parseAmount(sender, args, 2);
                if (amount == null) return true;
                if (!econ.has(target, amount)) {
                    sender.sendMessage("\u00a7c" + target.getName() + " only has \u00a7f$" + format(econ.getBalance(target)) + "\u00a7c \u2014 removing $" + format(amount) + " would go negative. Withdrawing what they have instead.");
                    amount = econ.getBalance(target);
                }
                EconomyResponse response = econ.withdrawPlayer(target, amount);
                if (response.transactionSuccess()) {
                    sender.sendMessage("\u00a7aRemoved \u00a7f$" + format(amount) + "\u00a7a from \u00a7f" + target.getName() + "\u00a7a. New balance: \u00a7f$" + format(econ.getBalance(target)));
                    notifyTarget(target, "\u00a7cAn admin removed \u00a7f$" + format(amount) + "\u00a7c from your balance.");
                } else {
                    sender.sendMessage("\u00a7cTransaction failed: " + response.errorMessage);
                }
                break;
            }
            case "set": {
                Double amount = parseAmount(sender, args, 2);
                if (amount == null) return true;
                double current = econ.getBalance(target);
                EconomyResponse response;
                if (amount >= current) {
                    response = econ.depositPlayer(target, amount - current);
                } else {
                    response = econ.withdrawPlayer(target, current - amount);
                }
                if (response.transactionSuccess()) {
                    sender.sendMessage("\u00a7aSet \u00a7f" + target.getName() + "\u00a7a's balance to \u00a7f$" + format(amount));
                    notifyTarget(target, "\u00a7eAn admin set your balance to \u00a7f$" + format(amount));
                } else {
                    sender.sendMessage("\u00a7cTransaction failed: " + response.errorMessage);
                }
                break;
            }
            case "reset": {
                double current = econ.getBalance(target);
                EconomyResponse response = econ.withdrawPlayer(target, current);
                if (response.transactionSuccess()) {
                    sender.sendMessage("\u00a7aReset \u00a7f" + target.getName() + "\u00a7a's balance to \u00a7f$0.00");
                    notifyTarget(target, "\u00a7eAn admin reset your balance to \u00a7f$0.00");
                } else {
                    sender.sendMessage("\u00a7cTransaction failed: " + response.errorMessage);
                }
                break;
            }
            default: {
                sender.sendMessage("\u00a7cUsage: /eco <give|set|remove|reset> <player> [amount]");
            }
        }
        return true;
    }

    private Double parseAmount(CommandSender sender, String[] args, int index) {
        if (args.length <= index) {
            sender.sendMessage("\u00a7cYou need to specify an amount.");
            return null;
        }
        try {
            double amount = Double.parseDouble(args[index]);
            if (amount < 0) {
                sender.sendMessage("\u00a7cAmount can't be negative. Use /eco remove instead.");
                return null;
            }
            return amount;
        } catch (NumberFormatException e) {
            sender.sendMessage("\u00a7c'" + args[index] + "' isn't a valid amount.");
            return null;
        }
    }

    private void notifyTarget(OfflinePlayer target, String message) {
        if (target.isOnline() && target.getPlayer() != null) {
            target.getPlayer().sendMessage(message);
        }
    }

    private static String format(double value) {
        return String.format("%.2f", value);
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return filter(List.of("give", "set", "remove", "reset"), args[0]);
        }
        if (args.length == 2) {
            return filter(Bukkit.getOnlinePlayers().stream().map(p -> p.getName()).collect(Collectors.toList()), args[1]);
        }
        if (args.length == 3) {
            return filter(List.of("100", "1000", "10000"), args[2]);
        }
        return new ArrayList<String>();
    }

    private List<String> filter(List<String> options, String prefix) {
        return options.stream().filter(s -> s.toLowerCase().startsWith(prefix.toLowerCase())).collect(Collectors.toList());
    }
}
