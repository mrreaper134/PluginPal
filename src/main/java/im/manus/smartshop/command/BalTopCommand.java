package im.manus.smartshop.command;

import im.manus.smartshop.SmartShop;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

/** /baltop [page] - richest players leaderboard, backed by Vault balances. */
public class BalTopCommand implements CommandExecutor, TabCompleter {
    private static final int PAGE_SIZE = 10;

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        int page = 1;
        if (args.length >= 1) {
            try {
                page = Math.max(1, Integer.parseInt(args[0]));
            } catch (NumberFormatException e) {
                sender.sendMessage("\u00a7c'" + args[0] + "' isn't a valid page number.");
                return true;
            }
        }

        Economy econ = SmartShop.getEcon();

        // Building this list is O(players) per call. Fine for typical server sizes; if a server
        // has tens of thousands of accounts this should move to an async cache instead.
        List<OfflinePlayer> candidates = new ArrayList<OfflinePlayer>();
        for (OfflinePlayer op : Bukkit.getOfflinePlayers()) {
            if (op.hasPlayedBefore() || op.isOnline()) {
                candidates.add(op);
            }
        }
        candidates.sort(Comparator.comparingDouble((OfflinePlayer op) -> econ.getBalance(op)).reversed());

        int totalPages = Math.max(1, (int) Math.ceil(candidates.size() / (double) PAGE_SIZE));
        if (page > totalPages) {
            sender.sendMessage("\u00a7cThere's only " + totalPages + " page(s) of balances.");
            return true;
        }

        int start = (page - 1) * PAGE_SIZE;
        int end = Math.min(candidates.size(), start + PAGE_SIZE);

        sender.sendMessage("\u00a76\u00a7lTop Balances \u00a77(page " + page + "/" + totalPages + ")");
        for (int i = start; i < end; ++i) {
            OfflinePlayer op = candidates.get(i);
            sender.sendMessage("\u00a7e#" + (i + 1) + " \u00a7f" + op.getName() + " \u00a77- \u00a7a$" + String.format("%.2f", econ.getBalance(op)));
        }
        if (page < totalPages) {
            sender.sendMessage("\u00a77Use /baltop " + (page + 1) + " for the next page.");
        }
        return true;
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return new ArrayList<String>();
    }
}
