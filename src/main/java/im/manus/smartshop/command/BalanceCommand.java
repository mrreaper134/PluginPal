package im.manus.smartshop.command;

import im.manus.smartshop.SmartShop;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

/** /bal [player] - check your own balance, or (with permission) someone else's. */
public class BalanceCommand implements CommandExecutor, TabCompleter {
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        Economy econ = SmartShop.getEcon();

        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage("\u00a7cConsole must specify a player: /bal <player>");
                return true;
            }
            Player player = (Player) sender;
            player.sendMessage("\u00a7aYour balance: \u00a7f$" + String.format("%.2f", econ.getBalance(player)));
            return true;
        }

        if (!sender.hasPermission("smartshop.bal.others")) {
            sender.sendMessage("\u00a7cYou don't have permission to check other players' balances!");
            return true;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        if (!target.hasPlayedBefore() && !target.isOnline()) {
            sender.sendMessage("\u00a7cThat player has never joined this server.");
            return true;
        }
        sender.sendMessage("\u00a7f" + target.getName() + "\u00a7a's balance: \u00a7f$" + String.format("%.2f", econ.getBalance(target)));
        return true;
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1 && sender.hasPermission("smartshop.bal.others")) {
            String prefix = args[0].toLowerCase();
            return Bukkit.getOnlinePlayers().stream().map(p -> p.getName())
                    .filter(n -> n.toLowerCase().startsWith(prefix)).collect(Collectors.toList());
        }
        return new ArrayList<String>();
    }
}
