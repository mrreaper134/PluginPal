package com.lootdrops.command;

import com.lootdrops.LootDropsPlugin;
import com.lootdrops.config.ConfigManager;
import com.lootdrops.crate.ActiveCrate;
import com.lootdrops.crate.CrateManager;
import com.lootdrops.crate.CrateType;
import com.lootdrops.crate.LootItem;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class LootDropsCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = Arrays.asList(
            "help", "gui", "reload", "spawn", "give", "list", "remove", "removeall",
            "create", "delete", "additem", "setinterval", "setperdrop"
    );

    private final LootDropsPlugin plugin;

    public LootDropsCommand(LootDropsPlugin plugin) {
        this.plugin = plugin;
    }

    private ConfigManager cfg() {
        return plugin.getConfigManager();
    }

    private CrateManager crates() {
        return plugin.getCrateManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String sub = args[0].toLowerCase();

        switch (sub) {
            case "gui" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ChatColor.RED + "Only players can open the GUI.");
                    return true;
                }
                if (!requirePerm(sender)) return true;
                plugin.getGuiManager().openMainMenu(player);
                return true;
            }
            case "reload" -> {
                if (!requirePerm(sender)) return true;
                plugin.reload();
                sender.sendMessage(cfg().getMessage("reload-success"));
                return true;
            }
            case "spawn" -> {
                if (!requirePerm(sender)) return true;
                return handleSpawn(sender, args);
            }
            case "give" -> {
                if (!requirePerm(sender)) return true;
                return handleGive(sender, args);
            }
            case "list" -> {
                if (!requirePerm(sender)) return true;
                return handleList(sender);
            }
            case "remove" -> {
                if (!requirePerm(sender)) return true;
                return handleRemove(sender, args);
            }
            case "removeall" -> {
                if (!requirePerm(sender)) return true;
                crates().removeAll();
                sender.sendMessage(ChatColor.GREEN + "Removed all active crates.");
                return true;
            }
            case "create" -> {
                if (!requirePerm(sender)) return true;
                return handleCreate(sender, args);
            }
            case "delete" -> {
                if (!requirePerm(sender)) return true;
                return handleDelete(sender, args);
            }
            case "additem" -> {
                if (!requirePerm(sender)) return true;
                return handleAddItem(sender, args);
            }
            case "setinterval" -> {
                if (!requirePerm(sender)) return true;
                return handleSetInterval(sender, args);
            }
            case "setperdrop" -> {
                if (!requirePerm(sender)) return true;
                return handleSetPerDrop(sender, args);
            }
            default -> {
                sendHelp(sender);
                return true;
            }
        }
    }

    private boolean requirePerm(CommandSender sender) {
        if (!sender.hasPermission("lootdrops.admin")) {
            sender.sendMessage(cfg().getMessage("no-permission"));
            return false;
        }
        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "LootDrops Commands");
        sender.sendMessage(ChatColor.YELLOW + "/lootdrops gui " + ChatColor.GRAY + "- open the configuration GUI");
        sender.sendMessage(ChatColor.YELLOW + "/lootdrops reload " + ChatColor.GRAY + "- reload config.yml");
        sender.sendMessage(ChatColor.YELLOW + "/lootdrops spawn <crateId> [world] [x] [y] [z] " + ChatColor.GRAY + "- force-spawn a crate");
        sender.sendMessage(ChatColor.YELLOW + "/lootdrops give <crateId> <player> " + ChatColor.GRAY + "- spawn a crate at a player's feet");
        sender.sendMessage(ChatColor.YELLOW + "/lootdrops list " + ChatColor.GRAY + "- list active crates");
        sender.sendMessage(ChatColor.YELLOW + "/lootdrops remove <index> " + ChatColor.GRAY + "- remove an active crate");
        sender.sendMessage(ChatColor.YELLOW + "/lootdrops removeall " + ChatColor.GRAY + "- remove every active crate");
        sender.sendMessage(ChatColor.YELLOW + "/lootdrops create <id> " + ChatColor.GRAY + "- create a new crate type");
        sender.sendMessage(ChatColor.YELLOW + "/lootdrops delete <id> " + ChatColor.GRAY + "- delete a crate type");
        sender.sendMessage(ChatColor.YELLOW + "/lootdrops additem <crateId> <material> [min] [max] [weight] " + ChatColor.GRAY + "- add loot");
        sender.sendMessage(ChatColor.YELLOW + "/lootdrops setinterval <min> <max> " + ChatColor.GRAY + "- set spawn interval (seconds)");
        sender.sendMessage(ChatColor.YELLOW + "/lootdrops setperdrop <min> <max> " + ChatColor.GRAY + "- set crates spawned per cycle");
    }

    private boolean handleSpawn(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /lootdrops spawn <crateId> [world] [x] [y] [z]");
            return true;
        }
        CrateType type = cfg().getCrateTypes().get(args[1]);
        if (type == null) {
            sender.sendMessage(cfg().getMessage("crate-not-found").replace("{id}", args[1]));
            return true;
        }

        Location loc;
        if (args.length >= 6) {
            World world = Bukkit.getWorld(args[2]);
            if (world == null) {
                sender.sendMessage(ChatColor.RED + "Unknown world: " + args[2]);
                return true;
            }
            try {
                double x = Double.parseDouble(args[3]);
                double y = Double.parseDouble(args[4]);
                double z = Double.parseDouble(args[5]);
                loc = new Location(world, x, y, z);
            } catch (NumberFormatException e) {
                sender.sendMessage(ChatColor.RED + "Coordinates must be numbers.");
                return true;
            }
        } else if (sender instanceof Player player) {
            loc = player.getLocation();
        } else {
            sender.sendMessage(ChatColor.RED + "Console must specify world and coordinates.");
            return true;
        }

        crates().spawnCrateAt(type, loc, true);
        sender.sendMessage(ChatColor.GREEN + "Spawned a '" + args[1] + "' crate.");
        return true;
    }

    private boolean handleGive(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(ChatColor.RED + "Usage: /lootdrops give <crateId> <player>");
            return true;
        }
        CrateType type = cfg().getCrateTypes().get(args[1]);
        if (type == null) {
            sender.sendMessage(cfg().getMessage("crate-not-found").replace("{id}", args[1]));
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[2]);
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "Player not found or offline: " + args[2]);
            return true;
        }
        crates().spawnCrateAt(type, target.getLocation(), true);
        sender.sendMessage(ChatColor.GREEN + "Spawned a '" + args[1] + "' crate at " + target.getName() + "'s location.");
        return true;
    }

    private boolean handleList(CommandSender sender) {
        List<ActiveCrate> list = new ArrayList<>(crates().getActiveCrates());
        if (list.isEmpty()) {
            sender.sendMessage(cfg().getMessage("crate-list-empty"));
            return true;
        }
        sender.sendMessage(ChatColor.GOLD + "Active crates (" + list.size() + "):");
        for (int i = 0; i < list.size(); i++) {
            ActiveCrate ac = list.get(i);
            Location l = ac.getLocation();
            sender.sendMessage(ChatColor.YELLOW + "" + i + ": " + ChatColor.GRAY + ac.getCrateTypeId()
                    + " @ " + l.getWorld().getName() + " " + l.getBlockX() + "," + l.getBlockY() + "," + l.getBlockZ());
        }
        return true;
    }

    private boolean handleRemove(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /lootdrops remove <index>");
            return true;
        }
        List<ActiveCrate> list = new ArrayList<>(crates().getActiveCrates());
        try {
            int index = Integer.parseInt(args[1]);
            if (index < 0 || index >= list.size()) {
                sender.sendMessage(ChatColor.RED + "Invalid index.");
                return true;
            }
            crates().removeCrate(list.get(index), true);
            sender.sendMessage(ChatColor.GREEN + "Removed crate #" + index + ".");
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "Index must be a number.");
        }
        return true;
    }

    private boolean handleCreate(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /lootdrops create <id>");
            return true;
        }
        String id = args[1].toLowerCase().replaceAll("[^a-z0-9_-]", "");
        if (id.isEmpty() || cfg().getCrateTypes().containsKey(id)) {
            sender.sendMessage(ChatColor.RED + "Invalid or already-existing crate ID.");
            return true;
        }
        CrateType t = new CrateType(id, "&f" + id, Material.CHEST, 10, false, Material.TRIPWIRE_HOOK, 1, 3);
        cfg().getCrateTypes().put(id, t);
        cfg().save();
        sender.sendMessage(ChatColor.GREEN + "Created crate type '" + id + "'. Use /lootdrops gui or /lootdrops additem to add loot.");
        return true;
    }

    private boolean handleDelete(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Usage: /lootdrops delete <id>");
            return true;
        }
        if (cfg().getCrateTypes().remove(args[1]) == null) {
            sender.sendMessage(cfg().getMessage("crate-not-found").replace("{id}", args[1]));
            return true;
        }
        cfg().save();
        sender.sendMessage(ChatColor.GREEN + "Deleted crate type '" + args[1] + "'.");
        return true;
    }

    private boolean handleAddItem(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(ChatColor.RED + "Usage: /lootdrops additem <crateId> <material> [min] [max] [weight]");
            return true;
        }
        CrateType type = cfg().getCrateTypes().get(args[1]);
        if (type == null) {
            sender.sendMessage(cfg().getMessage("crate-not-found").replace("{id}", args[1]));
            return true;
        }
        Material mat = Material.matchMaterial(args[2].toUpperCase());
        if (mat == null) {
            sender.sendMessage(ChatColor.RED + "Unknown material: " + args[2]);
            return true;
        }
        int min = args.length > 3 ? parseIntOr(args[3], 1) : 1;
        int max = args.length > 4 ? parseIntOr(args[4], min) : min;
        int weight = args.length > 5 ? parseIntOr(args[5], 10) : 10;

        type.addLoot(new LootItem(mat, min, max, weight, null, null));
        cfg().save();
        sender.sendMessage(ChatColor.GREEN + "Added " + mat.name() + " to '" + args[1] + "' loot table.");
        return true;
    }

    private boolean handleSetInterval(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(ChatColor.RED + "Usage: /lootdrops setinterval <minSeconds> <maxSeconds>");
            return true;
        }
        try {
            int min = Integer.parseInt(args[1]);
            int max = Integer.parseInt(args[2]);
            cfg().setInterval(min, max);
            cfg().save();
            sender.sendMessage(ChatColor.GREEN + "Interval set to " + cfg().getMinIntervalSeconds() + "-" + cfg().getMaxIntervalSeconds() + " seconds.");
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "Values must be numbers.");
        }
        return true;
    }

    private boolean handleSetPerDrop(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(ChatColor.RED + "Usage: /lootdrops setperdrop <min> <max>");
            return true;
        }
        try {
            int min = Integer.parseInt(args[1]);
            int max = Integer.parseInt(args[2]);
            cfg().setCratesPerDrop(min, max);
            cfg().save();
            sender.sendMessage(ChatColor.GREEN + "Crates per drop set to " + cfg().getMinCratesPerDrop() + "-" + cfg().getMaxCratesPerDrop() + ".");
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.RED + "Values must be numbers.");
        }
        return true;
    }

    private int parseIntOr(String s, int fallback) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return SUBCOMMANDS.stream().filter(s -> s.startsWith(args[0].toLowerCase())).collect(Collectors.toList());
        }
        if (args.length == 2) {
            switch (args[0].toLowerCase()) {
                case "spawn", "give", "delete", "additem" -> {
                    return cfg().getCrateTypes().keySet().stream()
                            .filter(id -> id.startsWith(args[1].toLowerCase()))
                            .collect(Collectors.toList());
                }
                default -> {
                }
            }
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName)
                    .filter(n -> n.toLowerCase().startsWith(args[2].toLowerCase()))
                    .collect(Collectors.toList());
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("additem")) {
            return Arrays.stream(Material.values())
                    .map(Enum::name)
                    .filter(n -> n.startsWith(args[2].toUpperCase()))
                    .limit(30)
                    .collect(Collectors.toList());
        }
        return new ArrayList<>();
    }
}
