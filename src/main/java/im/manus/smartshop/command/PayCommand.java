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
import org.bukkit.entity.Player;

/** /pay <player> <amount> - send money to another player. */
public class PayCommand implements CommandExecutor, TabCompleter {
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("\u00a7cOnly players can use this command!");
            return true;
        }
        Player player = (Player) sender;
        if (!player.hasPermission("smartshop.pay")) {
            player.sendMessage("\u00a7cYou don't have permission to pay other players!");
            return true;
        }
        if (args.length < 2) {
            player.sendMessage("\u00a7cUsage: /pay <player> <amount>");
            return true;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        if (!target.hasPlayedBefore() && !target.isOnline()) {
            player.sendMessage("\u00a7cThat player has never joined this server.");
            return true;
        }
        if (target.getUniqueId().equals(player.getUniqueId())) {
            player.sendMessage("\u00a7cYou can't pay yourself.");
            return true;
        }

        double amount;
        try {
            amount = Double.parseDouble(args[1]);
        } catch (NumberFormatException e) {
            player.sendMessage("\u00a7c'" + args[1] + "' isn't a valid amount.");
            return true;
        }
        if (amount <= 0) {
            player.sendMessage("\u00a7cAmount must be positive.");
            return true;
        }

        Economy econ = SmartShop.getEcon();
        if (!econ.has(player, amount)) {
            player.sendMessage("\u00a7cYou don't have enough money. Your balance: \u00a7f$" + String.format("%.2f", econ.getBalance(player)));
            return true;
        }

        EconomyResponse withdraw = econ.withdrawPlayer(player, amount);
        if (!withdraw.transactionSuccess()) {
            player.sendMessage("\u00a7cTransaction failed: " + withdraw.errorMessage);
            return true;
        }
        EconomyResponse deposit = econ.depositPlayer(target, amount);
        if (!deposit.transactionSuccess()) {
            // Roll back the withdrawal so money isn't destroyed if the deposit side fails.
            econ.depositPlayer(player, amount);
            player.sendMessage("\u00a7cTransaction failed: " + deposit.errorMessage);
            return true;
        }

        player.sendMessage("\u00a7aYou paid \u00a7f" + target.getName() + " \u00a7f$" + String.format("%.2f", amount));
        if (target.isOnline() && target.getPlayer() != null) {
            target.getPlayer().sendMessage("\u00a7aYou received \u00a7f$" + String.format("%.2f", amount) + " \u00a7afrom \u00a7f" + player.getName());
        }
        return true;
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase();
            return Bukkit.getOnlinePlayers().stream()
                    .map(p -> p.getName())
                    .filter(n -> n.toLowerCase().startsWith(prefix) && !(sender instanceof Player && n.equalsIgnoreCase(sender.getName())))
                    .collect(Collectors.toList());
        }
        if (args.length == 2) {
            return List.of("10", "100", "1000");
        }
        return new ArrayList<String>();
    }
}
