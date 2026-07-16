package im.manus.smartshop.command;

import im.manus.smartshop.SmartShop;
import im.manus.smartshop.gui.ShopGUI;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ShopCommand implements CommandExecutor, TabCompleter {

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cOnly players can use this command!");
            return true;
        }

        String cmd = command.getName().toLowerCase();
        if (cmd.equals("sellgui") || (cmd.equals("shop") && args.length > 0 && args[0].equalsIgnoreCase("sell"))) {
            if (!player.hasPermission("smartshop.sell")) {
                player.sendMessage("§cYou don't have permission to sell items!");
                return true;
            }
            ShopGUI.openSellGUI(player);
            return true;
        }

        if (cmd.equals("shopeditor") || (cmd.equals("shop") && args.length > 0 && args[0].equalsIgnoreCase("editor"))) {
            if (!player.hasPermission("smartshop.admin")) {
                player.sendMessage("§cYou don't have permission to use the editor!");
                return true;
            }
            ShopGUI.openEditorGUI(player);
            return true;
        }

        if (args.length == 0) {
            if (!player.hasPermission("smartshop.use")) {
                player.sendMessage("§cYou don't have permission to use the shop!");
                return true;
            }
            ShopGUI.openMainMenu(player);
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "reload" -> {
                if (player.hasPermission("smartshop.admin")) {
                    SmartShop.getInstance().reloadConfig();
                    SmartShop.getInstance().getShopManager().loadData();
                    player.sendMessage("§aSmartShop reloaded successfully!");
                }
            }
            case "editor" -> {
                if (player.hasPermission("smartshop.admin")) {
                    ShopGUI.openEditorGUI(player);
                }
            }
            case "sell" -> {
                if (player.hasPermission("smartshop.sell")) {
                    ShopGUI.openSellGUI(player);
                }
            }
            default -> player.sendMessage("§cUnknown subcommand. Use /shop for the main menu.");
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            completions.add("sell");
            if (sender.hasPermission("smartshop.admin")) {
                completions.add("reload");
                completions.add("editor");
            }
            return completions.stream()
                .filter(s -> s.startsWith(args[0].toLowerCase()))
                .collect(Collectors.toList());
        }
        return new ArrayList<>();
    }
}
