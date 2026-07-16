package im.manus.smartshop.command;

import im.manus.smartshop.SmartShop;
import im.manus.smartshop.trade.TradeGUI;
import im.manus.smartshop.trade.TradeManager;
import im.manus.smartshop.trade.TradeSession;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

/** /trade <player> - invite; /trade accept|deny <player> - respond; /trade cancel - leave an active trade. */
public class TradeCommand implements CommandExecutor, TabCompleter {
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("\u00a7cOnly players can use this command!");
            return true;
        }
        Player player = (Player) sender;
        if (!player.hasPermission("smartshop.trade")) {
            player.sendMessage("\u00a7cYou don't have permission to trade!");
            return true;
        }
        TradeManager tradeManager = SmartShop.getInstance().getTradeManager();

        if (args.length == 0) {
            player.sendMessage("\u00a7cUsage: /trade <player> | /trade accept <player> | /trade deny <player> | /trade cancel");
            return true;
        }

        if (args[0].equalsIgnoreCase("cancel")) {
            if (!tradeManager.isTrading(player.getUniqueId())) {
                player.sendMessage("\u00a7cYou aren't in a trade.");
                return true;
            }
            TradeSession session = tradeManager.getSession(player.getUniqueId());
            SmartShop.getInstance().getTradeListener().cancelTrade(session, player.getUniqueId());
            return true;
        }

        if (args[0].equalsIgnoreCase("deny")) {
            if (args.length < 2) {
                player.sendMessage("\u00a7cUsage: /trade deny <player>");
                return true;
            }
            Player requester = Bukkit.getPlayer(args[1]);
            if (requester == null) {
                player.sendMessage("\u00a7cThat player isn't online.");
                return true;
            }
            if (!tradeManager.hasPendingInviteFrom(player.getUniqueId(), requester.getUniqueId())) {
                player.sendMessage("\u00a7cYou don't have a pending trade request from " + requester.getName() + ".");
                return true;
            }
            tradeManager.clearInvite(player.getUniqueId());
            player.sendMessage("\u00a7cYou denied " + requester.getName() + "'s trade request.");
            requester.sendMessage("\u00a7c" + player.getName() + " denied your trade request.");
            return true;
        }

        if (args[0].equalsIgnoreCase("accept")) {
            if (args.length < 2) {
                player.sendMessage("\u00a7cUsage: /trade accept <player>");
                return true;
            }
            Player requester = Bukkit.getPlayer(args[1]);
            if (requester == null) {
                player.sendMessage("\u00a7cThat player isn't online.");
                return true;
            }
            UUID requesterUuid = tradeManager.consumeInvite(player.getUniqueId(), requester.getUniqueId());
            if (requesterUuid == null) {
                player.sendMessage("\u00a7cYou don't have a pending trade request from " + requester.getName() + " (it may have expired).");
                return true;
            }
            if (tradeManager.isTrading(player.getUniqueId()) || tradeManager.isTrading(requester.getUniqueId())) {
                player.sendMessage("\u00a7cOne of you is already in a trade.");
                return true;
            }
            this.startTrade(requester, player);
            return true;
        }

        // /trade <player> - send an invite
        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            player.sendMessage("\u00a7cThat player isn't online.");
            return true;
        }
        if (target.getUniqueId().equals(player.getUniqueId())) {
            player.sendMessage("\u00a7cYou can't trade with yourself.");
            return true;
        }
        if (tradeManager.isTrading(player.getUniqueId())) {
            player.sendMessage("\u00a7cYou're already in a trade. Use /trade cancel to leave it first.");
            return true;
        }
        if (tradeManager.isTrading(target.getUniqueId())) {
            player.sendMessage("\u00a7c" + target.getName() + " is already in a trade.");
            return true;
        }
        if (tradeManager.hasPendingInviteFrom(target.getUniqueId(), player.getUniqueId())) {
            player.sendMessage("\u00a7eYou already sent " + target.getName() + " a trade request. Waiting on them to accept.");
            return true;
        }
        // If they already invited us, just accept it instead of double-sending.
        if (tradeManager.hasPendingInviteFrom(player.getUniqueId(), target.getUniqueId())) {
            tradeManager.consumeInvite(player.getUniqueId(), target.getUniqueId());
            this.startTrade(target, player);
            return true;
        }

        tradeManager.addInvite(player.getUniqueId(), target.getUniqueId());
        player.sendMessage("\u00a7aTrade request sent to \u00a7f" + target.getName() + "\u00a7a. It expires in 60 seconds.");
        target.sendMessage("\u00a7e" + player.getName() + " wants to trade with you! \u00a7fType \u00a7a/trade accept " + player.getName() + " \u00a7fto accept or \u00a7c/trade deny " + player.getName() + " \u00a7fto decline.");
        return true;
    }

    private void startTrade(Player playerA, Player playerB) {
        Inventory inventoryA = Bukkit.createInventory(null, 27, "TradeBackingA");
        Inventory inventoryB = Bukkit.createInventory(null, 27, "TradeBackingB");
        TradeSession session = new TradeSession(playerA.getUniqueId(), playerB.getUniqueId(), inventoryA, inventoryB);
        SmartShop.getInstance().getTradeManager().startSession(session);

        TradeGUI.open(session, playerA.getUniqueId());
        TradeGUI.open(session, playerB.getUniqueId());
        playerA.sendMessage("\u00a7aTrade started with \u00a7f" + playerB.getName());
        playerB.sendMessage("\u00a7aTrade started with \u00a7f" + playerA.getName());
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> options = new ArrayList<String>();
            options.add("accept");
            options.add("deny");
            options.add("cancel");
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (!(sender instanceof Player) || !p.getName().equalsIgnoreCase(sender.getName())) {
                    options.add(p.getName());
                }
            }
            String prefix = args[0].toLowerCase();
            return options.stream().filter(s -> s.toLowerCase().startsWith(prefix)).collect(Collectors.toList());
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("accept") || args[0].equalsIgnoreCase("deny"))) {
            String prefix = args[1].toLowerCase();
            return Bukkit.getOnlinePlayers().stream().map(p -> p.getName())
                    .filter(n -> n.toLowerCase().startsWith(prefix)).collect(Collectors.toList());
        }
        return new ArrayList<String>();
    }
}
