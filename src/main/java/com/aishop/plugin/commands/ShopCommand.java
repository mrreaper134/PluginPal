package com.aishop.plugin.commands;

import com.aishop.plugin.ShopManager;
import com.aishop.plugin.gui.AdminGUI;
import com.aishop.plugin.gui.ShopGUI;
import com.aishop.plugin.model.ShopItem;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ShopCommand implements CommandExecutor, TabCompleter {

    private final ShopManager shopManager;

    public ShopCommand(ShopManager shopManager) {
        this.shopManager = shopManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            return openShop(sender);
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "reload" -> {
                if (!requireAdmin(sender)) return true;
                shopManager.reload();
                sender.sendMessage(ChatColor.GREEN + "Anti-Inflation Shop config reloaded.");
                return true;
            }
            case "setprice" -> { // Renamed to `setbaseprice` for clarity
                if (!requireAdmin(sender)) return true;
                if (args.length < 3) {
                    sender.sendMessage(ChatColor.RED + "Usage: /" + label + " setbaseprice <item_id> <price>");
                    return true;
                }
                return setBasePriceCommand(sender, args[1], args[2]);
            }
            case "setstock" -> {
                if (!requireAdmin(sender)) return true;
                if (args.length < 3) {
                    sender.sendMessage(ChatColor.RED + "Usage: /" + label + " setstock <item_id> <amount>");
                    return true;
                }
                return setStockCommand(sender, args[1], args[2]);
            }
            case "setmaxstock" -> {
                if (!requireAdmin(sender)) return true;
                if (args.length < 3) {
                    sender.sendMessage(ChatColor.RED + "Usage: /" + label + " setmaxstock <item_id> <amount>");
                    return true;
                }
                return setMaxStockCommand(sender, args[1], args[2]);
            }
            case "admin" -> { // Opens the admin GUI
                if (!requireAdmin(sender)) return true;
                return openAdminGUI(sender);
            }
            case "info" -> { // Displays item info without opening GUI
                if (args.length < 2) {
                    sender.sendMessage(ChatColor.RED + "Usage: /" + label + " info <item_id>");
                    return true;
                }
                return showItemInfo(sender, args[1]);
            }
            // --- New commands for direct GUI edit simulation --- 
            case "setmodifier" -> {
                if (!requireAdmin(sender)) return true;
                if (args.length < 3) {
                    sender.sendMessage(ChatColor.RED + "Usage: /" + label + " setmodifier <item_id> <modifier_value>");
                    return true;
                }
                return setPriceModifierCommand(sender, args[1], args[2]);
            }
            case "setfluctuate" -> {
                if (!requireAdmin(sender)) return true;
                if (args.length < 3) {
                    sender.sendMessage(ChatColor.RED + "Usage: /" + label + " setfluctuate <item_id> <rate>");
                    return true;
                }
                return setFluctuationRateCommand(sender, args[1], args[2]);
            }
            case "setsellmargin" -> {
                if (!requireAdmin(sender)) return true;
                if (args.length < 3) {
                    sender.sendMessage(ChatColor.RED + "Usage: /" + label + " setsellmargin <item_id> <margin>");
                    return true;
                }
                return setSellMarginCommand(sender, args[1], args[2]);
            }
            case "setdisplayname" -> {
                if (!requireAdmin(sender)) return true;
                if (args.length < 3) {
                    sender.sendMessage(ChatColor.RED + "Usage: /" + label + " setdisplayname <item_id> <" + ChatColor.AQUA + "name with spaces" + ChatColor.RED + "> ");
                    return true;
                }
                String name = List.of(args).stream().skip(2).collect(Collectors.joining(" "));
                return setDisplayNameCommand(sender, args[1], name);
            }
            case "setmaterial" -> {
                if (!requireAdmin(sender)) return true;
                if (args.length < 3) {
                    sender.sendMessage(ChatColor.RED + "Usage: /" + label + " setmaterial <item_id> <material_name>");
                    return true;
                }
                return setMaterialCommand(sender, args[1], args[2]);
            }
            // Default case for unknown subcommands
            default -> {
                sender.sendMessage(ChatColor.RED + "Unknown subcommand. Available: reload, setbaseprice, setstock, setmaxstock, setmodifier, setfluctuate, setsellmargin, setdisplayname, setmaterial, admin, info");
                return true;
            }
        }
    }

    private boolean requireAdmin(CommandSender sender) {
        if (!sender.hasPermission("aishop.admin")) {
            sender.sendMessage(ChatColor.RED + "You do not have permission to do that.");
            return false;
        }
        return true;
    }

    private boolean openShop(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can open the shop.");
            return true;
        }
        if (!player.hasPermission("aishop.use")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use the shop.");
            return true;
        }
        player.openInventory(new ShopGUI(shopManager).getInventory());
        return true;
    }

    private boolean openAdminGUI(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can open the admin GUI.");
            return true;
        }
        player.openInventory(new AdminGUI(shopManager).getInventory());
        return true;
    }

    // Command handler for setting base price
    private boolean setBasePriceCommand(CommandSender sender, String itemId, String priceStr) {
        try {
            double price = Double.parseDouble(priceStr);
            if (shopManager.setBasePrice(itemId, price)) {
                sender.sendMessage(ChatColor.GREEN + "Set base price of '" + itemId + "' to " +
                        shopManager.getCurrencySymbol() + String.format("%.2f", price));
            } else {
                sender.sendMessage(ChatColor.RED + "Unknown item or invalid price: " + itemId);
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "Price must be a number.");
        }
        return true;
    }

    // Command handler for setting current stock
    private boolean setStockCommand(CommandSender sender, String itemId, String stockStr) {
        try {
            int stock = Integer.parseInt(stockStr);
            if (shopManager.setStock(itemId, stock)) {
                sender.sendMessage(ChatColor.GREEN + "Set current stock of '" + itemId + "' to " + stock);
            } else {
                sender.sendMessage(ChatColor.RED + "Unknown item or invalid stock: " + itemId);
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "Stock must be a whole number.");
        }
        return true;
    }

    // Command handler for setting max stock
    private boolean setMaxStockCommand(CommandSender sender, String itemId, String stockStr) {
        try {
            int stock = Integer.parseInt(stockStr);
            if (shopManager.setMaxStock(itemId, stock)) {
                sender.sendMessage(ChatColor.GREEN + "Set max stock of '" + itemId + "' to " + stock);
            } else {
                sender.sendMessage(ChatColor.RED + "Unknown item or invalid stock: " + itemId);
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "Max stock must be a whole number.");
        }
        return true;
    }

    // Command handler for setting price modifier
    private boolean setPriceModifierCommand(CommandSender sender, String itemId, String modifierStr) {
       try {
            double modifier = Double.parseDouble(modifierStr);
            if (shopManager.setPriceModifier(itemId, modifier)) {
                 sender.sendMessage(ChatColor.GREEN + "Set price modifier of '" + itemId + "' to " + String.format("%.3f", modifier));
            } else {
                sender.sendMessage(ChatColor.RED + "Unknown item or modifier out of range ("+ shopManager.getMinModifier() + "-" + shopManager.getMaxModifier() + ") for '" + itemId + "'.");
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "Price modifier must be a number.");
        }
        return true;
    }

    // Command handler for setting fluctuation rate
     private boolean setFluctuationRateCommand(CommandSender sender, String itemId, String rateStr) {
        try {
            double rate = Double.parseDouble(rateStr);
            if (shopManager.setFluctuationRate(itemId, rate)) {
                sender.sendMessage(ChatColor.GREEN + "Set fluctuation rate of '" + itemId + "' to " + String.format("%.3f", rate));
            } else {
                sender.sendMessage(ChatColor.RED + "Unknown item or fluctuation rate must be between 0 and 1 for '" + itemId + "'.");
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "Fluctuation rate must be a number.");
        }
        return true;
    }

    // Command handler for setting sell margin
    private boolean setSellMarginCommand(CommandSender sender, String itemId, String marginStr) {
        try {
            double margin = Double.parseDouble(marginStr);
            if (shopManager.setSellMargin(itemId, margin)) {
                sender.sendMessage(ChatColor.GREEN + "Set sell margin of '" + itemId + "' to " + String.format("%.2f", margin));
            } else {
                sender.sendMessage(ChatColor.RED + "Unknown item or sell margin must be between 0 and 1 (exclusive) for '" + itemId + "'.");
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "Sell margin must be a number.");
        }
        return true;
    }

    // Command handler for setting display name
    private boolean setDisplayNameCommand(CommandSender sender, String itemId, String name) {
        if (shopManager.setDisplayName(itemId, name)) {
            sender.sendMessage(ChatColor.GREEN + "Set display name of '" + itemId + "' to '" + name + "'.");
        } else {
            sender.sendMessage(ChatColor.RED + "Unknown item: " + itemId);
        }
        return true;
    }

    // Command handler for setting material
    private boolean setMaterialCommand(CommandSender sender, String itemId, String materialName) {
        Material material = Material.matchMaterial(materialName.toUpperCase());
        if (material == null || !material.isItem()) {
            sender.sendMessage(ChatColor.RED + "Invalid material name: " + materialName + ". Please use a valid Minecraft material name.");
            return true;
        }
        if (shopManager.setMaterial(itemId, material)) {
            sender.sendMessage(ChatColor.GREEN + "Set material of '" + itemId + "' to " + material.name() + ".");
        } else {
            sender.sendMessage(ChatColor.RED + "Unknown item: " + itemId + " or failed to set material.");
        }
        return true;
    }

    // Command handler for general item info
    private boolean showItemInfo(CommandSender sender, String itemId) {
        ShopItem item = shopManager.getItem(itemId);
        if (item == null) {
            sender.sendMessage(ChatColor.RED + "Unknown item: " + itemId);
            return true;
        }
        String c = shopManager.getCurrencySymbol();
        sender.sendMessage(ChatColor.GOLD + "=== " + item.getId() + " ===");
        sender.sendMessage(ChatColor.GRAY + "Display Name: " + ChatColor.WHITE + item.getDisplayName());
        sender.sendMessage(ChatColor.GRAY + "Material: " + ChatColor.WHITE + item.getMaterial().name());
        sender.sendMessage(ChatColor.GRAY + "Base Price: " + ChatColor.WHITE + c + String.format("%.2f", item.getBasePrice()));
        sender.sendMessage(ChatColor.GRAY + "Modifier: " + ChatColor.WHITE + String.format("%.3f", item.getPriceModifier()));
        sender.sendMessage(ChatColor.GRAY + "Buy Price: " + ChatColor.GREEN + c + String.format("%.2f", item.getCurrentBuyPrice()));
        sender.sendMessage(ChatColor.GRAY + "Sell Price: " + ChatColor.GOLD + c + String.format("%.2f", item.getCurrentSellPrice()));
        sender.sendMessage(ChatColor.GRAY + "Stock: " + ChatColor.WHITE + item.getStock() + "/" + item.getMaxStock());
        sender.sendMessage(ChatColor.GRAY + "Fluctuation Rate: " + ChatColor.WHITE + String.format("%.3f", item.getFluctuationRate()));
        sender.sendMessage(ChatColor.GRAY + "Sell Margin: " + ChatColor.WHITE + String.format("%.2f", item.getSellMargin()));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            // Common commands
            options.addAll(List.of("reload", "admin", "info"));
            // Commands that require arguments after item_id
            options.add("setbaseprice");
            options.add("setstock");
            options.add("setmaxstock");
            options.add("setmodifier");
            options.add("setfluctuate");
            options.add("setsellmargin");
            options.add("setdisplayname");
            options.add("setmaterial");
            return filter(options, args[0]);
        }

        // Tab complete for item IDs
        if (args.length == 2) {
            String subCommand = args[0].toLowerCase();
            if (List.of("setbaseprice", "setstock", "setmaxstock", "setmodifier", "setfluctuate", "setsellmargin", "setdisplayname", "setmaterial", "info").contains(subCommand)) {
                return filter(new ArrayList<>(shopManager.getItems().keySet()), args[1]);
            }
        }
        
        // Tab completion for materials when using setmaterial command
        if (args.length == 3 && args[0].toLowerCase().equals("setmaterial")) {
            String materialPrefix = args[2];
            for (Material mat : Material.values()) {
                if (mat.isItem()) { // Only suggest actual items
                    options.add(mat.name());
                }
            }
            return filter(options, materialPrefix);
        }

        return options;
    }

    private List<String> filter(List<String> options, String prefix) {
        return options.stream()
                .filter(o -> o.toLowerCase().startsWith(prefix.toLowerCase()))
                .collect(Collectors.toList());
    }
}
