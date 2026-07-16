package im.manus.smartshop.command;

import im.manus.smartshop.SmartShop;
import im.manus.smartshop.gui.ShopGUI;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class ShopCommand implements CommandExecutor, TabCompleter {
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub;
        if (!(sender instanceof Player)) {
            sender.sendMessage("\u00a7cOnly players can use this command!");
            return true;
        }
        Player player = (Player) sender;

        if (label.equalsIgnoreCase("sellgui") || label.equalsIgnoreCase("sell")) {
            if (!player.hasPermission("smartshop.sell")) {
                player.sendMessage("\u00a7cYou don't have permission to sell items!");
                return true;
            }
            ShopGUI.openSellGUI(player);
            return true;
        }

        if (label.equalsIgnoreCase("shopeditor") || label.equalsIgnoreCase("sedit")) {
            if (!player.hasPermission("smartshop.editor")) {
                player.sendMessage("\u00a7cYou don't have permission to use the shop editor!");
                return true;
            }
            ShopGUI.openEditorCategories(player);
            return true;
        }

        if (args.length == 0) {
            if (!player.hasPermission("smartshop.use")) {
                player.sendMessage("\u00a7cYou don't have permission to use the shop!");
                return true;
            }
            ShopGUI.openMainMenu(player);
            return true;
        }

        switch (sub = args[0].toLowerCase()) {
            case "reload": {
                if (!player.hasPermission("smartshop.admin")) break;
                SmartShop.getInstance().reloadConfig();
                SmartShop.getInstance().getEconomyEngine().loadEconomyConfig();
                SmartShop.getInstance().getShopManager().loadData();
                player.sendMessage("\u00a7aSmartShop reloaded successfully!");
                break;
            }
            case "editor": {
                if (!player.hasPermission("smartshop.editor")) break;
                ShopGUI.openEditorCategories(player);
                break;
            }
            case "sell": {
                if (!player.hasPermission("smartshop.sell")) break;
                ShopGUI.openSellGUI(player);
                break;
            }
            default: {
                player.sendMessage("\u00a7cUnknown subcommand. Use /shop for the main menu.");
            }
        }
        return true;
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions = new ArrayList<String>();
        if (args.length == 1) {
            completions.add("sell");
            if (sender.hasPermission("smartshop.admin")) {
                completions.add("reload");
            }
            if (sender.hasPermission("smartshop.editor")) {
                completions.add("editor");
            }
            return completions.stream().filter(s -> s.startsWith(args[0].toLowerCase())).collect(Collectors.toList());
        }
        return new ArrayList<String>();
    }
}
